package br.com.mariposa.application.port.in.command;

import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.vo.Cpf;
import br.com.mariposa.domain.model.vo.Email;
import br.com.mariposa.domain.model.vo.Telefone;

/**
 * Dados de um representante legal.
 *
 * @param telefone aceita formatos com ou sem mascara: "(47) 99999-8888" ou "47999998888"
 */
public record RepresentanteCommand(
        String nomeCompleto,
        String cpf,
        String telefone,
        String email,
        String cargo,
        boolean principal) {

    public Representante paraDominio() {
        return new Representante(
                nomeCompleto,
                Cpf.de(cpf),
                Telefone.de(telefone),
                Email.opcional(email).orElse(null),
                cargo,
                principal);
    }
}
