package br.com.mariposa.domain.model.vo;

import br.com.mariposa.domain.exception.ValidacaoException;

/** Value Object de CPF, com validacao dos dois digitos verificadores. */
public record Cpf(String valor) {

    private static final int TAMANHO = 11;

    public Cpf {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("CPF e obrigatorio");
        }
        valor = valor.replaceAll("\\D", "");
        if (valor.length() != TAMANHO) {
            throw new ValidacaoException("CPF deve conter 11 digitos");
        }
        if (valor.chars().distinct().count() == 1) {
            throw new ValidacaoException("CPF invalido: " + valor);
        }
        if (!digitosVerificadoresConferem(valor)) {
            throw new ValidacaoException("CPF invalido: digito verificador nao confere");
        }
    }

    public static Cpf de(String valor) {
        return new Cpf(valor);
    }

    public static boolean ehValido(String valor) {
        try {
            new Cpf(valor);
            return true;
        } catch (ValidacaoException e) {
            return false;
        }
    }

    /** Devolve o CPF no formato 000.000.000-00. */
    public String formatado() {
        return "%s.%s.%s-%s".formatted(
                valor.substring(0, 3),
                valor.substring(3, 6),
                valor.substring(6, 9),
                valor.substring(9, 11));
    }

    /** Mascara para exibicao publica: ***.000.000-**. */
    public String mascarado() {
        return "***.%s.%s-**".formatted(valor.substring(3, 6), valor.substring(6, 9));
    }

    @Override
    public String toString() {
        return valor;
    }

    private static boolean digitosVerificadoresConferem(String digitos) {
        return calculaDigito(digitos, 9, 10) == Character.getNumericValue(digitos.charAt(9))
                && calculaDigito(digitos, 10, 11) == Character.getNumericValue(digitos.charAt(10));
    }

    private static int calculaDigito(String digitos, int quantidade, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += Character.getNumericValue(digitos.charAt(i)) * (pesoInicial - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
