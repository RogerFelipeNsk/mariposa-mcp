package br.com.mariposa.config;

import br.com.mariposa.adapter.in.mcp.CatalogoMcpTools;
import br.com.mariposa.adapter.in.mcp.EmpresaMcpTools;
import br.com.mariposa.adapter.in.mcp.McpMetricas;
import br.com.mariposa.adapter.in.mcp.MetricasMcpTools;
import br.com.mariposa.application.port.in.AlterarStatusEmpresaUseCase;
import br.com.mariposa.application.port.in.AtualizarEmpresaUseCase;
import br.com.mariposa.application.port.in.BuscarEmpresaUseCase;
import br.com.mariposa.application.port.in.CadastrarEmpresaUseCase;
import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.port.in.ListarEmpresasUseCase;
import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.application.port.in.ObterResumoEmpresasUseCase;
import br.com.mariposa.application.port.in.RemoverEmpresaUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registro das ferramentas MCP.
 *
 * <p>O servidor MCP roda em Streamable HTTP no endpoint {@code /mcp} (configurado
 * em {@code application.yml} via {@code spring.ai.mcp.server.protocol=STREAMABLE}).
 * O Spring AI le os metodos anotados com {@code @Tool} das classes registradas
 * abaixo, gera o JSON Schema de cada uma e as publica em {@code tools/list}.
 *
 * <p>As classes de ferramenta tambem sao instanciadas a mao, pelo mesmo motivo
 * dos servicos: elas dependem apenas das portas de entrada.
 */
@Configuration
public class McpConfiguration {

    @Bean
    public EmpresaMcpTools empresaMcpTools(
            CadastrarEmpresaUseCase cadastrar,
            AtualizarEmpresaUseCase atualizar,
            AlterarStatusEmpresaUseCase alterarStatus,
            RemoverEmpresaUseCase remover,
            BuscarEmpresaUseCase buscar,
            ListarEmpresasUseCase listar,
            ObterResumoEmpresasUseCase resumo) {
        return new EmpresaMcpTools(cadastrar, atualizar, alterarStatus, remover, buscar, listar, resumo);
    }

    @Bean
    public CatalogoMcpTools catalogoMcpTools(
            ConsultarCnpjUseCase consultarCnpj,
            ConsultarCnaeUseCase consultarCnae,
            SincronizarCnaesUseCase sincronizarCnaes) {
        return new CatalogoMcpTools(consultarCnpj, consultarCnae, sincronizarCnaes);
    }

    /**
     * Converte os metodos {@code @Tool} em ferramentas MCP. Adicionar uma nova
     * ferramenta e criar um metodo anotado numa dessas classes -- nada mais.
     */
    @Bean
    public ToolCallbackProvider mariposaTools(
            EmpresaMcpTools empresaMcpTools,
            CatalogoMcpTools catalogoMcpTools,
            MetricasMcpTools metricasMcpTools,
            RegistrarMetricasUseCase registrarMetricas,
            IdentidadeInstancia identidade,
            @org.springframework.beans.factory.annotation.Value("${mariposa.metricas.habilitadas:true}")
            boolean metricasHabilitadas) {

        ToolCallbackProvider provider = MethodToolCallbackProvider.builder()
                .toolObjects(empresaMcpTools, catalogoMcpTools, metricasMcpTools)
                .build();

        // Envolve cada ferramenta para cronometra-la pelo nome. Sem isso, toda
        // chamada MCP apareceria nas metricas como um unico "POST /mcp".
        return metricasHabilitadas
                ? McpMetricas.instrumentar(provider, registrarMetricas, identidade.id())
                : provider;
    }

    @Bean
    public MetricasMcpTools metricasMcpTools(ConsultarMetricasUseCase consultarMetricas) {
        return new MetricasMcpTools(consultarMetricas);
    }
}
