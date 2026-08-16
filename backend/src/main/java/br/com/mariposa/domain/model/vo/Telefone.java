package br.com.mariposa.domain.model.vo;

import br.com.mariposa.domain.exception.ValidacaoException;

/**
 * Value Object de telefone brasileiro: DDD (2 digitos) + numero (8 ou 9 digitos).
 * Aceita entrada com mascara e normaliza.
 */
public record Telefone(String ddd, String numero) {

    public Telefone {
        if (ddd == null || numero == null) {
            throw new ValidacaoException("Telefone e obrigatorio (DDD e numero)");
        }
        ddd = ddd.replaceAll("\\D", "");
        numero = numero.replaceAll("\\D", "");
        if (ddd.length() != 2) {
            throw new ValidacaoException("DDD deve conter 2 digitos");
        }
        if (numero.length() < 8 || numero.length() > 9) {
            throw new ValidacaoException("Numero de telefone deve conter 8 ou 9 digitos");
        }
    }

    /** Constroi a partir de um telefone completo, com ou sem mascara: "(47) 99999-8888". */
    public static Telefone de(String completo) {
        if (completo == null || completo.isBlank()) {
            throw new ValidacaoException("Telefone e obrigatorio");
        }
        String digitos = completo.replaceAll("\\D", "");
        if (digitos.length() == 13 && digitos.startsWith("55")) {
            digitos = digitos.substring(2); // remove codigo do pais
        }
        if (digitos.length() < 10 || digitos.length() > 11) {
            throw new ValidacaoException("Telefone deve conter DDD + 8 ou 9 digitos: " + completo);
        }
        return new Telefone(digitos.substring(0, 2), digitos.substring(2));
    }

    public static Telefone de(String ddd, String numero) {
        return new Telefone(ddd, numero);
    }

    public boolean ehCelular() {
        return numero.length() == 9;
    }

    /** Devolve no formato (00) 00000-0000. */
    public String formatado() {
        int corte = numero.length() - 4;
        return "(%s) %s-%s".formatted(ddd, numero.substring(0, corte), numero.substring(corte));
    }

    public String completo() {
        return ddd + numero;
    }

    @Override
    public String toString() {
        return completo();
    }
}
