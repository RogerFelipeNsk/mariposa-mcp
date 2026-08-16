package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.application.port.out.EmpresaRepositoryPort;
import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.exception.EmpresaJaCadastradaException;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.EmpresaId;
import br.com.mariposa.domain.model.empresa.SituacaoCadastral;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import br.com.mariposa.domain.model.vo.Cnpj;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Adapter de persistencia de empresas sobre o driver do MongoDB.
 *
 * <p>Implementa exatamente a mesma porta que a versao Spring
 * ({@link EmpresaRepositoryPort}) -- o servico de aplicacao nao percebe a troca.
 *
 * <p>A diferenca visivel: sem Spring Data, os filtros vem de
 * {@code com.mongodb.client.model.Filters} em vez de {@code Criteria}, e as
 * agregacoes sao montadas com {@code Aggregates}/{@code Document} em vez do
 * builder tipado. Mais proximo do banco, menos acucar.
 */
@ApplicationScoped
public class EmpresaMongoAdapter implements EmpresaRepositoryPort {

    private static final Logger log = Logger.getLogger(EmpresaMongoAdapter.class);
    private static final List<String> CAMPOS_ORDENAVEIS =
            List.of("razaoSocial", "nomeFantasia", "cnpj", "criadoEm", "atualizadoEm", "status");

    private final MongoCollection<Document> empresas;

    public EmpresaMongoAdapter(
            MongoClient mongo,
            @ConfigProperty(name = "mariposa.mongodb.database") String banco) {
        this.empresas = mongo.getDatabase(banco).getCollection("empresas");
    }

    /**
     * Cria os indices no boot.
     *
     * <p>No Spring isso vinha de graca com {@code auto-index-creation} e as
     * anotacoes no documento. Aqui e explicito -- e o indice unico em CNPJ e o que
     * transforma uma corrida entre duas requisicoes em erro de negocio, entao ele
     * nao pode faltar.
     */
    void aoIniciar(@Observes StartupEvent evento) {
        try {
            empresas.createIndex(Indexes.ascending("cnpj"), new IndexOptions().unique(true));
            empresas.createIndex(Indexes.ascending("razaoSocial"));
            empresas.createIndex(Indexes.ascending("status"));
            empresas.createIndex(Indexes.descending("criadoEm"));
        } catch (RuntimeException e) {
            log.warnf("Nao foi possivel criar os indices de empresas: %s", e.getMessage());
        }
    }

    @Override
    public Empresa salvar(Empresa empresa) {
        try {
            empresas.replaceOne(
                    Filters.eq("_id", empresa.id().valor()),
                    DocumentoEmpresa.deDominio(empresa),
                    new ReplaceOptions().upsert(true));
            return empresa;
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == com.mongodb.ErrorCategory.DUPLICATE_KEY) {
                throw new EmpresaJaCadastradaException(empresa.cnpj());
            }
            throw e;
        }
    }

    @Override
    public Optional<Empresa> porId(EmpresaId id) {
        return Optional.ofNullable(empresas.find(Filters.eq("_id", id.valor())).first())
                .map(DocumentoEmpresa::paraDominio);
    }

    @Override
    public Optional<Empresa> porCnpj(Cnpj cnpj) {
        return Optional.ofNullable(empresas.find(Filters.eq("cnpj", cnpj.valor())).first())
                .map(DocumentoEmpresa::paraDominio);
    }

    @Override
    public boolean existePorCnpj(Cnpj cnpj) {
        return empresas.countDocuments(Filters.eq("cnpj", cnpj.valor())) > 0;
    }

    @Override
    public void remover(EmpresaId id) {
        empresas.deleteOne(Filters.eq("_id", id.valor()));
    }

    @Override
    public PaginaEmpresas listar(FiltroEmpresas filtro) {
        Bson criterio = montarFiltro(filtro);
        long total = empresas.countDocuments(criterio);
        if (total == 0) {
            return PaginaEmpresas.vazia(filtro.pagina(), filtro.tamanho());
        }

        String campo = CAMPOS_ORDENAVEIS.contains(filtro.ordenarPor()) ? filtro.ordenarPor() : "criadoEm";
        List<Empresa> conteudo = new ArrayList<>();
        empresas.find(criterio)
                .sort(filtro.ascendente() ? Sorts.ascending(campo) : Sorts.descending(campo))
                .skip(filtro.pagina() * filtro.tamanho())
                .limit(filtro.tamanho())
                .forEach(d -> conteudo.add(DocumentoEmpresa.paraDominio(d)));

        return PaginaEmpresas.de(conteudo, filtro.pagina(), filtro.tamanho(), total);
    }

    @Override
    public ResumoEmpresas resumo() {
        long total = empresas.countDocuments();
        if (total == 0) {
            return ResumoEmpresas.vazio();
        }

        long ativas = empresas.countDocuments(Filters.eq("status", StatusEmpresa.ATIVA.name()));
        long ativasNaReceita = empresas.countDocuments(
                Filters.eq("situacaoCadastral", SituacaoCadastral.ATIVA.name()));
        long recentes = empresas.countDocuments(
                Filters.gte("criadoEm", Instant.now().minus(30, ChronoUnit.DAYS)));

        Document totais = empresas.aggregate(List.of(
                Aggregates.project(new Document("capitalSocial", new Document("$toDecimal", "$capitalSocial"))
                        .append("qtdRepresentantes", new Document("$size", "$representantes"))),
                Aggregates.group(null,
                        com.mongodb.client.model.Accumulators.sum("capitalTotal", "$capitalSocial"),
                        com.mongodb.client.model.Accumulators.sum("representantesTotal", "$qtdRepresentantes"))
        )).first();

        return new ResumoEmpresas(
                total, ativas, total - ativas, ativasNaReceita, recentes,
                numeroLong(totais, "representantesTotal"),
                dinheiro(totais),
                agruparPorUf(),
                agruparPorCnaePrincipal());
    }

    // ------------------------------------------------------------------ apoio

    private static Bson montarFiltro(FiltroEmpresas filtro) {
        List<Bson> condicoes = new ArrayList<>();

        if (filtro.temTermo()) {
            String regex = Pattern.quote(filtro.termo());
            String digitos = filtro.termo().replaceAll("\\D", "");
            List<Bson> ou = new ArrayList<>(List.of(
                    Filters.regex("razaoSocial", regex, "i"),
                    Filters.regex("nomeFantasia", regex, "i")));
            if (!digitos.isEmpty()) {
                ou.add(Filters.regex("cnpj", "^" + Pattern.quote(digitos)));
            }
            condicoes.add(Filters.or(ou));
        }
        if (filtro.status() != null) {
            condicoes.add(Filters.eq("status", filtro.status().name()));
        }
        if (filtro.uf() != null) {
            condicoes.add(Filters.eq("endereco.uf", filtro.uf()));
        }
        if (filtro.cnae() != null) {
            condicoes.add(Filters.eq("atividades.codigo", filtro.cnae()));
        }
        return condicoes.isEmpty() ? new Document() : Filters.and(condicoes);
    }

    private List<ResumoEmpresas.Contagem> agruparPorUf() {
        List<ResumoEmpresas.Contagem> resultado = new ArrayList<>();
        empresas.aggregate(List.of(
                Aggregates.match(Filters.exists("endereco.uf")),
                Aggregates.group("$endereco.uf", com.mongodb.client.model.Accumulators.sum("quantidade", 1)),
                Aggregates.sort(Sorts.descending("quantidade")),
                Aggregates.limit(10)
        )).forEach(d -> resultado.add(new ResumoEmpresas.Contagem(
                String.valueOf(d.get("_id")), String.valueOf(d.get("_id")), numeroLong(d, "quantidade"))));
        return resultado;
    }

    private List<ResumoEmpresas.Contagem> agruparPorCnaePrincipal() {
        List<ResumoEmpresas.Contagem> resultado = new ArrayList<>();
        empresas.aggregate(List.of(
                Aggregates.unwind("$atividades"),
                Aggregates.match(Filters.eq("atividades.principal", true)),
                Aggregates.group("$atividades.codigo",
                        com.mongodb.client.model.Accumulators.sum("quantidade", 1),
                        com.mongodb.client.model.Accumulators.first("descricao", "$atividades.descricao")),
                Aggregates.sort(Sorts.descending("quantidade")),
                Aggregates.limit(5)
        )).forEach(d -> resultado.add(new ResumoEmpresas.Contagem(
                String.valueOf(d.get("_id")), String.valueOf(d.get("descricao")), numeroLong(d, "quantidade"))));
        return resultado;
    }

    private static long numeroLong(Document doc, String campo) {
        return doc != null && doc.get(campo) instanceof Number n ? n.longValue() : 0L;
    }

    private static BigDecimal dinheiro(Document doc) {
        if (doc == null) {
            return BigDecimal.ZERO;
        }
        Object valor = doc.get("capitalTotal");
        if (valor instanceof org.bson.types.Decimal128 decimal) {
            return decimal.bigDecimalValue();
        }
        return valor instanceof Number n ? BigDecimal.valueOf(n.doubleValue()) : BigDecimal.ZERO;
    }
}
