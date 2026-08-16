package br.com.mariposa.application.port.out;

import br.com.mariposa.domain.model.cnae.Cnae;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Porta de saida do catalogo local de CNAEs (a copia que vive no nosso MongoDB). */
public interface CnaeRepositoryPort {

    /** Substitui/atualiza o catalogo em lote; devolve quantos registros foram gravados. */
    long salvarTodos(Collection<Cnae> cnaes);

    Optional<Cnae> porCodigo(String codigo);

    /** Busca em lote preservando a ordem pedida; codigos inexistentes sao omitidos. */
    List<Cnae> porCodigos(Collection<String> codigos);

    /** Busca por codigo ou por trecho da descricao (case-insensitive). */
    List<Cnae> buscar(String termo, int limite);

    long contar();
}
