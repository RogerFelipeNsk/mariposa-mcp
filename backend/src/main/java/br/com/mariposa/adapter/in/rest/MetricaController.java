package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Leitura das metricas coletadas.
 *
 * <p>Estas rotas nao sao medidas: o {@link MetricaHttpInterceptor} as ignora, para
 * consultar o painel nao inflar os proprios numeros.
 */
@RestController
@RequestMapping("/api/v1/metricas")
@Tag(name = "Metricas", description = "Desempenho da API e das ferramentas MCP")
public class MetricaController {

    private final ConsultarMetricasUseCase consultar;

    public MetricaController(ConsultarMetricasUseCase consultar) {
        this.consultar = consultar;
    }

    @GetMapping("/resumo")
    @Operation(summary = "Resumo de desempenho numa janela de tempo",
            description = "Volume, taxa de sucesso, p50/p95, operacoes mais lentas e erros mais frequentes")
    public ResumoMetricas resumo(
            @RequestParam(defaultValue = "24") int horas,
            @RequestParam(required = false) String canal,
            @RequestParam(required = false) String operacao) {

        return consultar.resumir(filtro(horas, canal, operacao, false));
    }

    @GetMapping("/chamadas")
    @Operation(summary = "Ultimas chamadas registradas, da mais recente para a mais antiga")
    public List<EventoChamada> chamadas(
            @RequestParam(defaultValue = "24") int horas,
            @RequestParam(required = false) String canal,
            @RequestParam(required = false) String operacao,
            @RequestParam(defaultValue = "false") boolean apenasErros,
            @RequestParam(defaultValue = "50") int limite) {

        return consultar.ultimasChamadas(filtro(horas, canal, operacao, apenasErros), limite);
    }

    @GetMapping("/inicializacoes")
    @Operation(summary = "Historico de boots da aplicacao",
            description = "Cada registro e um cold start medido, com os recursos da maquina")
    public List<EventoInicializacao> inicializacoes(@RequestParam(defaultValue = "20") int limite) {
        return consultar.ultimasInicializacoes(limite);
    }

    private static FiltroMetricas filtro(int horas, String canal, String operacao, boolean apenasErros) {
        FiltroMetricas base = FiltroMetricas.ultimasHoras(horas);
        return new FiltroMetricas(
                base.desde(),
                base.ate(),
                canal == null || canal.isBlank() ? null : CanalOrigem.de(canal),
                operacao,
                apenasErros);
    }
}
