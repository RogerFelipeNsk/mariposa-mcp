package br.com.mariposa.application.port.in;

import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.domain.model.empresa.Empresa;

/** Porta de entrada (driving port): cadastrar uma nova empresa. */
@FunctionalInterface
public interface CadastrarEmpresaUseCase {

    /**
     * @throws br.com.mariposa.domain.exception.EmpresaJaCadastradaException se o CNPJ ja existir
     * @throws br.com.mariposa.domain.exception.CnaeNaoEncontradoException  se algum CNAE nao estiver no catalogo
     * @throws br.com.mariposa.domain.exception.ValidacaoException          se alguma regra do dominio for violada
     */
    Empresa executar(CadastrarEmpresaCommand comando);
}
