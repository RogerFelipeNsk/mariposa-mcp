package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.application.port.out.MetricaRepositoryPort;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Metricas sobre o driver do MongoDB.
 *
 * <p>Mesma estrategia da versao Spring, pelas mesmas razoes: fila limitada que
 * descarta em vez de segurar a requisicao, descarga em lote numa thread de fundo
 * e indice TTL para a colecao nao crescer para sempre.
 */
@ApplicationScoped
public class MetricaMongoAdapter implements MetricaRepositoryPort {

    private static final Logger log = Logger.getLogger(MetricaMongoAdapter.class);
    private static final int LIMITE_LOTE = 500;

    private final MongoCollection<Document> chamadas;
    private final MongoCollection<Document> inicializacoes;
    private final BlockingQueue<Document> fila;
    private final ScheduledExecutorService descarregador;
    private final AtomicLong descartados = new AtomicLong();

    public MetricaMongoAdapter(
            MongoClient mongo,
            @ConfigProperty(name = "mariposa.mongodb.database") String banco,
            @ConfigProperty(name = "mariposa.metricas.tamanho-fila", defaultValue = "10000") int tamanhoFila,
            @ConfigProperty(name = "mariposa.metricas.intervalo-descarga-ms", defaultValue = "2000") long intervaloMs) {

        this.chamadas = mongo.getDatabase(banco).getCollection("metricas_chamadas");
        this.inicializacoes = mongo.getDatabase(banco).getCollection("metricas_inicializacoes");
        this.fila = new ArrayBlockingQueue<>(tamanhoFila);
        this.descarregador = Executors.newSingleThreadScheduledExecutor(tarefa -> {
            Thread t = new Thread(tarefa, "metricas-descarga");
            t.setDaemon(true);
            return t;
        });
        this.descarregador.scheduleWithFixedDelay(
                this::descarregar, intervaloMs, intervaloMs, TimeUnit.MILLISECONDS);
    }

    void aoIniciar(@Observes StartupEvent evento) {
        try {
            chamadas.createIndex(Indexes.descending("instante"),
                    new IndexOptions().expireAfter(30L, TimeUnit.DAYS).name("idx_ttl_instante"));
            chamadas.createIndex(Indexes.compoundIndex(Indexes.descending("instante"), Indexes.ascending("canal")));
            chamadas.createIndex(Indexes.ascending("operacao"));
            inicializacoes.createIndex(Indexes.descending("instante"),
                    new IndexOptions().expireAfter(90L, TimeUnit.DAYS).name("idx_ttl_instante"));
        } catch (RuntimeException e) {
            log.warnf("Nao foi possivel criar os indices de metricas: %s", e.getMessage());
        }
    }

    void aoEncerrar(@Observes ShutdownEvent evento) {
        descarregador.shutdown();
        descarregar();
        long perdidos = descartados.get();
        if (perdidos > 0) {
            log.infof("Metricas descartadas nesta execucao: %d", perdidos);
        }
    }

    // ------------------------------------------------------------------ escrita

    @Override
    public void registrar(EventoChamada e) {
        Document doc = new Document("_id", e.id())
                .append("instante", e.instante())
                .append("canal", e.canal().name())
                .append("operacao", e.operacao())
                .append("metodo", e.metodo())
                .append("status", e.status())
                .append("duracaoMs", e.duracaoMs())
                .append("sucesso", e.sucesso())
                .append("codigoErro", e.codigoErro())
                .append("instancia", e.instancia());
        if (!fila.offer(doc)) {
            descartados.incrementAndGet();
        }
    }

    @Override
    public void registrar(EventoInicializacao e) {
        try {
            inicializacoes.insertOne(new Document("_id", e.id())
                    .append("instante", e.instante())
                    .append("aplicacao", e.aplicacao())
                    .append("versao", e.versao())
                    .append("ambiente", e.ambiente())
                    .append("instancia", e.instancia())
                    .append("regiao", e.regiao())
                    .append("tempoStartupMs", e.tempoStartupMs())
                    .append("tempoJvmMs", e.tempoJvmMs())
                    .append("versaoJava", e.versaoJava())
                    .append("sistemaOperacional", e.sistemaOperacional())
                    .append("processadores", e.processadores())
                    .append("memoriaMaximaMb", e.memoriaMaximaMb())
                    .append("ferramentasMcp", e.ferramentasMcp())
                    .append("cnaesNoCatalogo", e.cnaesNoCatalogo()));
        } catch (RuntimeException ex) {
            log.warnf("Nao foi possivel gravar a metrica de inicializacao: %s", ex.getMessage());
        }
    }

    private void descarregar() {
        List<Document> lote = new ArrayList<>(LIMITE_LOTE);
        fila.drainTo(lote, LIMITE_LOTE);
        if (lote.isEmpty()) {
            return;
        }
        try {
            chamadas.insertMany(lote);
        } catch (RuntimeException e) {
            descartados.addAndGet(lote.size());
            log.warnf("Lote de %d metricas descartado: %s", lote.size(), e.getMessage());
        }
    }

    @Override
    public long eventosDescartados() {
        return descartados.get();
    }

    // ------------------------------------------------------------------ leitura

    @Override
    public ResumoMetricas resumir(FiltroMetricas filtro) {
        Bson criterio = montarFiltro(filtro);
        long total = chamadas.countDocuments(criterio);
        if (total == 0) {
            return ResumoMetricas.vazio(filtro.desde(), filtro.ate());
        }

        Document geral = chamadas.aggregate(List.of(
                Aggregates.match(criterio),
                new Document("$group", new Document("_id", null)
                        .append("duracaoMedia", new Document("$avg", "$duracaoMs"))
                        .append("duracaoMaxima", new Document("$max", "$duracaoMs"))
                        .append("percentis", new Document("$percentile", new Document("input", "$duracaoMs")
                                .append("p", List.of(0.5, 0.95))
                                .append("method", "approximate"))))
        )).first();

        long sucessos = chamadas.countDocuments(Filters.and(criterio, Filters.eq("sucesso", true)));
        long lentas = chamadas.countDocuments(Filters.and(criterio, Filters.gte("duracaoMs", 1000)));

        return new ResumoMetricas(
                filtro.desde(), filtro.ate(), total, sucessos, total - sucessos,
                arredondar(numeroDouble(geral, "duracaoMedia")),
                percentil(geral, 0), percentil(geral, 1),
                numeroLong(geral, "duracaoMaxima"), lentas,
                agruparPorCanal(criterio),
                agruparPorOperacao(criterio, "chamadas"),
                agruparPorOperacao(criterio, "duracaoMedia"),
                agruparPorErro(criterio));
    }

    @Override
    public List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite) {
        List<EventoChamada> resultado = new ArrayList<>();
        chamadas.find(montarFiltro(filtro))
                .sort(Sorts.descending("instante"))
                .limit(limite)
                .forEach(d -> resultado.add(new EventoChamada(
                        d.getString("_id"), instante(d), CanalOrigem.de(d.getString("canal")),
                        d.getString("operacao"), d.getString("metodo"), d.getInteger("status"),
                        numeroLong(d, "duracaoMs"), Boolean.TRUE.equals(d.getBoolean("sucesso")),
                        d.getString("codigoErro"), d.getString("instancia"))));
        return resultado;
    }

    @Override
    public List<EventoInicializacao> ultimasInicializacoes(int limite) {
        List<EventoInicializacao> resultado = new ArrayList<>();
        inicializacoes.find().sort(Sorts.descending("instante")).limit(limite)
                .forEach(d -> resultado.add(new EventoInicializacao(
                        d.getString("_id"), instante(d), d.getString("aplicacao"), d.getString("versao"),
                        d.getString("ambiente"), d.getString("instancia"), d.getString("regiao"),
                        numeroLong(d, "tempoStartupMs"), numeroLong(d, "tempoJvmMs"),
                        d.getString("versaoJava"), d.getString("sistemaOperacional"),
                        (int) numeroLong(d, "processadores"), numeroLong(d, "memoriaMaximaMb"),
                        (int) numeroLong(d, "ferramentasMcp"), numeroLong(d, "cnaesNoCatalogo"))));
        return resultado;
    }

    // ------------------------------------------------------------------ apoio

    private static Bson montarFiltro(FiltroMetricas filtro) {
        List<Bson> condicoes = new ArrayList<>();
        condicoes.add(Filters.gte("instante", filtro.desde()));
        condicoes.add(Filters.lte("instante", filtro.ate()));
        if (filtro.canal() != null) {
            condicoes.add(Filters.eq("canal", filtro.canal().name()));
        }
        if (filtro.operacao() != null) {
            condicoes.add(Filters.eq("operacao", filtro.operacao()));
        }
        if (filtro.apenasErros()) {
            condicoes.add(Filters.eq("sucesso", false));
        }
        return Filters.and(condicoes);
    }

    private List<ResumoMetricas.PorCanal> agruparPorCanal(Bson criterio) {
        List<ResumoMetricas.PorCanal> resultado = new ArrayList<>();
        chamadas.aggregate(List.of(
                Aggregates.match(criterio),
                Aggregates.group("$canal",
                        Accumulators.sum("chamadas", 1),
                        Accumulators.avg("duracaoMedia", "$duracaoMs"),
                        Accumulators.sum("falhas", condicionalFalha())),
                Aggregates.sort(Sorts.descending("chamadas"))
        )).forEach(d -> resultado.add(new ResumoMetricas.PorCanal(
                String.valueOf(d.get("_id")), numeroLong(d, "chamadas"),
                arredondar(numeroDouble(d, "duracaoMedia")), numeroLong(d, "falhas"))));
        return resultado;
    }

    private List<ResumoMetricas.PorOperacao> agruparPorOperacao(Bson criterio, String ordenarPor) {
        List<ResumoMetricas.PorOperacao> resultado = new ArrayList<>();
        chamadas.aggregate(List.of(
                Aggregates.match(criterio),
                Aggregates.group(new Document("canal", "$canal").append("operacao", "$operacao"),
                        Accumulators.sum("chamadas", 1),
                        Accumulators.avg("duracaoMedia", "$duracaoMs"),
                        Accumulators.max("duracaoMaxima", "$duracaoMs"),
                        Accumulators.sum("falhas", condicionalFalha())),
                Aggregates.sort(Sorts.descending(ordenarPor)),
                Aggregates.limit(10)
        )).forEach(d -> {
            Document id = d.get("_id", Document.class);
            resultado.add(new ResumoMetricas.PorOperacao(
                    id.getString("canal"), id.getString("operacao"),
                    numeroLong(d, "chamadas"), arredondar(numeroDouble(d, "duracaoMedia")),
                    numeroLong(d, "duracaoMaxima"), numeroLong(d, "falhas")));
        });
        return resultado;
    }

    private List<ResumoMetricas.PorErro> agruparPorErro(Bson criterio) {
        List<ResumoMetricas.PorErro> resultado = new ArrayList<>();
        chamadas.aggregate(List.of(
                Aggregates.match(Filters.and(criterio, Filters.ne("codigoErro", null))),
                Aggregates.group("$codigoErro",
                        Accumulators.sum("ocorrencias", 1),
                        Accumulators.last("ultimaOperacao", "$operacao")),
                Aggregates.sort(Sorts.descending("ocorrencias")),
                Aggregates.limit(10)
        )).forEach(d -> resultado.add(new ResumoMetricas.PorErro(
                String.valueOf(d.get("_id")), numeroLong(d, "ocorrencias"), d.getString("ultimaOperacao"))));
        return resultado;
    }

    private static Document condicionalFalha() {
        return new Document("$cond", List.of(new Document("$eq", List.of("$sucesso", false)), 1, 0));
    }

    private static long percentil(Document doc, int indice) {
        if (doc != null && doc.get("percentis") instanceof List<?> valores
                && valores.size() > indice && valores.get(indice) instanceof Number n) {
            return Math.round(n.doubleValue());
        }
        return 0L;
    }

    private static Instant instante(Document d) {
        Object valor = d.get("instante");
        if (valor instanceof Instant i) {
            return i;
        }
        return valor instanceof java.util.Date date ? date.toInstant() : Instant.now();
    }

    private static long numeroLong(Document doc, String campo) {
        return doc != null && doc.get(campo) instanceof Number n ? n.longValue() : 0L;
    }

    private static double numeroDouble(Document doc, String campo) {
        return doc != null && doc.get(campo) instanceof Number n ? n.doubleValue() : 0d;
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10d) / 10d;
    }
}
