package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.config.IdentidadeInstancia;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Cronometra cada requisicao REST.
 *
 * <p>No Spring isso era um {@code HandlerInterceptor}; aqui sao dois filtros de
 * Jakarta REST no mesmo objeto. O template da rota vem da anotacao
 * {@code @Path} da classe e do metodo, via {@link ResourceInfo} -- de novo para
 * evitar registrar o caminho concreto e explodir a cardinalidade.
 */
@Provider
public class MetricaHttpFiltro implements ContainerRequestFilter, ContainerResponseFilter {

    private static final String INICIO = "mariposa.inicioNano";

    private static final List<String> IGNORADAS =
            List.of("/q/", "/api/v1/metricas", "/favicon.ico");

    @Context
    ResourceInfo recurso;

    private final RegistrarMetricasUseCase registrar;
    private final IdentidadeInstancia identidade;
    private final boolean habilitadas;

    public MetricaHttpFiltro(
            RegistrarMetricasUseCase registrar,
            IdentidadeInstancia identidade,
            @ConfigProperty(name = "mariposa.metricas.habilitadas", defaultValue = "true") boolean habilitadas) {
        this.registrar = registrar;
        this.identidade = identidade;
        this.habilitadas = habilitadas;
    }

    @Override
    public void filter(ContainerRequestContext requisicao) {
        if (habilitadas && !ignorar(requisicao)) {
            requisicao.setProperty(INICIO, System.nanoTime());
        }
    }

    @Override
    public void filter(ContainerRequestContext requisicao, ContainerResponseContext resposta) {
        Object inicio = requisicao.getProperty(INICIO);
        if (inicio == null) {
            return;
        }
        long duracaoMs = (System.nanoTime() - (long) inicio) / 1_000_000;

        registrar.registrarChamada(EventoChamada.rest(
                operacao(requisicao),
                requisicao.getMethod(),
                resposta.getStatus(),
                duracaoMs,
                (String) requisicao.getProperty(TradutorDeErros.PROPRIEDADE_CODIGO_ERRO),
                identidade.id()));
    }

    /** Reconstroi "GET /api/v1/empresas/{id}" a partir das anotacoes do recurso. */
    private String operacao(ContainerRequestContext requisicao) {
        String rota = "/" + requisicao.getUriInfo().getPath();
        if (recurso != null && recurso.getResourceClass() != null) {
            jakarta.ws.rs.Path classe = recurso.getResourceClass().getAnnotation(jakarta.ws.rs.Path.class);
            jakarta.ws.rs.Path metodo = recurso.getResourceMethod() == null
                    ? null : recurso.getResourceMethod().getAnnotation(jakarta.ws.rs.Path.class);
            if (classe != null) {
                rota = classe.value() + (metodo == null ? "" : metodo.value());
            }
        }
        return requisicao.getMethod() + " " + rota;
    }

    private static boolean ignorar(ContainerRequestContext requisicao) {
        String caminho = "/" + requisicao.getUriInfo().getPath();
        return IGNORADAS.stream().anyMatch(caminho::startsWith);
    }
}
