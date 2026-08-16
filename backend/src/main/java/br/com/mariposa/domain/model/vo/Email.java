package br.com.mariposa.domain.model.vo;

import br.com.mariposa.domain.exception.ValidacaoException;
import java.util.Optional;
import java.util.regex.Pattern;

/** Value Object de e-mail. Use {@link #opcional(String)} quando o campo puder vir vazio. */
public record Email(String valor) {

    private static final Pattern FORMATO =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public Email {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("E-mail e obrigatorio");
        }
        valor = valor.trim().toLowerCase();
        if (!FORMATO.matcher(valor).matches()) {
            throw new ValidacaoException("E-mail invalido: " + valor);
        }
    }

    public static Email de(String valor) {
        return new Email(valor);
    }

    /** Devolve vazio quando a entrada e nula/em branco, em vez de estourar. */
    public static Optional<Email> opcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new Email(valor));
    }

    public String dominio() {
        return valor.substring(valor.indexOf('@') + 1);
    }

    @Override
    public String toString() {
        return valor;
    }
}
