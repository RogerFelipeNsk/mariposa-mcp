package br.com.mariposa.application.query;

import br.com.mariposa.domain.model.empresa.Empresa;
import java.util.List;

/** Resultado paginado de uma listagem de empresas. */
public record PaginaEmpresas(
        List<Empresa> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {

    public PaginaEmpresas {
        conteudo = conteudo == null ? List.of() : List.copyOf(conteudo);
    }

    public static PaginaEmpresas de(List<Empresa> conteudo, int pagina, int tamanho, long total) {
        int totalPaginas = tamanho <= 0 ? 0 : (int) Math.ceil((double) total / tamanho);
        return new PaginaEmpresas(conteudo, pagina, tamanho, total, totalPaginas);
    }

    public static PaginaEmpresas vazia(int pagina, int tamanho) {
        return new PaginaEmpresas(List.of(), pagina, tamanho, 0, 0);
    }

    public boolean temProximaPagina() {
        return pagina + 1 < totalPaginas;
    }
}
