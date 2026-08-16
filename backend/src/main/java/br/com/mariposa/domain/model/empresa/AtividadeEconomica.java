package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;

/**
 * CNAE vinculado a uma empresa. O codigo e sempre normalizado para 7 digitos
 * (a Lista CNAE devolve numeros, entao "111301" vira "0111301").
 */
public record AtividadeEconomica(String codigo, String descricao, boolean principal) {

    public AtividadeEconomica {
        codigo = normalizarCodigo(codigo);
        if (descricao == null || descricao.isBlank()) {
            throw new ValidacaoException("Descricao do CNAE e obrigatoria (codigo " + codigo + ")");
        }
        descricao = descricao.trim();
    }

    public static AtividadeEconomica principal(String codigo, String descricao) {
        return new AtividadeEconomica(codigo, descricao, true);
    }

    public static AtividadeEconomica secundaria(String codigo, String descricao) {
        return new AtividadeEconomica(codigo, descricao, false);
    }

    /** Formato oficial: 0111-3/01. */
    public String codigoFormatado() {
        return "%s-%s/%s".formatted(codigo.substring(0, 4), codigo.substring(4, 5), codigo.substring(5, 7));
    }

    /** Normaliza "6202-3/00", "6202300" ou 6202300 para "6202300". */
    public static String normalizarCodigo(String bruto) {
        if (bruto == null || bruto.isBlank()) {
            throw new ValidacaoException("Codigo CNAE e obrigatorio");
        }
        String digitos = bruto.replaceAll("\\D", "");
        if (digitos.isEmpty() || digitos.length() > 7) {
            throw new ValidacaoException("Codigo CNAE invalido: " + bruto);
        }
        return "0".repeat(7 - digitos.length()) + digitos;
    }
}
