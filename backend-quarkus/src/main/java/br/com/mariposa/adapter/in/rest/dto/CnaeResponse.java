package br.com.mariposa.adapter.in.rest.dto;

/** CNAE do catalogo local. {@code rotulo} ja vem pronto para o autocomplete do frontend. */
public record CnaeResponse(String codigo, String codigoFormatado, String descricao, String rotulo) {
}
