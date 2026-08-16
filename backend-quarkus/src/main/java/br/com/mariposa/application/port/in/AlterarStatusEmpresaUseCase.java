package br.com.mariposa.application.port.in;

import br.com.mariposa.domain.model.empresa.Empresa;

/** Porta de entrada: ativar / desativar (desativacao logica, o registro permanece). */
public interface AlterarStatusEmpresaUseCase {

    Empresa ativar(String empresaId);

    Empresa desativar(String empresaId);
}
