package br.com.mariposa.domain.model.vo;

import br.com.mariposa.domain.exception.ValidacaoException;

/**
 * Value Object: um CNPJ so existe se for valido. Nao ha como construir um
 * {@code Cnpj} invalido, entao o resto do sistema nunca precisa checar de novo.
 *
 * <p>Guarda sempre 14 digitos sem mascara -- a formatacao e responsabilidade
 * da camada de apresentacao.
 */
public record Cnpj(String valor) implements Comparable<Cnpj> {

    private static final int TAMANHO = 14;
    private static final int[] PESOS_PRIMEIRO = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    public Cnpj {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("CNPJ e obrigatorio");
        }
        valor = somenteDigitos(valor);
        if (valor.length() != TAMANHO) {
            throw new ValidacaoException("CNPJ deve conter 14 digitos");
        }
        if (todosDigitosIguais(valor)) {
            throw new ValidacaoException("CNPJ invalido: " + valor);
        }
        if (!digitosVerificadoresConferem(valor)) {
            throw new ValidacaoException("CNPJ invalido: digito verificador nao confere (" + valor + ")");
        }
    }

    public static Cnpj de(String valor) {
        return new Cnpj(valor);
    }

    /** Verificacao sem lancar excecao -- util para filtros e buscas opcionais. */
    public static boolean ehValido(String valor) {
        try {
            new Cnpj(valor);
            return true;
        } catch (ValidacaoException e) {
            return false;
        }
    }

    /** Devolve o CNPJ no formato 00.000.000/0000-00. */
    public String formatado() {
        return "%s.%s.%s/%s-%s".formatted(
                valor.substring(0, 2),
                valor.substring(2, 5),
                valor.substring(5, 8),
                valor.substring(8, 12),
                valor.substring(12, 14));
    }

    /** {@code true} quando o CNPJ pertence a matriz (ordem 0001). */
    public boolean ehMatriz() {
        return "0001".equals(valor.substring(8, 12));
    }

    public String raiz() {
        return valor.substring(0, 8);
    }

    @Override
    public int compareTo(Cnpj outro) {
        return valor.compareTo(outro.valor);
    }

    @Override
    public String toString() {
        return valor;
    }

    private static String somenteDigitos(String bruto) {
        return bruto.replaceAll("\\D", "");
    }

    private static boolean todosDigitosIguais(String digitos) {
        return digitos.chars().distinct().count() == 1;
    }

    private static boolean digitosVerificadoresConferem(String digitos) {
        int primeiro = calculaDigito(digitos, PESOS_PRIMEIRO);
        int segundo = calculaDigito(digitos, PESOS_SEGUNDO);
        return primeiro == Character.getNumericValue(digitos.charAt(12))
                && segundo == Character.getNumericValue(digitos.charAt(13));
    }

    private static int calculaDigito(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += Character.getNumericValue(digitos.charAt(i)) * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
