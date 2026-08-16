package br.com.mariposa.application.port.in;

import br.com.mariposa.domain.model.cnae.Cnae;
import java.util.List;

/** Porta de entrada: consulta ao catalogo local de CNAEs. */
public interface ConsultarCnaeUseCase {

    /** Busca por codigo ou por trecho da descricao. */
    List<Cnae> buscar(String termo, int limite);

    /** @throws br.com.mariposa.domain.exception.CnaeNaoEncontradoException quando nao existir */
    Cnae porCodigo(String codigo);

    long total();
}
