package br.com.mariposa.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Formato unico de erro da API. Ter um so envelope simplifica o tratamento no
 * frontend e nas ferramentas MCP.
 *
 * @param codigo   codigo estavel, ex.: EMPRESA_JA_CADASTRADA
 * @param mensagem texto legivel para o usuario
 * @param campos   erros por campo, quando a falha veio da validacao do payload
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(
        String codigo,
        String mensagem,
        int status,
        String caminho,
        Instant momento,
        List<ErroDeCampo> campos) {

    public static ErroResponse de(String codigo, String mensagem, int status, String caminho) {
        return new ErroResponse(codigo, mensagem, status, caminho, Instant.now(), null);
    }

    public static ErroResponse comCampos(
            String codigo, String mensagem, int status, String caminho, List<ErroDeCampo> campos) {
        return new ErroResponse(codigo, mensagem, status, caminho, Instant.now(), campos);
    }

    public record ErroDeCampo(String campo, String mensagem) {
    }
}
