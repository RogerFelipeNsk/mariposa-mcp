package br.com.mariposa.application.port.in;

import br.com.mariposa.domain.model.empresa.Empresa;
import java.util.Optional;

/** Porta de entrada: leitura pontual de uma empresa. */
public interface BuscarEmpresaUseCase {

    /** @throws br.com.mariposa.domain.exception.EmpresaNaoEncontradaException quando nao existir */
    Empresa porId(String empresaId);

    /** @throws br.com.mariposa.domain.exception.EmpresaNaoEncontradaException quando nao existir */
    Empresa porCnpj(String cnpj);

    /** Variante silenciosa, usada para checar duplicidade antes de cadastrar. */
    Optional<Empresa> buscarPorCnpj(String cnpj);
}
