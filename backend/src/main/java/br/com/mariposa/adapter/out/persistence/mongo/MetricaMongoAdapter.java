package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.adapter.out.persistence.mongo.document.MetricaChamadaDocument;
import br.com.mariposa.adapter.out.persistence.mongo.document.MetricaInicializacaoDocument;
import br.com.mariposa.adapter.out.persistence.mongo.mapper.MetricaDocumentMapper;
import br.com.mariposa.application.port.out.MetricaRepositoryPort;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

/**
 * Adapter de saida das metricas.
 *
 * <p>O ponto sensivel aqui e a escrita: ela acontece no meio do caminho de toda
 * requisicao. Se fosse sincrona, cada chamada da API pagaria uma ida ao Atlas --
 * a metrica passaria a ser o gargalo que ela deveria medir.
 *
 * <p>Por isso {@link #registrar(EventoChamada)} apenas <b>enfileira</b>:
 * <ul>
 *   <li>fila limitada: cheia, o evento e descartado e contabilizado. Preferimos
 *       perder metrica a segurar requisicao;</li>
 *   <li>uma thread de fundo drena a fila em lotes, gravando com {@code insert}
 *       em massa a cada intervalo;</li>
 *   <li>no shutdown, o que sobrou na fila e gravado antes de sair.</li>
 * </ul>
 */
@Repository
public class MetricaMongoAdapter implements MetricaRepositoryPort {

    private static final Logger log = LoggerFactory.getLogger(MetricaMongoAdapter.class);
    private static final int LIMITE_LOTE = 500;

    private final MongoTemplate mongo;
    private final BlockingQueue<MetricaChamadaDocument> fila;
    private final ScheduledExecutorService descarregador;
    private final AtomicLong descartados = new AtomicLong();

    public MetricaMongoAdapter(
            MongoTemplate mongo,
            @Value("${mariposa.metricas.tamanho-fila:10000}") int tamanhoFila,
            @Value("${mariposa.metricas.intervalo-descarga-ms:2000}") long intervaloMs) {

        this.mongo = mongo;
        this.fila = new ArrayBlockingQueue<>(tamanhoFila);
        this.descarregador = Executors.newSingleThreadScheduledExecutor(tarefa -> {
            Thread t = new Thread(tarefa, "metricas-descarga");
            t.setDaemon(true); // nao impede a JVM de encerrar
            return t;
        });
        this.descarregador.scheduleWithFixedDelay(
                this::descarregar, intervaloMs, intervaloMs, TimeUnit.MILLISECONDS);
    }

    // ------------------------------------------------------------------ escrita

    @Override
    public void registrar(EventoChamada evento) {
        // offer() nao bloqueia: devolve false se a fila estiver cheia.
        if (!fila.offer(MetricaDocumentMapper.paraDocumento(evento))) {
            descartados.incrementAndGet();
        }
    }

    @Override
    public void registrar(EventoInicializacao evento) {
        try {
            mongo.insert(MetricaDocumentMapper.paraDocumento(evento));
        } catch (RuntimeException e) {
            log.warn("Nao foi possivel gravar a metrica de inicializacao: {}", e.getMessage());
        }
    }

    /** Drena a fila e grava em lote. Roda na thread de fundo. */
    private void descarregar() {
        List<MetricaChamadaDocument> lote = new ArrayList<>(LIMITE_LOTE);
        fila.drainTo(lote, LIMITE_LOTE);
        if (lote.isEmpty()) {
            return;
        }
        try {
            mongo.insert(lote, MetricaChamadaDocument.class);
        } catch (RuntimeException e) {
            // Metricas sao descartaveis: perder um lote nao justifica reprocessar
            // nem crescer a fila indefinidamente.
            descartados.addAndGet(lote.size());
            log.warn("Lote de {} metricas descartado: {}", lote.size(), e.getMessage());
        }
    }

    @PreDestroy
    void encerrar() {
        descarregador.shutdown();
        descarregar(); // ultima descarga antes de sair
        long perdidos = descartados.get();
        if (perdidos > 0) {
            log.info("Metricas descartadas nesta execucao: {}", perdidos);
        }
    }

    @Override
    public long eventosDescartados() {
        return descartados.get();
    }

    // ------------------------------------------------------------------ leitura

    @Override
    public ResumoMetricas resumir(FiltroMetricas filtro) {
        Criteria criteria = montarCriteria(filtro);
        long total = mongo.count(new Query(criteria), MetricaChamadaDocument.class);
        if (total == 0) {
            return ResumoMetricas.vazio(filtro.desde(), filtro.ate());
        }

        Document geral = agregarGeral(criteria);
        long sucessos = mongo.count(
                new Query(new Criteria().andOperator(criteria, Criteria.where("sucesso").is(true))),
                MetricaChamadaDocument.class);

        return new ResumoMetricas(
                filtro.desde(),
                filtro.ate(),
                total,
                sucessos,
                total - sucessos,
                arredondar(numeroDouble(geral, "duracaoMedia")),
                percentil(geral, 0),
                percentil(geral, 1),
                numeroLong(geral, "duracaoMaxima"),
                mongo.count(
                        new Query(new Criteria().andOperator(criteria, Criteria.where("duracaoMs").gte(1000))),
                        MetricaChamadaDocument.class),
                agruparPorCanal(criteria),
                agruparPorOperacao(criteria, "chamadas"),
                agruparPorOperacao(criteria, "duracaoMedia"),
                agruparPorErro(criteria));
    }

    @Override
    public List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite) {
        Query query = new Query(montarCriteria(filtro))
                .with(Sort.by(Sort.Direction.DESC, "instante"))
                .limit(limite);
        return mongo.find(query, MetricaChamadaDocument.class).stream()
                .map(MetricaDocumentMapper::paraDominio)
                .toList();
    }

    @Override
    public List<EventoInicializacao> ultimasInicializacoes(int limite) {
        Query query = new Query()
                .with(Sort.by(Sort.Direction.DESC, "instante"))
                .limit(limite);
        return mongo.find(query, MetricaInicializacaoDocument.class).stream()
                .map(MetricaDocumentMapper::paraDominio)
                .toList();
    }

    // ------------------------------------------------------------------ apoio

    private static Criteria montarCriteria(FiltroMetricas filtro) {
        List<Criteria> condicoes = new ArrayList<>();
        condicoes.add(Criteria.where("instante").gte(filtro.desde()).lte(filtro.ate()));
        if (filtro.canal() != null) {
            condicoes.add(Criteria.where("canal").is(filtro.canal().name()));
        }
        if (filtro.operacao() != null) {
            condicoes.add(Criteria.where("operacao").is(filtro.operacao()));
        }
        if (filtro.apenasErros()) {
            condicoes.add(Criteria.where("sucesso").is(false));
        }
        return new Criteria().andOperator(condicoes.toArray(Criteria[]::new));
    }

    /**
     * Media, maximo e percentis numa unica passada.
     *
     * <p>{@code $percentile} e um acumulador nativo do MongoDB 7+. Nao ha builder
     * tipado para ele no Spring Data, entao o estagio vai como documento cru --
     * ainda assim o calculo acontece no banco, nao aqui.
     */
    private Document agregarGeral(Criteria criteria) {
        AggregationOperation grupo = contexto -> Document.parse("""
                {"$group": {
                   "_id": null,
                   "duracaoMedia": {"$avg": "$duracaoMs"},
                   "duracaoMaxima": {"$max": "$duracaoMs"},
                   "percentis": {"$percentile": {
                       "input": "$duracaoMs", "p": [0.5, 0.95], "method": "approximate"}}
                }}""");

        Aggregation agregacao = Aggregation.newAggregation(Aggregation.match(criteria), grupo);
        Document resultado = mongo
                .aggregate(agregacao, MetricaChamadaDocument.class, Document.class)
                .getUniqueMappedResult();
        return resultado == null ? new Document() : resultado;
    }

    private List<ResumoMetricas.PorCanal> agruparPorCanal(Criteria criteria) {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group("canal")
                        .count().as("chamadas")
                        .avg("duracaoMs").as("duracaoMedia")
                        .sum(condicionalFalha()).as("falhas"),
                Aggregation.sort(Sort.Direction.DESC, "chamadas"));

        return mongo.aggregate(agregacao, MetricaChamadaDocument.class, Document.class)
                .getMappedResults().stream()
                .map(d -> new ResumoMetricas.PorCanal(
                        texto(d, "_id"),
                        numeroLong(d, "chamadas"),
                        arredondar(numeroDouble(d, "duracaoMedia")),
                        numeroLong(d, "falhas")))
                .toList();
    }

    private List<ResumoMetricas.PorOperacao> agruparPorOperacao(Criteria criteria, String ordenarPor) {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group("canal", "operacao")
                        .count().as("chamadas")
                        .avg("duracaoMs").as("duracaoMedia")
                        .max("duracaoMs").as("duracaoMaxima")
                        .sum(condicionalFalha()).as("falhas"),
                Aggregation.sort(Sort.Direction.DESC, ordenarPor),
                Aggregation.limit(10));

        return mongo.aggregate(agregacao, MetricaChamadaDocument.class, Document.class)
                .getMappedResults().stream()
                .map(d -> new ResumoMetricas.PorOperacao(
                        texto(d, "canal"),
                        texto(d, "operacao"),
                        numeroLong(d, "chamadas"),
                        arredondar(numeroDouble(d, "duracaoMedia")),
                        numeroLong(d, "duracaoMaxima"),
                        numeroLong(d, "falhas")))
                .toList();
    }

    private List<ResumoMetricas.PorErro> agruparPorErro(Criteria criteria) {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.match(new Criteria().andOperator(
                        criteria, Criteria.where("codigoErro").ne(null))),
                Aggregation.group("codigoErro")
                        .count().as("ocorrencias")
                        .last("operacao").as("ultimaOperacao"),
                Aggregation.sort(Sort.Direction.DESC, "ocorrencias"),
                Aggregation.limit(10));

        return mongo.aggregate(agregacao, MetricaChamadaDocument.class, Document.class)
                .getMappedResults().stream()
                .map(d -> new ResumoMetricas.PorErro(
                        texto(d, "_id"), numeroLong(d, "ocorrencias"), texto(d, "ultimaOperacao")))
                .toList();
    }

    /** {@code $sum} de 1 quando a chamada falhou -- conta falhas dentro do mesmo grupo. */
    private static org.springframework.data.mongodb.core.aggregation.AggregationExpression condicionalFalha() {
        return contexto -> Document.parse("{\"$cond\": [{\"$eq\": [\"$sucesso\", false]}, 1, 0]}");
    }

    private static long percentil(Document doc, int indice) {
        Object lista = doc.get("percentis");
        if (lista instanceof List<?> valores && valores.size() > indice
                && valores.get(indice) instanceof Number n) {
            return Math.round(n.doubleValue());
        }
        return 0L;
    }

    /**
     * Le um campo do resultado da agregacao.
     *
     * <p>Agrupar por uma chave so poe o valor em {@code _id}; agrupar por varias
     * poe um subdocumento em {@code _id} com uma entrada por chave. Este metodo
     * cobre os dois casos -- ignorar o segundo foi o que deixou canal e operacao
     * nulos no primeiro teste.
     */
    private static String texto(Document doc, String campo) {
        Object valor = doc.get(campo);
        if (valor != null) {
            return String.valueOf(valor);
        }
        if (doc.get("_id") instanceof Document composto && composto.get(campo) != null) {
            return String.valueOf(composto.get(campo));
        }
        return null;
    }

    private static long numeroLong(Document doc, String campo) {
        return doc.get(campo) instanceof Number n ? n.longValue() : 0L;
    }

    private static double numeroDouble(Document doc, String campo) {
        return doc.get(campo) instanceof Number n ? n.doubleValue() : 0d;
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10d) / 10d;
    }
}
