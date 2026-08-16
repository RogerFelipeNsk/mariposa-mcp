package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.adapter.out.persistence.mongo.document.CnaeDocument;
import br.com.mariposa.adapter.out.persistence.mongo.mapper.CnaeDocumentMapper;
import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

/**
 * Adapter de saida do catalogo local de CNAEs.
 *
 * <p>A replicacao usa {@code bulkOps} com upsert: rodar a sincronizacao duas vezes
 * nao duplica nada e nao apaga o catalogo entre uma escrita e outra.
 */
@Repository
public class CnaeMongoAdapter implements CnaeRepositoryPort {

    private final MongoTemplate mongo;

    public CnaeMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public long salvarTodos(Collection<Cnae> cnaes) {
        if (cnaes.isEmpty()) {
            return 0;
        }
        BulkOperations bulk = mongo.bulkOps(BulkOperations.BulkMode.UNORDERED, CnaeDocument.class);
        for (Cnae cnae : cnaes) {
            CnaeDocument doc = CnaeDocumentMapper.paraDocumento(cnae);
            bulk.upsert(
                    new Query(Criteria.where("_id").is(doc.codigo())),
                    new Update()
                            .set("descricao", doc.descricao())
                            .set("busca", doc.busca()));
        }
        var resultado = bulk.execute();
        return resultado.getUpserts().size() + resultado.getModifiedCount();
    }

    @Override
    public Optional<Cnae> porCodigo(String codigo) {
        String normalizado = AtividadeEconomica.normalizarCodigo(codigo);
        return Optional.ofNullable(mongo.findById(normalizado, CnaeDocument.class))
                .map(CnaeDocumentMapper::paraDominio);
    }

    @Override
    public List<Cnae> porCodigos(Collection<String> codigos) {
        if (codigos.isEmpty()) {
            return List.of();
        }
        List<String> normalizados = codigos.stream()
                .map(AtividadeEconomica::normalizarCodigo)
                .distinct()
                .toList();

        Map<String, Cnae> encontrados = new LinkedHashMap<>();
        mongo.find(new Query(Criteria.where("_id").in(normalizados)), CnaeDocument.class)
                .forEach(doc -> encontrados.put(doc.codigo(), CnaeDocumentMapper.paraDominio(doc)));

        // Devolve na ordem pedida pelo chamador, ignorando os que nao existem.
        return normalizados.stream()
                .map(encontrados::get)
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    @Override
    public List<Cnae> buscar(String termo, int limite) {
        Query query = new Query().limit(limite);

        if (termo != null && !termo.isBlank()) {
            String digitos = termo.replaceAll("\\D", "");
            String busca = Pattern.quote(CnaeDocumentMapper.normalizar(termo));
            if (!digitos.isEmpty() && digitos.length() >= termo.trim().length() - 2) {
                // Parece um codigo: casa pelo prefixo do _id, com e sem zero a esquerda.
                query.addCriteria(new Criteria().orOperator(
                        Criteria.where("_id").regex("^" + Pattern.quote(digitos)),
                        Criteria.where("_id").regex("^0" + Pattern.quote(digitos)),
                        Criteria.where("busca").regex(busca)));
            } else {
                query.addCriteria(Criteria.where("busca").regex(busca));
            }
        }

        return mongo.find(query, CnaeDocument.class).stream()
                .map(CnaeDocumentMapper::paraDominio)
                .sorted(Comparator.comparing(Cnae::codigo))
                .toList();
    }

    @Override
    public long contar() {
        return mongo.count(new Query(), CnaeDocument.class);
    }
}
