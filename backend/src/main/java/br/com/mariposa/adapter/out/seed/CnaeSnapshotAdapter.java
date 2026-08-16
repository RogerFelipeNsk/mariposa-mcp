package br.com.mariposa.adapter.out.seed;

import br.com.mariposa.application.port.out.SnapshotCnaePort;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.model.cnae.Cnae;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Adapter de saida que le o snapshot versionado do catalogo de CNAEs
 * ({@code src/main/resources/data/cnaes.json}).
 *
 * <p>Esse arquivo e a nossa fonte offline: a API Lista CNAE foi chamada uma vez,
 * o resultado foi salvo no repositorio e o boot da aplicacao replica dai para o
 * MongoDB. Nenhum ambiente novo precisa de token para funcionar.
 */
@Component
public class CnaeSnapshotAdapter implements SnapshotCnaePort {

    private static final Logger log = LoggerFactory.getLogger(CnaeSnapshotAdapter.class);

    private final Resource arquivo;
    private final ObjectMapper objectMapper;

    public CnaeSnapshotAdapter(
            @Value("${mariposa.cnae.snapshot:classpath:data/cnaes.json}") Resource arquivo,
            ObjectMapper objectMapper) {
        this.arquivo = arquivo;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Cnae> carregar() {
        if (!arquivo.exists()) {
            throw new ConsultaExternaException(
                    "Snapshot de CNAEs nao encontrado: " + arquivo.getDescription());
        }
        try (InputStream in = arquivo.getInputStream()) {
            List<ItemSnapshot> itens = objectMapper.readValue(in, new TypeReference<>() {
            });
            List<Cnae> cnaes = itens.stream()
                    .filter(i -> i.codigo() != null && i.descricao() != null)
                    .map(i -> new Cnae(i.codigo(), i.descricao()))
                    .toList();
            log.info("Snapshot local carregado com {} CNAEs", cnaes.size());
            return cnaes;
        } catch (IOException e) {
            throw new ConsultaExternaException("Falha ao ler o snapshot de CNAEs: " + e.getMessage(), e);
        }
    }

    /** Formato do arquivo: [{"codigo":"0111301","descricao":"Cultivo de arroz"}, ...]. */
    private record ItemSnapshot(String codigo, String descricao) {
    }
}
