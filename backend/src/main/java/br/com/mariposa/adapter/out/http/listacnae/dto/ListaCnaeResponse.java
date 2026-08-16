package br.com.mariposa.adapter.out.http.listacnae.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Resposta de {@code GET /v1/todosCnaes}.
 *
 * <p>Atencao ao {@code codigo}: a API devolve <b>numero inteiro</b>, entao
 * "0111301" chega como 111301. A normalizacao para 7 digitos acontece na
 * conversao para o dominio.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ListaCnaeResponse(String mensagem, List<CnaeItem> cnaes) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CnaeItem(Integer codigo, String descricao) {
    }
}
