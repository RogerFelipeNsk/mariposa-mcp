package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.adapter.in.mcp.dto.McpDtos;
import br.com.mariposa.application.port.in.AlterarStatusEmpresaUseCase;
import br.com.mariposa.application.port.in.AtualizarEmpresaUseCase;
import br.com.mariposa.application.port.in.BuscarEmpresaUseCase;
import br.com.mariposa.application.port.in.CadastrarEmpresaUseCase;
import br.com.mariposa.application.port.in.ListarEmpresasUseCase;
import br.com.mariposa.application.port.in.ObterResumoEmpresasUseCase;
import br.com.mariposa.application.port.in.RemoverEmpresaUseCase;
import br.com.mariposa.application.port.in.command.AtualizarEmpresaCommand;
import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.in.command.EnderecoCommand;
import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import br.com.mariposa.domain.model.vo.Cnpj;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import br.com.mariposa.domain.exception.DomainException;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.WrapBusinessError;
import io.quarkiverse.mcp.server.ToolArg;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Adapter de entrada MCP do agregado Empresa.
 *
 * <p>E o irmao gemeo do {@code EmpresaController}: consome exatamente as mesmas
 * portas de entrada, so muda o protocolo. Nenhuma regra de negocio e reescrita
 * aqui -- se ela existisse, teriamos duas versoes divergindo com o tempo.
 *
 * <p>As descricoes de {@code @Tool} e {@code @ToolParam} viram o JSON Schema que o
 * modelo enxerga em {@code tools/list}, entao elas sao parte da interface publica:
 * escreva-as pensando em quem vai chamar a ferramenta sem ler o codigo.
 */
@Medido
@ApplicationScoped
// Sem isto, uma excecao de negocio vira um erro JSON-RPC generico ("Internal
// error") e o modelo perde a mensagem que explica o que fazer. Com ela, a falha
// volta como isError=true + texto -- mesmo comportamento do Spring AI, que ja
// faz isso por padrao.
@WrapBusinessError(DomainException.class)
public class EmpresaMcpTools {

    private final CadastrarEmpresaUseCase cadastrar;
    private final AtualizarEmpresaUseCase atualizar;
    private final AlterarStatusEmpresaUseCase alterarStatus;
    private final RemoverEmpresaUseCase remover;
    private final BuscarEmpresaUseCase buscar;
    private final ListarEmpresasUseCase listar;
    private final ObterResumoEmpresasUseCase resumo;

    public EmpresaMcpTools(
            CadastrarEmpresaUseCase cadastrar,
            AtualizarEmpresaUseCase atualizar,
            AlterarStatusEmpresaUseCase alterarStatus,
            RemoverEmpresaUseCase remover,
            BuscarEmpresaUseCase buscar,
            ListarEmpresasUseCase listar,
            ObterResumoEmpresasUseCase resumo) {
        this.cadastrar = cadastrar;
        this.atualizar = atualizar;
        this.alterarStatus = alterarStatus;
        this.remover = remover;
        this.buscar = buscar;
        this.listar = listar;
        this.resumo = resumo;
    }

    @Tool(name = "listar_empresas",
            description = "Lista as empresas cadastradas na plataforma, com busca textual e filtros. "
                    + "Use para responder perguntas como 'quais empresas temos em SC?' ou "
                    + "'me mostre as empresas inativas'.")
    public McpDtos.PaginaView listarEmpresas(
            @ToolArg(required = false, description = "Busca livre por razao social, nome fantasia ou CNPJ")
            String termo,
            @ToolArg(required = false, description = "Filtro de status na plataforma: ATIVA ou INATIVA")
            String status,
            @ToolArg(required = false, description = "Sigla da UF, ex.: SC")
            String uf,
            @ToolArg(required = false, description = "Codigo CNAE presente nas atividades da empresa")
            String cnae,
            @ToolArg(required = false, description = "Pagina, comecando em 0. Padrao: 0")
            Integer pagina,
            @ToolArg(required = false, description = "Itens por pagina, maximo 200. Padrao: 20")
            Integer tamanho) {

        FiltroEmpresas filtro = new FiltroEmpresas(
                termo,
                status == null || status.isBlank() ? null : StatusEmpresa.de(status),
                uf,
                cnae,
                pagina == null ? 0 : pagina,
                tamanho == null ? 20 : tamanho,
                "criadoEm",
                false);

        return McpViewMapper.paraView(listar.executar(filtro));
    }

    @Tool(name = "buscar_empresa",
            description = "Busca uma empresa ja cadastrada pelo id interno ou pelo CNPJ. "
                    + "Retorna os dados completos, incluindo endereco, CNAEs e representantes.")
    public McpDtos.EmpresaView buscarEmpresa(
            @ToolArg(description = "Id interno (UUID) ou CNPJ da empresa, com ou sem mascara")
            String idOuCnpj) {

        Empresa empresa = Cnpj.ehValido(idOuCnpj)
                ? buscar.porCnpj(idOuCnpj)
                : buscar.porId(idOuCnpj);
        return McpViewMapper.paraView(empresa);
    }

    @Tool(name = "resumo_empresas",
            description = "Metricas gerais da base: total de empresas, ativas, inativas, cadastros dos "
                    + "ultimos 30 dias, capital social somado e distribuicao por UF e por CNAE principal.")
    public ResumoEmpresas resumoEmpresas() {
        return resumo.executar();
    }

    @Tool(name = "cadastrar_empresa",
            description = "Cadastra uma nova empresa. Antes de chamar, use consultar_cnpj para preencher "
                    + "razao social, endereco e CNAEs automaticamente, e pergunte ao usuario o CPF e o "
                    + "telefone do representante -- a Receita nao fornece esses dados. "
                    + "O CNAE principal deve existir no catalogo local (veja buscar_cnaes).")
    public McpDtos.OperacaoResultado cadastrarEmpresa(
            @ToolArg(description = "CNPJ com 14 digitos, com ou sem mascara") String cnpj,
            @ToolArg(description = "Razao social exatamente como consta na Receita") String razaoSocial,
            @ToolArg(required = false, description = "Nome fantasia") String nomeFantasia,
            @ToolArg(required = false, description = "Situacao na Receita: ATIVA, BAIXADA, SUSPENSA, INAPTA, NULA")
            String situacaoCadastral,
            @ToolArg(required = false, description = "Natureza juridica, ex.: Sociedade Empresaria Limitada")
            String naturezaJuridica,
            @ToolArg(required = false, description = "Porte: MEI, ME, EPP ou DEMAIS") String porte,
            @ToolArg(required = false, description = "Capital social em reais, ex.: 20000.00") Double capitalSocial,
            @ToolArg(required = false, description = "Data de abertura no formato AAAA-MM-DD") String dataInicioAtividade,
            @ToolArg(required = false, description = "E-mail de contato da empresa") String email,
            @ToolArg(description = "Endereco completo da empresa") McpDtos.EnderecoInput endereco,
            @ToolArg(description = "Codigo do CNAE principal, 7 digitos, ex.: 6202300") String cnaePrincipal,
            @ToolArg(required = false, description = "Codigos dos CNAEs secundarios") List<String> cnaesSecundarios,
            @ToolArg(description = "Representantes legais; pelo menos um, com nome completo, CPF e telefone")
            List<McpDtos.RepresentanteInput> representantes,
            @ToolArg(required = false, description = "Observacoes livres") String observacoes) {

        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                cnpj,
                razaoSocial,
                nomeFantasia,
                situacaoCadastral,
                null,
                naturezaJuridica,
                porte,
                capitalSocial == null ? null : BigDecimal.valueOf(capitalSocial),
                data(dataInicioAtividade),
                email,
                converter(endereco),
                cnaePrincipal,
                McpViewMapper.ouVazia(cnaesSecundarios),
                converter(representantes),
                observacoes);

        Empresa empresa = cadastrar.executar(comando);
        return McpDtos.OperacaoResultado.ok(
                "Empresa cadastrada com sucesso.", empresa.id().valor(), empresa.cnpj().formatado());
    }

    @Tool(name = "atualizar_empresa",
            description = "Atualiza os dados de uma empresa ja cadastrada. Informe apenas o que muda: "
                    + "endereco, CNAEs e representantes em branco preservam os valores atuais. "
                    + "O CNPJ nao pode ser alterado.")
    public McpDtos.OperacaoResultado atualizarEmpresa(
            @ToolArg(description = "Id interno da empresa (obtenha com buscar_empresa)") String empresaId,
            @ToolArg(description = "Razao social") String razaoSocial,
            @ToolArg(required = false, description = "Nome fantasia") String nomeFantasia,
            @ToolArg(required = false, description = "Situacao na Receita") String situacaoCadastral,
            @ToolArg(required = false, description = "Natureza juridica") String naturezaJuridica,
            @ToolArg(required = false, description = "Porte: MEI, ME, EPP ou DEMAIS") String porte,
            @ToolArg(required = false, description = "Capital social em reais") Double capitalSocial,
            @ToolArg(required = false, description = "Data de abertura AAAA-MM-DD") String dataInicioAtividade,
            @ToolArg(required = false, description = "E-mail de contato") String email,
            @ToolArg(required = false, description = "Novo endereco; omita para manter o atual")
            McpDtos.EnderecoInput endereco,
            @ToolArg(required = false, description = "Novo CNAE principal; omita para manter o atual")
            String cnaePrincipal,
            @ToolArg(required = false, description = "Novos CNAEs secundarios") List<String> cnaesSecundarios,
            @ToolArg(required = false, description = "Nova lista de representantes; omita para manter a atual")
            List<McpDtos.RepresentanteInput> representantes,
            @ToolArg(required = false, description = "Observacoes") String observacoes) {

        AtualizarEmpresaCommand comando = new AtualizarEmpresaCommand(
                razaoSocial,
                nomeFantasia,
                situacaoCadastral,
                null,
                naturezaJuridica,
                porte,
                capitalSocial == null ? null : BigDecimal.valueOf(capitalSocial),
                data(dataInicioAtividade),
                email,
                converter(endereco),
                cnaePrincipal,
                McpViewMapper.ouVazia(cnaesSecundarios),
                converter(McpViewMapper.ouVazia(representantes)),
                observacoes);

        Empresa empresa = atualizar.executar(empresaId, comando);
        return McpDtos.OperacaoResultado.ok(
                "Empresa atualizada com sucesso.", empresa.id().valor(), empresa.cnpj().formatado());
    }

    @Tool(name = "desativar_empresa",
            description = "Desativa uma empresa (desativacao logica: o cadastro continua na base, "
                    + "apenas sai do fluxo operacional). Prefira isto a remover_empresa.")
    public McpDtos.OperacaoResultado desativarEmpresa(
            @ToolArg(description = "Id interno da empresa") String empresaId) {
        Empresa empresa = alterarStatus.desativar(empresaId);
        return McpDtos.OperacaoResultado.ok(
                "Empresa desativada.", empresa.id().valor(), empresa.cnpj().formatado());
    }

    @Tool(name = "ativar_empresa", description = "Reativa uma empresa que estava desativada.")
    public McpDtos.OperacaoResultado ativarEmpresa(
            @ToolArg(description = "Id interno da empresa") String empresaId) {
        Empresa empresa = alterarStatus.ativar(empresaId);
        return McpDtos.OperacaoResultado.ok(
                "Empresa reativada.", empresa.id().valor(), empresa.cnpj().formatado());
    }

    @Tool(name = "remover_empresa",
            description = "Remove a empresa DEFINITIVAMENTE da base. Operacao irreversivel: confirme com "
                    + "o usuario antes de chamar. Para tirar do ar sem perder o historico, use desativar_empresa.")
    public McpDtos.OperacaoResultado removerEmpresa(
            @ToolArg(description = "Id interno da empresa") String empresaId) {
        Empresa empresa = buscar.porId(empresaId);
        remover.executar(empresaId);
        return McpDtos.OperacaoResultado.ok(
                "Empresa removida definitivamente.", empresa.id().valor(), empresa.cnpj().formatado());
    }

    // ------------------------------------------------------------------ apoio

    private static EnderecoCommand converter(McpDtos.EnderecoInput e) {
        if (e == null) {
            return null;
        }
        return new EnderecoCommand(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(),
                e.bairro(), e.cep(), e.municipio(), e.uf(), e.codigoMunicipio());
    }

    private static List<RepresentanteCommand> converter(List<McpDtos.RepresentanteInput> representantes) {
        return McpViewMapper.ouVazia(representantes).stream()
                .map(r -> new RepresentanteCommand(
                        r.nomeCompleto(), r.cpf(), r.telefone(), r.email(), r.cargo(), r.principal()))
                .toList();
    }

    private static LocalDate data(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new br.com.mariposa.domain.exception.ValidacaoException(
                    "Data invalida: '" + valor + "'. Use o formato AAAA-MM-DD.");
        }
    }
}
