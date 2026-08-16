package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Leitura das metricas coletadas. Estas rotas nao sao medidas. */
@Path("/api/v1/metricas")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Metricas", description = "Desempenho da API e das ferramentas MCP")
public class MetricaResource {

    private final ConsultarMetricasUseCase consultar;

    public MetricaResource(ConsultarMetricasUseCase consultar) {
        this.consultar = consultar;
    }

    @GET
    @Path("/resumo")
    @Operation(summary = "Resumo de desempenho numa janela de tempo")
    public ResumoMetricas resumo(
            @QueryParam("horas") @DefaultValue("24") int horas,
            @QueryParam("canal") String canal,
            @QueryParam("operacao") String operacao) {
        return consultar.resumir(filtro(horas, canal, operacao, false));
    }

    @GET
    @Path("/chamadas")
    @Operation(summary = "Ultimas chamadas registradas")
    public List<EventoChamada> chamadas(
            @QueryParam("horas") @DefaultValue("24") int horas,
            @QueryParam("canal") String canal,
            @QueryParam("operacao") String operacao,
            @QueryParam("apenasErros") @DefaultValue("false") boolean apenasErros,
            @QueryParam("limite") @DefaultValue("50") int limite) {
        return consultar.ultimasChamadas(filtro(horas, canal, operacao, apenasErros), limite);
    }

    @GET
    @Path("/inicializacoes")
    @Operation(summary = "Historico de boots da aplicacao")
    public List<EventoInicializacao> inicializacoes(@QueryParam("limite") @DefaultValue("20") int limite) {
        return consultar.ultimasInicializacoes(limite);
    }

    private static FiltroMetricas filtro(int horas, String canal, String operacao, boolean apenasErros) {
        FiltroMetricas base = FiltroMetricas.ultimasHoras(horas);
        return new FiltroMetricas(base.desde(), base.ate(),
                canal == null || canal.isBlank() ? null : CanalOrigem.de(canal),
                operacao, apenasErros);
    }
}
