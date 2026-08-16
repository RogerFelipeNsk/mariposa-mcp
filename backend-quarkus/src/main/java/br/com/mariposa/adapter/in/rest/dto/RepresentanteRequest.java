package br.com.mariposa.adapter.in.rest.dto;

import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Representante legal enviado pelo frontend. */
public record RepresentanteRequest(
        @NotBlank(message = "Nome completo do representante e obrigatorio")
        @Size(min = 5, message = "Informe o nome completo")
        @Schema(example = "Roger Felipe Pereira") String nomeCompleto,

        @NotBlank(message = "CPF do representante e obrigatorio")
        @Schema(example = "123.456.789-09") String cpf,

        @NotBlank(message = "Telefone do representante e obrigatorio")
        @Schema(example = "(47) 99999-8888") String telefone,

        @Email(message = "E-mail do representante e invalido")
        @Schema(example = "roger@empresa.com.br") String email,

        @Schema(example = "Socio-Administrador") String cargo,

        @Schema(description = "Marca o contato preferencial da empresa") boolean principal) {

    public RepresentanteCommand paraCommand() {
        return new RepresentanteCommand(nomeCompleto, cpf, telefone, email, cargo, principal);
    }
}
