package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;
import java.util.Arrays;

/**
 * Status do cadastro <b>na nossa plataforma</b> -- nao confundir com a
 * {@link SituacaoCadastral}, que vem da Receita Federal.
 */
public enum StatusEmpresa {
    ATIVA,
    INATIVA;

    public boolean estaAtiva() {
        return this == ATIVA;
    }

    public static StatusEmpresa de(String valor) {
        if (valor == null || valor.isBlank()) {
            return ATIVA;
        }
        return Arrays.stream(values())
                .filter(s -> s.name().equalsIgnoreCase(valor.trim()))
                .findFirst()
                .orElseThrow(() -> new ValidacaoException(
                        "Status invalido: " + valor + ". Valores aceitos: ATIVA, INATIVA"));
    }
}
