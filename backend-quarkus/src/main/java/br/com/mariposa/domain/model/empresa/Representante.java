package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Cpf;
import br.com.mariposa.domain.model.vo.Email;
import br.com.mariposa.domain.model.vo.Telefone;
import java.util.Optional;

/**
 * Representante legal da empresa. Toda empresa precisa de pelo menos um --
 * essa regra e garantida pelo agregado {@link Empresa}.
 *
 * @param nomeCompleto nome civil completo
 * @param cpf          CPF valido
 * @param telefone     telefone de contato
 * @param email        contato opcional
 * @param cargo        ex.: "Socio-Administrador"; opcional
 * @param principal    marca o contato preferencial da empresa
 */
public record Representante(
        String nomeCompleto,
        Cpf cpf,
        Telefone telefone,
        Email email,
        String cargo,
        boolean principal) {

    public Representante {
        if (nomeCompleto == null || nomeCompleto.isBlank()) {
            throw new ValidacaoException("Nome do representante e obrigatorio");
        }
        nomeCompleto = nomeCompleto.trim().replaceAll("\\s+", " ");
        if (nomeCompleto.length() < 5 || !nomeCompleto.contains(" ")) {
            throw new ValidacaoException(
                    "Informe o nome completo do representante (nome e sobrenome): " + nomeCompleto);
        }
        if (cpf == null) {
            throw new ValidacaoException("CPF do representante e obrigatorio");
        }
        if (telefone == null) {
            throw new ValidacaoException("Telefone do representante e obrigatorio");
        }
        cargo = (cargo == null || cargo.isBlank()) ? null : cargo.trim();
    }

    public Optional<Email> emailOpcional() {
        return Optional.ofNullable(email);
    }

    public Representante comoPrincipal() {
        return new Representante(nomeCompleto, cpf, telefone, email, cargo, true);
    }

    public Representante comoSecundario() {
        return new Representante(nomeCompleto, cpf, telefone, email, cargo, false);
    }
}
