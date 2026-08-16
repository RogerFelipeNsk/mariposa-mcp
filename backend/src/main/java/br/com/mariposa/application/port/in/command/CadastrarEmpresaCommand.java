package br.com.mariposa.application.port.in.command;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Intencao de cadastrar uma empresa.
 *
 * <p>Os CNAEs chegam apenas como <b>codigos</b>: a descricao e resolvida pelo
 * servico consultando o catalogo local no MongoDB, nunca a API externa. Assim o
 * cadastro nao depende de rede nem gasta creditos da Lista CNAE.
 */
public record CadastrarEmpresaCommand(
        String cnpj,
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

    public CadastrarEmpresaCommand {
        cnaesSecundarios = cnaesSecundarios == null ? List.of() : List.copyOf(cnaesSecundarios);
        representantes = representantes == null ? List.of() : List.copyOf(representantes);
    }
}
