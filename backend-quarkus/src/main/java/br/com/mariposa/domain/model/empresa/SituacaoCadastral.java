package br.com.mariposa.domain.model.empresa;

import java.util.Arrays;
import java.util.Locale;

/** Situacao cadastral do CNPJ na Receita Federal. */
public enum SituacaoCadastral {
    ATIVA,
    BAIXADA,
    SUSPENSA,
    INAPTA,
    NULA,
    NAO_INFORMADA;

    /** Traducao tolerante do texto devolvido pela Open CNPJ ("Ativa", "Baixada", ...). */
    public static SituacaoCadastral de(String valor) {
        if (valor == null || valor.isBlank()) {
            return NAO_INFORMADA;
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(s -> s.name().equals(normalizado))
                .findFirst()
                .orElse(NAO_INFORMADA);
    }

    public boolean permiteOperacao() {
        return this == ATIVA;
    }
}
