package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.adapter.in.mcp.dto.McpDtos;
import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import java.util.List;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * Ferramentas MCP de apoio ao cadastro: consulta de CNPJ na Receita e busca no
 * catalogo local de CNAEs.
 *
 * <p>Sao as ferramentas que o modelo usa <i>antes</i> de chamar
 * {@code cadastrar_empresa}, para nao inventar codigo de CNAE nem razao social.
 */
public class CatalogoMcpTools {

    private final ConsultarCnpjUseCase consultarCnpj;
    private final ConsultarCnaeUseCase consultarCnae;
    private final SincronizarCnaesUseCase sincronizarCnaes;

    public CatalogoMcpTools(
            ConsultarCnpjUseCase consultarCnpj,
            ConsultarCnaeUseCase consultarCnae,
            SincronizarCnaesUseCase sincronizarCnaes) {
        this.consultarCnpj = consultarCnpj;
        this.consultarCnae = consultarCnae;
        this.sincronizarCnaes = sincronizarCnaes;
    }

    @Tool(name = "consultar_cnpj",
            description = "Consulta um CNPJ na base publica da Receita Federal e devolve os dados ja no "
                    + "formato do cadastro: razao social, nome fantasia, endereco, CNAEs, telefones e "
                    + "quadro societario. O campo 'pendencias' lista o que a Receita NAO fornece e "
                    + "precisa ser perguntado ao usuario (tipicamente CPF e telefone do representante). "
                    + "Chame esta ferramenta antes de cadastrar_empresa.")
    public McpDtos.ConsultaCnpjView consultarCnpj(
            @ToolParam(description = "CNPJ com 14 digitos, com ou sem mascara") String cnpj) {
        return McpViewMapper.paraView(consultarCnpj.rascunhar(cnpj));
    }

    @Tool(name = "buscar_cnaes",
            description = "Busca atividades economicas (CNAE) no catalogo local por codigo ou por trecho "
                    + "da descricao, ex.: 'desenvolvimento de software' ou '6202'. Use para escolher o "
                    + "CNAE principal antes de cadastrar uma empresa -- nunca invente um codigo.")
    public List<McpDtos.CnaeView> buscarCnaes(
            @ToolParam(description = "Codigo ou trecho da descricao da atividade") String termo,
            @ToolParam(required = false, description = "Maximo de resultados, ate 100. Padrao: 20")
            Integer limite) {
        return consultarCnae.buscar(termo, limite == null ? 20 : limite).stream()
                .map(McpViewMapper::paraView)
                .toList();
    }

    @Tool(name = "sincronizar_cnaes",
            description = "Replica o catalogo oficial de CNAEs para o banco local. Use apenas quando "
                    + "buscar_cnaes nao encontrar nada, indicando que o catalogo esta vazio.")
    public SincronizarCnaesUseCase.Resultado sincronizarCnaes(
            @ToolParam(required = false,
                    description = "Origem: 'arquivo' usa o snapshot versionado (padrao, offline); "
                            + "'api' chama a Lista CNAE e consome creditos")
            String origem) {
        return "api".equalsIgnoreCase(origem)
                ? sincronizarCnaes.sincronizarDaApiExterna()
                : sincronizarCnaes.sincronizarDoArquivoLocal();
    }
}
