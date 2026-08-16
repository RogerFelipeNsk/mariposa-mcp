package br.com.mariposa.adapter.in.rest.dto;

import br.com.mariposa.application.port.in.command.EnderecoCommand;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Endereco enviado pelo frontend. As validacoes aqui sao a primeira barreira; o dominio revalida. */
public record EnderecoRequest(
        @Schema(example = "AVENIDA") String tipoLogradouro,
        @NotBlank(message = "Logradouro e obrigatorio")
        @Schema(example = "Minas Gerais") String logradouro,
        @Schema(example = "649") String numero,
        @Schema(example = "Sala 2") String complemento,
        @NotBlank(message = "Bairro e obrigatorio")
        @Schema(example = "Estados") String bairro,
        @NotBlank(message = "CEP e obrigatorio")
        @Pattern(regexp = "\\d{5}-?\\d{3}", message = "CEP deve ter 8 digitos")
        @Schema(example = "89086-823") String cep,
        @NotBlank(message = "Municipio e obrigatorio")
        @Schema(example = "Indaial") String municipio,
        @NotBlank(message = "UF e obrigatoria")
        @Size(min = 2, max = 2, message = "UF deve ter 2 letras")
        @Schema(example = "SC") String uf,
        @Schema(example = "8147") String codigoMunicipio) {

    public EnderecoCommand paraCommand() {
        return new EnderecoCommand(
                tipoLogradouro, logradouro, numero, complemento,
                bairro, cep, municipio, uf, codigoMunicipio);
    }
}
