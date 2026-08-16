package br.com.mariposa.application.port.out;

import br.com.mariposa.domain.model.vo.Cnpj;
import java.util.Optional;

/**
 * Porta de saida para a consulta publica de CNPJ (hoje implementada pela Open CNPJ).
 * O dominio nao sabe que existe HTTP do outro lado.
 */
public interface ConsultaCnpjPort {

    /** {@code Optional.empty()} quando o CNPJ nao existe na base da Receita. */
    Optional<DadosEmpresaReceita> consultar(Cnpj cnpj);
}
