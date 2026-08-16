package br.com.mariposa.application.port.out;

import br.com.mariposa.domain.model.cnae.Cnae;
import java.util.List;

/**
 * Porta de saida para a fonte oficial de CNAEs (hoje a API Lista CNAE).
 * Usada apenas na sincronizacao -- o fluxo de cadastro sempre le do catalogo local.
 */
public interface CatalogoCnaeExternoPort {

    List<Cnae> buscarTodos();
}
