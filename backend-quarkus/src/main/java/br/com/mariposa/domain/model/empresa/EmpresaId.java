package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;
import java.util.UUID;

/** Identidade do agregado. Tipar o id evita trocar um id de empresa por um de CNAE sem querer. */
public record EmpresaId(String valor) {

    public EmpresaId {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("Id da empresa e obrigatorio");
        }
        valor = valor.trim();
    }

    public static EmpresaId novo() {
        return new EmpresaId(UUID.randomUUID().toString());
    }

    public static EmpresaId de(String valor) {
        return new EmpresaId(valor);
    }

    @Override
    public String toString() {
        return valor;
    }
}
