package br.com.mariposa.domain.model.vo;

import br.com.mariposa.domain.exception.ValidacaoException;

/** Value Object de CEP: 8 digitos, sem mascara. */
public record Cep(String valor) {

    public Cep {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("CEP e obrigatorio");
        }
        valor = valor.replaceAll("\\D", "");
        if (valor.length() != 8) {
            throw new ValidacaoException("CEP deve conter 8 digitos");
        }
    }

    public static Cep de(String valor) {
        return new Cep(valor);
    }

    /** Devolve o CEP no formato 00000-000. */
    public String formatado() {
        return valor.substring(0, 5) + "-" + valor.substring(5);
    }

    @Override
    public String toString() {
        return valor;
    }
}
