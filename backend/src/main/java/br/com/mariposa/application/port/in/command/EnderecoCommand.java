package br.com.mariposa.application.port.in.command;

import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.vo.Cep;

/** Dados de endereco vindos de qualquer adapter de entrada (REST ou MCP). */
public record EnderecoCommand(
        String tipoLogradouro,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String cep,
        String municipio,
        String uf,
        String codigoMunicipio) {

    /** Converte para o Value Object do dominio -- e aqui que as validacoes disparam. */
    public Endereco paraDominio() {
        return new Endereco(
                tipoLogradouro,
                logradouro,
                numero,
                complemento,
                bairro,
                Cep.de(cep),
                municipio,
                uf,
                codigoMunicipio);
    }
}
