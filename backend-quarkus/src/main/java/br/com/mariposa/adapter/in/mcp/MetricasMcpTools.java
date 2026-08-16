package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import java.util.List;
import br.com.mariposa.domain.exception.DomainException;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.WrapBusinessError;
import io.quarkiverse.mcp.server.ToolArg;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Ferramentas MCP de observabilidade.
 *
 * <p>Permitem perguntar em linguagem natural: "como esteve a API nas ultimas 6
 * horas?", "qual operacao esta mais lenta?", "quanto tempo o sistema leva para
 * subir?".
 */
@Medido
@ApplicationScoped
// Sem isto, uma excecao de negocio vira um erro JSON-RPC generico ("Internal
// error") e o modelo perde a mensagem que explica o que fazer. Com ela, a falha
// volta como isError=true + texto -- mesmo comportamento do Spring AI, que ja
// faz isso por padrao.
@WrapBusinessError(DomainException.class)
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
            @ToolArg(required = false, description = "Janela em horas para tras. Padrao: 24")
            Integer horas,
            @ToolArg(required = false, description = "Filtra o canal: REST ou MCP. Vazio traz os dois")
            String canal,
            @ToolArg(required = false,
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
            @ToolArg(required = false, description = "Quantos boots trazer. Padrao: 10") Integer limite) {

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
