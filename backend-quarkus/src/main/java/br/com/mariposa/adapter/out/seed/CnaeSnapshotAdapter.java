package br.com.mariposa.adapter.out.seed;

import br.com.mariposa.application.port.out.SnapshotCnaePort;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.model.cnae.Cnae;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.jboss.logging.Logger;

/**
 * Le o snapshot versionado do catalogo de CNAEs do classpath.
 *
 * <p>No Spring isso vinha via {@code Resource} injetado; aqui usamos o
 * classloader direto -- e o mesmo arquivo, byte a byte, copiado do outro projeto.
 */
@ApplicationScoped
public class CnaeSnapshotAdapter implements SnapshotCnaePort {

    private static final Logger log = Logger.getLogger(CnaeSnapshotAdapter.class);
    private static final String CAMINHO = "data/cnaes.json";

    @Inject
    ObjectMapper objectMapper;

    @Override
    public List<Cnae> carregar() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(CAMINHO)) {
            if (in == null) {
                throw new ConsultaExternaException("Snapshot de CNAEs nao encontrado: " + CAMINHO);
            }
            List<ItemSnapshot> itens = objectMapper.readValue(in, new TypeReference<>() {
            });
            List<Cnae> cnaes = itens.stream()
                    .filter(i -> i.codigo() != null && i.descricao() != null)
                    .map(i -> new Cnae(i.codigo(), i.descricao()))
                    .toList();
            log.infof("Snapshot local carregado com %d CNAEs", cnaes.size());
            return cnaes;
        } catch (IOException e) {
            throw new ConsultaExternaException("Falha ao ler o snapshot de CNAEs: " + e.getMessage(), e);
        }
    }

    /** Formato: [{"codigo":"0111301","descricao":"Cultivo de arroz"}, ...] */
    public record ItemSnapshot(String codigo, String descricao) {
    }
}
