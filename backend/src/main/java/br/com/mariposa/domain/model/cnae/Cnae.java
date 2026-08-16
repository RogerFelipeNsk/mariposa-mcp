package br.com.mariposa.domain.model.cnae;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;

/**
 * Entrada do catalogo nacional de CNAEs, replicado no nosso MongoDB.
 *
 * <p>A API Lista CNAE devolve o codigo como numero inteiro, o que come o zero a
 * esquerda ("Cultivo de arroz" chega como 111301 em vez de 0111301). Por isso o
 * codigo e sempre normalizado para 7 digitos aqui na fronteira do dominio.
 *
 * @param codigo    7 digitos, ex.: "6202300"
 * @param descricao ex.: "Desenvolvimento e licenciamento de programas de computador customizaveis"
 */
public record Cnae(String codigo, String descricao) {

    public Cnae {
        codigo = AtividadeEconomica.normalizarCodigo(codigo);
        if (descricao == null || descricao.isBlank()) {
            throw new ValidacaoException("Descricao do CNAE e obrigatoria");
        }
        descricao = descricao.trim();
    }

    public static Cnae de(String codigo, String descricao) {
        return new Cnae(codigo, descricao);
    }

    /** Formato oficial: 6202-3/00. */
    public String codigoFormatado() {
        return "%s-%s/%s".formatted(codigo.substring(0, 4), codigo.substring(4, 5), codigo.substring(5, 7));
    }

    /** Secao/divisao do CNAE (2 primeiros digitos), util para agrupamentos. */
    public String divisao() {
        return codigo.substring(0, 2);
    }

    public AtividadeEconomica comoPrincipal() {
        return AtividadeEconomica.principal(codigo, descricao);
    }

    public AtividadeEconomica comoSecundaria() {
        return AtividadeEconomica.secundaria(codigo, descricao);
    }

    /** Rotulo pronto para exibicao e para os prompts do MCP. */
    public String rotulo() {
        return codigoFormatado() + " - " + descricao;
    }
}
