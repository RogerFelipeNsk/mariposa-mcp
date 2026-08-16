package br.com.mariposa.application.port.in.command;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Intencao de atualizar uma empresa existente. O CNPJ nao esta aqui de proposito:
 * ele e a identidade natural do agregado e nao pode ser trocado.
 */
public record AtualizarEmpresaCommand(
        String razaoSocial,
        String nomeFantasia,
        String situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        String naturezaJuridica,
        String porte,
        BigDecimal capitalSocial,
        LocalDate dataInicioAtividade,
        String email,
        EnderecoCommand endereco,
        String cnaePrincipal,
        List<String> cnaesSecundarios,
        List<RepresentanteCommand> representantes,
        String observacoes) {

    public AtualizarEmpresaCommand {
        cnaesSecundarios = cnaesSecundarios == null ? List.of() : List.copyOf(cnaesSecundarios);
        representantes = representantes == null ? List.of() : List.copyOf(representantes);
    }
}
