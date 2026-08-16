package br.com.mariposa.application.port.in;

import br.com.mariposa.application.query.ResumoEmpresas;

/** Porta de entrada: metricas do cabecalho da tela de empresas. */
@FunctionalInterface
public interface ObterResumoEmpresasUseCase {

    ResumoEmpresas executar();
}
