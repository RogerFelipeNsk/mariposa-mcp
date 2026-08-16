package br.com.mariposa.application.port.in;

import br.com.mariposa.application.port.in.command.AtualizarEmpresaCommand;
import br.com.mariposa.domain.model.empresa.Empresa;

/** Porta de entrada: atualizar os dados de uma empresa ja cadastrada. */
@FunctionalInterface
public interface AtualizarEmpresaUseCase {

    Empresa executar(String empresaId, AtualizarEmpresaCommand comando);
}
