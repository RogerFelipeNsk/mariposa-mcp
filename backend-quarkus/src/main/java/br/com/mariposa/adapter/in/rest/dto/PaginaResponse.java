package br.com.mariposa.adapter.in.rest.dto;

import java.util.List;

/** Envelope de paginacao usado por todas as listagens da API. */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas,
        boolean primeira,
        boolean ultima) {

    public static <T> PaginaResponse<T> de(List<T> conteudo, int pagina, int tamanho, long total, int totalPaginas) {
        return new PaginaResponse<>(
                conteudo, pagina, tamanho, total, totalPaginas,
                pagina == 0,
                totalPaginas == 0 || pagina >= totalPaginas - 1);
    }
}
