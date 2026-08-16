package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.WriteModel;
import jakarta.enterprise.context.ApplicationScoped;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Catalogo local de CNAEs sobre o driver do MongoDB. */
@ApplicationScoped
public class CnaeMongoAdapter implements CnaeRepositoryPort {

    private final MongoCollection<Document> cnaes;

    public CnaeMongoAdapter(
            MongoClient mongo,
            @ConfigProperty(name = "mariposa.mongodb.database") String banco) {
        this.cnaes = mongo.getDatabase(banco).getCollection("cnaes");
    }

    @Override
    public long salvarTodos(Collection<Cnae> lista) {
        if (lista.isEmpty()) {
            return 0;
        }
        List<WriteModel<Document>> operacoes = new ArrayList<>(lista.size());
        for (Cnae cnae : lista) {
            Document doc = new Document("_id", cnae.codigo())
                    .append("descricao", cnae.descricao())
                    .append("busca", normalizar(cnae.descricao()));
            operacoes.add(new ReplaceOneModel<>(
                    Filters.eq("_id", cnae.codigo()), doc, new ReplaceOptions().upsert(true)));
        }
        var resultado = cnaes.bulkWrite(operacoes);
        return resultado.getUpserts().size() + resultado.getModifiedCount();
    }

    @Override
    public Optional<Cnae> porCodigo(String codigo) {
        String normalizado = AtividadeEconomica.normalizarCodigo(codigo);
        return Optional.ofNullable(cnaes.find(Filters.eq("_id", normalizado)).first())
                .map(CnaeMongoAdapter::paraDominio);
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
        cnaes.find(Filters.in("_id", normalizados))
                .forEach(d -> encontrados.put(d.getString("_id"), paraDominio(d)));

        return normalizados.stream().map(encontrados::get).filter(Objects::nonNull).toList();
    }

    @Override
    public List<Cnae> buscar(String termo, int limite) {
        Bson filtro = new Document();
        if (termo != null && !termo.isBlank()) {
            String digitos = termo.replaceAll("\\D", "");
            String busca = Pattern.quote(normalizar(termo));
            if (!digitos.isEmpty() && digitos.length() >= termo.trim().length() - 2) {
                filtro = Filters.or(
                        Filters.regex("_id", "^" + Pattern.quote(digitos)),
                        Filters.regex("_id", "^0" + Pattern.quote(digitos)),
                        Filters.regex("busca", busca));
            } else {
                filtro = Filters.regex("busca", busca);
            }
        }
        List<Cnae> resultado = new ArrayList<>();
        cnaes.find(filtro).sort(Sorts.ascending("_id")).limit(limite)
                .forEach(d -> resultado.add(paraDominio(d)));
        return resultado;
    }

    @Override
    public long contar() {
        return cnaes.countDocuments();
    }

    private static Cnae paraDominio(Document d) {
        return new Cnae(d.getString("_id"), d.getString("descricao"));
    }

    /** Minusculas e sem acento -- mesma normalizacao da versao Spring. */
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return semAcento.toLowerCase(Locale.ROOT).trim();
    }
}
