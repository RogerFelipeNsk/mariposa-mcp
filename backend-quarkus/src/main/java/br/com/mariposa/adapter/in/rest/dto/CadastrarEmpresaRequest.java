package br.com.mariposa.adapter.in.rest.dto;

import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Corpo de {@code POST /api/v1/empresas}. */
@Schema(description = "Dados para cadastrar uma empresa")
public record CadastrarEmpresaRequest(

        @NotBlank(message = "CNPJ e obrigatorio")
        @Schema(example = "53.291.228/0001-44") String cnpj,

        @NotBlank(message = "Razao social e obrigatoria")
        @Schema(example = "SOLICITI - SOLUCOES INTELIGENTE EM LICITACOES LTDA") String razaoSocial,

        @Schema(example = "SOLICITI") String nomeFantasia,

        @Schema(example = "ATIVA", enumeration = {"ATIVA", "BAIXADA", "SUSPENSA", "INAPTA", "NULA", "NAO_INFORMADA"})
        String situacaoCadastral,

        LocalDate dataSituacaoCadastral,

        @Schema(example = "Sociedade Empresaria Limitada") String naturezaJuridica,

        @Schema(example = "ME", enumeration = {"MEI", "ME", "EPP", "DEMAIS", "NAO_INFORMADO"})
        String porte,

        @PositiveOrZero(message = "Capital social nao pode ser negativo")
        @Schema(example = "20000.00") BigDecimal capitalSocial,

        LocalDate dataInicioAtividade,

        @jakarta.validation.constraints.Email(message = "E-mail da empresa e invalido")
        String email,

        @NotNull(message = "Endereco e obrigatorio")
        @Valid EnderecoRequest endereco,

        @NotBlank(message = "CNAE principal e obrigatorio")
        @Schema(example = "6202300", description = "Codigo do CNAE principal; deve existir no catalogo local")
        String cnaePrincipal,

        @Schema(example = "[\"6203100\",\"6204000\"]") List<String> cnaesSecundarios,

        @NotEmpty(message = "Informe pelo menos um representante legal")
        @Valid List<RepresentanteRequest> representantes,

        String observacoes) {

    public CadastrarEmpresaCommand paraCommand() {
        return new CadastrarEmpresaCommand(
                cnpj, razaoSocial, nomeFantasia, situacaoCadastral, dataSituacaoCadastral,
                naturezaJuridica, porte, capitalSocial, dataInicioAtividade, email,
                endereco == null ? null : endereco.paraCommand(),
                cnaePrincipal,
                cnaesSecundarios == null ? List.of() : cnaesSecundarios,
                representantes == null ? List.of()
                        : representantes.stream().map(RepresentanteRequest::paraCommand).toList(),
                observacoes);
    }
}
