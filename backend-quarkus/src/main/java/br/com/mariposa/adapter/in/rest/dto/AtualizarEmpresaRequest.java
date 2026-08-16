package br.com.mariposa.adapter.in.rest.dto;

import br.com.mariposa.application.port.in.command.AtualizarEmpresaCommand;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Corpo de {@code PUT /api/v1/empresas/{id}}.
 * O CNPJ nao aparece: ele identifica a empresa e nao pode ser alterado.
 */
@Schema(description = "Dados para atualizar uma empresa")
public record AtualizarEmpresaRequest(

        @NotBlank(message = "Razao social e obrigatoria") String razaoSocial,
        String nomeFantasia,
        String situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        String naturezaJuridica,
        String porte,

        @PositiveOrZero(message = "Capital social nao pode ser negativo")
        BigDecimal capitalSocial,

        LocalDate dataInicioAtividade,

        @jakarta.validation.constraints.Email(message = "E-mail da empresa e invalido")
        String email,

        @Valid EnderecoRequest endereco,
        String cnaePrincipal,
        List<String> cnaesSecundarios,
        @Valid List<RepresentanteRequest> representantes,
        String observacoes) {

    public AtualizarEmpresaCommand paraCommand() {
        return new AtualizarEmpresaCommand(
                razaoSocial, nomeFantasia, situacaoCadastral, dataSituacaoCadastral,
                naturezaJuridica, porte, capitalSocial, dataInicioAtividade, email,
                endereco == null ? null : endereco.paraCommand(),
                cnaePrincipal,
                cnaesSecundarios == null ? List.of() : cnaesSecundarios,
                representantes == null ? List.of()
                        : representantes.stream().map(RepresentanteRequest::paraCommand).toList(),
                observacoes);
    }
}
