package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.adapter.out.persistence.mongo.document.EmpresaDocument;
import br.com.mariposa.adapter.out.persistence.mongo.mapper.EmpresaDocumentMapper;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.bson.Document;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ArrayOperators;
import org.springframework.data.mongodb.core.aggregation.ConvertOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

/**
 * Adapter de saida: implementa {@link EmpresaRepositoryPort} sobre o MongoDB.
 *
 * <p>Toda a "sujeira" de infraestrutura mora aqui -- {@code Criteria}, agregacoes,
 * indices, tratamento de chave duplicada. O servico de aplicacao continua vendo
 * apenas a interface.
 */
@Repository
public class EmpresaMongoAdapter implements EmpresaRepositoryPort {

    private static final List<String> CAMPOS_ORDENAVEIS =
            List.of("razaoSocial", "nomeFantasia", "cnpj", "criadoEm", "atualizadoEm", "status");

    private final MongoTemplate mongo;

    public EmpresaMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Empresa salvar(Empresa empresa) {
        try {
            EmpresaDocument salvo = mongo.save(EmpresaDocumentMapper.paraDocumento(empresa));
            return EmpresaDocumentMapper.paraDominio(salvo);
        } catch (DuplicateKeyException e) {
            // Corrida entre duas requisicoes com o mesmo CNPJ: o indice unico e a
            // ultima linha de defesa, e traduzimos para a excecao de dominio.
            throw new EmpresaJaCadastradaException(empresa.cnpj());
        }
    }

    @Override
    public Optional<Empresa> porId(EmpresaId id) {
        return Optional.ofNullable(mongo.findById(id.valor(), EmpresaDocument.class))
                .map(EmpresaDocumentMapper::paraDominio);
    }

    @Override
    public Optional<Empresa> porCnpj(Cnpj cnpj) {
        Query query = new Query(Criteria.where("cnpj").is(cnpj.valor()));
        return Optional.ofNullable(mongo.findOne(query, EmpresaDocument.class))
                .map(EmpresaDocumentMapper::paraDominio);
    }

    @Override
    public boolean existePorCnpj(Cnpj cnpj) {
        return mongo.exists(new Query(Criteria.where("cnpj").is(cnpj.valor())), EmpresaDocument.class);
    }

    @Override
    public void remover(EmpresaId id) {
        mongo.remove(new Query(Criteria.where("_id").is(id.valor())), EmpresaDocument.class);
    }

    @Override
    public PaginaEmpresas listar(FiltroEmpresas filtro) {
        Query query = new Query(montarCriteria(filtro));
        long total = mongo.count(query, EmpresaDocument.class);
        if (total == 0) {
            return PaginaEmpresas.vazia(filtro.pagina(), filtro.tamanho());
        }

        query.with(Sort.by(filtro.ascendente() ? Sort.Direction.ASC : Sort.Direction.DESC, campoOrdenacao(filtro)))
             .skip((long) filtro.pagina() * filtro.tamanho())
             .limit(filtro.tamanho());

        List<Empresa> conteudo = mongo.find(query, EmpresaDocument.class).stream()
                .map(EmpresaDocumentMapper::paraDominio)
                .toList();

        return PaginaEmpresas.de(conteudo, filtro.pagina(), filtro.tamanho(), total);
    }

    @Override
    public ResumoEmpresas resumo() {
        long total = mongo.count(new Query(), EmpresaDocument.class);
        if (total == 0) {
            return ResumoEmpresas.vazio();
        }

        long ativas = contar(Criteria.where("status").is(StatusEmpresa.ATIVA.name()));
        long ativasNaReceita = contar(Criteria.where("situacaoCadastral").is(SituacaoCadastral.ATIVA.name()));
        long recentes = contar(Criteria.where("criadoEm")
                .gte(Instant.now().minus(30, ChronoUnit.DAYS)));

        Totais totais = somarTotais();

        return new ResumoEmpresas(
                total,
                ativas,
                total - ativas,
                ativasNaReceita,
                recentes,
                totais.representantes(),
                totais.capitalSocial(),
                agruparPorUf(),
                agruparPorCnaePrincipal());
    }

    // ------------------------------------------------------------------ apoio

    private long contar(Criteria criteria) {
        return mongo.count(new Query(criteria), EmpresaDocument.class);
    }

    private static Criteria montarCriteria(FiltroEmpresas filtro) {
        List<Criteria> condicoes = new ArrayList<>();

        if (filtro.temTermo()) {
            String regex = Pattern.quote(filtro.termo());
            String somenteDigitos = filtro.termo().replaceAll("\\D", "");
            List<Criteria> ou = new ArrayList<>(List.of(
                    Criteria.where("razaoSocial").regex(regex, "i"),
                    Criteria.where("nomeFantasia").regex(regex, "i")));
            if (!somenteDigitos.isEmpty()) {
                ou.add(Criteria.where("cnpj").regex("^" + Pattern.quote(somenteDigitos)));
            }
            condicoes.add(new Criteria().orOperator(ou.toArray(Criteria[]::new)));
        }
        if (filtro.status() != null) {
            condicoes.add(Criteria.where("status").is(filtro.status().name()));
        }
        if (filtro.uf() != null) {
            condicoes.add(Criteria.where("endereco.uf").is(filtro.uf()));
        }
        if (filtro.cnae() != null) {
            condicoes.add(Criteria.where("atividades.codigo").is(filtro.cnae()));
        }

        return condicoes.isEmpty() ? new Criteria() : new Criteria().andOperator(condicoes.toArray(Criteria[]::new));
    }

    /** Impede ordenacao por campo arbitrario vindo da query string. */
    private static String campoOrdenacao(FiltroEmpresas filtro) {
        return CAMPOS_ORDENAVEIS.contains(filtro.ordenarPor()) ? filtro.ordenarPor() : "criadoEm";
    }

    private Totais somarTotais() {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.project()
                        // $toDecimal deixa a soma imune ao formato gravado (string ou Decimal128),
                        // inclusive para documentos criados antes de MongoConfiguration existir.
                        .and(ConvertOperators.ToDecimal.toDecimal("$capitalSocial")).as("capitalSocial")
                        .and(ArrayOperators.Size.lengthOfArray("representantes")).as("qtdRepresentantes"),
                Aggregation.group()
                        .sum("capitalSocial").as("capitalTotal")
                        .sum("qtdRepresentantes").as("representantesTotal"));

        AggregationResults<Document> resultado =
                mongo.aggregate(agregacao, EmpresaDocument.class, Document.class);
        Document doc = resultado.getUniqueMappedResult();
        if (doc == null) {
            return new Totais(0, BigDecimal.ZERO);
        }
        Number representantes = doc.get("representantesTotal", Number.class);
        Number capital = doc.get("capitalTotal", Number.class);
        return new Totais(
                representantes == null ? 0 : representantes.longValue(),
                capital == null ? BigDecimal.ZERO : BigDecimal.valueOf(capital.doubleValue()));
    }

    private List<ResumoEmpresas.Contagem> agruparPorUf() {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("endereco.uf").exists(true)),
                Aggregation.group("endereco.uf").count().as("quantidade"),
                Aggregation.sort(Sort.Direction.DESC, "quantidade"),
                Aggregation.limit(10));

        return mongo.aggregate(agregacao, EmpresaDocument.class, Document.class)
                .getMappedResults().stream()
                .map(d -> new ResumoEmpresas.Contagem(
                        String.valueOf(d.get("_id")),
                        String.valueOf(d.get("_id")),
                        numero(d.get("quantidade"))))
                .toList();
    }

    private List<ResumoEmpresas.Contagem> agruparPorCnaePrincipal() {
        Aggregation agregacao = Aggregation.newAggregation(
                Aggregation.unwind("atividades"),
                Aggregation.match(Criteria.where("atividades.principal").is(true)),
                Aggregation.group("atividades.codigo")
                        .count().as("quantidade")
                        .first("atividades.descricao").as("descricao"),
                Aggregation.sort(Sort.Direction.DESC, "quantidade"),
                Aggregation.limit(5));

        return mongo.aggregate(agregacao, EmpresaDocument.class, Document.class)
                .getMappedResults().stream()
                .map(d -> new ResumoEmpresas.Contagem(
                        String.valueOf(d.get("_id")),
                        String.valueOf(d.get("descricao")),
                        numero(d.get("quantidade"))))
                .toList();
    }

    private static long numero(Object valor) {
        return valor instanceof Number n ? n.longValue() : 0L;
    }

    private record Totais(long representantes, BigDecimal capitalSocial) {
    }
}
