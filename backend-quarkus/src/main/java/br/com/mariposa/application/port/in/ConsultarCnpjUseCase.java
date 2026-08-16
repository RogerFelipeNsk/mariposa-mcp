package br.com.mariposa.application.port.in;

import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.out.DadosEmpresaReceita;

/**
 * Porta de entrada: consulta o CNPJ na Receita e devolve um rascunho pronto para
 * preencher o formulario do frontend (ou para a IA completar via MCP).
 */
public interface ConsultarCnpjUseCase {

    /** Dados crus da Receita, ja no vocabulario do dominio. */
    DadosEmpresaReceita consultar(String cnpj);

    /**
     * Consulta e devolve um rascunho de cadastro. Os campos que a Receita nao
     * fornece -- CPF e telefone do representante -- ficam vazios para o usuario
     * completar.
     */
    RascunhoCadastro rascunhar(String cnpj);

    /**
     * @param dados       retrato bruto da Receita, util para exibir QSA e telefones
     * @param comando     comando de cadastro pre-preenchido
     * @param jaCadastrada indica que este CNPJ ja existe na plataforma
     * @param pendencias  lista legivel do que o usuario ainda precisa informar
     */
    record RascunhoCadastro(
            DadosEmpresaReceita dados,
            CadastrarEmpresaCommand comando,
            boolean jaCadastrada,
            java.util.List<String> pendencias) {
    }
}
