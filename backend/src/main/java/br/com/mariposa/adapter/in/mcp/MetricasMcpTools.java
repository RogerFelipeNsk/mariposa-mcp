package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import java.util.List;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * Ferramentas MCP de observabilidade.
 *
 * <p>Permitem perguntar em linguagem natural: "como esteve a API nas ultimas 6
 * horas?", "qual operacao esta mais lenta?", "quanto tempo o sistema leva para
 * subir?".
 */
public class MetricasMcpTools {

    private final ConsultarMetricasUseCase consultar;

    public MetricasMcpTools(ConsultarMetricasUseCase consultar) {
        this.consultar = consultar;
    }

    @Tool(name = "resumo_metricas",
            description = "Analisa o desempenho do sistema numa janela de tempo: total de chamadas, "
                    + "taxa de sucesso, tempo medio, p50, p95, operacoes mais lentas e erros mais "
                    + "frequentes. Cobre tanto a API REST quanto as proprias chamadas MCP.")
    public ResumoMetricas resumoMetricas(
            @ToolParam(required = false, description = "Janela em horas para tras. Padrao: 24")
            Integer horas,
            @ToolParam(required = false, description = "Filtra o canal: REST ou MCP. Vazio traz os dois")
            String canal,
            @ToolParam(required = false,
                    description = "Filtra uma operacao especifica, ex.: 'GET /api/v1/empresas' ou 'cadastrar_empresa'")
            String operacao) {

        FiltroMetricas base = FiltroMetricas.ultimasHoras(horas == null ? 24 : horas);
        return consultar.resumir(new FiltroMetricas(
                base.desde(),
                base.ate(),
                canal == null || canal.isBlank()
                        ? null
                        : br.com.mariposa.domain.model.metrica.CanalOrigem.de(canal),
                operacao,
                false));
    }

    @Tool(name = "metricas_inicializacao",
            description = "Historico de inicializacoes da aplicacao: tempo de startup, recursos da "
                    + "maquina e versao. Util para detectar regressao no tempo de boot ou comparar "
                    + "cold starts entre maquinas.")
    public List<InicializacaoView> metricasInicializacao(
            @ToolParam(required = false, description = "Quantos boots trazer. Padrao: 10") Integer limite) {

        return consultar.ultimasInicializacoes(limite == null ? 10 : limite).stream()
                .map(e -> new InicializacaoView(
                        e.instante().toString(),
                        e.ambiente(),
                        e.instancia(),
                        e.regiao(),
                        e.tempoStartupMs(),
                        e.tempoJvmMs(),
                        e.tempoAntesDoSpringMs(),
                        e.versaoJava(),
                        e.processadores(),
                        e.memoriaMaximaMb(),
                        e.ferramentasMcp(),
                        e.cnaesNoCatalogo()))
                .toList();
    }

    /** Um boot, em formato legivel para o modelo. */
    public record InicializacaoView(
            String instante,
            String ambiente,
            String instancia,
            String regiao,
            long tempoStartupMs,
            long tempoJvmMs,
            long tempoAntesDoSpringMs,
            String versaoJava,
            int processadores,
            long memoriaMaximaMb,
            int ferramentasMcp,
            long cnaesNoCatalogo) {
    }
}
