package br.com.mariposa.adapter.out.http.listacnae;

import br.com.mariposa.application.port.out.CatalogoCnaeExternoPort;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.model.cnae.Cnae;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

/** Sincronizacao do catalogo oficial de CNAEs. */
@ApplicationScoped
public class ListaCnaeAdapter implements CatalogoCnaeExternoPort {

    private static final Logger log = Logger.getLogger(ListaCnaeAdapter.class);

    private final ListaCnaeClient cliente;
    private final String token;

    public ListaCnaeAdapter(
            @RestClient ListaCnaeClient cliente,
            @ConfigProperty(name = "mariposa.lista-cnae.token") Optional<String> token) {
        this.cliente = cliente;
        this.token = token.orElse("");
    }

    @Override
    public List<Cnae> buscarTodos() {
        try {
            ListaCnaeResponse resposta = cliente.todosCnaes("Bearer " + token);
            if (resposta == null || resposta.cnaes() == null) {
                throw new ConsultaExternaException("A Lista CNAE devolveu uma resposta vazia");
            }
            List<Cnae> cnaes = resposta.cnaes().stream()
                    .filter(item -> item.codigo() != null && item.descricao() != null)
                    .map(item -> new Cnae(String.valueOf(item.codigo()), item.descricao()))
                    .toList();
            log.infof("Lista CNAE devolveu %d atividades economicas", cnaes.size());
            return cnaes;
        } catch (ConsultaExternaException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ConsultaExternaException("Falha ao sincronizar CNAEs: " + e.getMessage(), e);
        }
    }
}
