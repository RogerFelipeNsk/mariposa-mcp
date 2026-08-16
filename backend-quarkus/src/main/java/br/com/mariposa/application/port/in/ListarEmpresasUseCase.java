package br.com.mariposa.application.port.in;

import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.PaginaEmpresas;

/** Porta de entrada: listagem paginada e filtrada. */
@FunctionalInterface
public interface ListarEmpresasUseCase {

    PaginaEmpresas executar(FiltroEmpresas filtro);
}
