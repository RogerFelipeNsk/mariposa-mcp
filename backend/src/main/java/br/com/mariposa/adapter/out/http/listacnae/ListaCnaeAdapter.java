package br.com.mariposa.adapter.out.http.listacnae;

import br.com.mariposa.adapter.out.http.listacnae.dto.ListaCnaeResponse;
import br.com.mariposa.application.port.out.CatalogoCnaeExternoPort;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.model.cnae.Cnae;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Adapter de saida para a API Lista CNAE.
 *
 * <p>Usado apenas na sincronizacao do catalogo -- e uma API com creditos, entao o
 * fluxo normal de cadastro le sempre do MongoDB local.
 */
@Component
public class ListaCnaeAdapter implements CatalogoCnaeExternoPort {

    private static final Logger log = LoggerFactory.getLogger(ListaCnaeAdapter.class);

    private final RestClient restClient;

    public ListaCnaeAdapter(RestClient listaCnaeRestClient) {
        this.restClient = listaCnaeRestClient;
    }

    @Override
    public List<Cnae> buscarTodos() {
        try {
            ListaCnaeResponse resposta = restClient.get()
                    .uri("/v1/todosCnaes")
                    .retrieve()
                    .body(ListaCnaeResponse.class);

            if (resposta == null || resposta.cnaes() == null) {
                throw new ConsultaExternaException("A Lista CNAE devolveu uma resposta vazia");
            }

            List<Cnae> cnaes = resposta.cnaes().stream()
                    .filter(item -> item.codigo() != null && item.descricao() != null)
                    .map(item -> new Cnae(String.valueOf(item.codigo()), item.descricao()))
                    .toList();

            log.info("Lista CNAE devolveu {} atividades economicas", cnaes.size());
            return cnaes;

        } catch (ConsultaExternaException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ConsultaExternaException("Falha ao sincronizar CNAEs: " + e.getMessage(), e);
        }
    }
}
