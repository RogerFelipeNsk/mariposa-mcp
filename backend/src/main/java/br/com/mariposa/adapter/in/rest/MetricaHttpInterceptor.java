package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Cronometra cada requisicao REST e registra o resultado.
 *
 * <p>Usa o <b>padrao da rota</b> ({@code /api/v1/empresas/&#123;id&#125;}) e nao o caminho
 * concreto. Registrar o caminho concreto criaria uma operacao distinta por
 * empresa, e o agrupamento por operacao perderia o sentido.
 *
 * <p>O codigo de erro vem de um atributo que o {@link GlobalExceptionHandler}
 * deixa na requisicao -- e assim que o interceptor sabe que um 409 foi
 * {@code EMPRESA_JA_CADASTRADA} sem precisar reinterpretar a resposta.
 */
public class MetricaHttpInterceptor implements HandlerInterceptor {

    /** Nome do atributo combinado com o {@link GlobalExceptionHandler}. */
    static final String ATRIBUTO_CODIGO_ERRO = "mariposa.codigoErro";

    private static final String ATRIBUTO_INICIO = "mariposa.inicioMs";

    /** Rotas que nao vale a pena medir: mediriam a si mesmas ou sao ruido. */
    private static final List<String> IGNORADAS =
            List.of("/actuator", "/swagger-ui", "/v3/api-docs", "/api/v1/metricas", "/favicon.ico");

    private final RegistrarMetricasUseCase registrar;
    private final String instancia;

    public MetricaHttpInterceptor(RegistrarMetricasUseCase registrar, String instancia) {
        this.registrar = registrar;
        this.instancia = instancia;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!ignorar(request)) {
            request.setAttribute(ATRIBUTO_INICIO, System.nanoTime());
        }
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {

        Object inicio = request.getAttribute(ATRIBUTO_INICIO);
        if (inicio == null) {
            return;
        }
        long duracaoMs = (System.nanoTime() - (long) inicio) / 1_000_000;

        registrar.registrarChamada(EventoChamada.rest(
                operacao(request),
                request.getMethod(),
                response.getStatus(),
                duracaoMs,
                (String) request.getAttribute(ATRIBUTO_CODIGO_ERRO),
                instancia));
    }

    private static String operacao(HttpServletRequest request) {
        Object padrao = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String rota = padrao != null ? padrao.toString() : request.getRequestURI();
        return request.getMethod() + " " + rota;
    }

    private static boolean ignorar(HttpServletRequest request) {
        String caminho = request.getRequestURI();
        return IGNORADAS.stream().anyMatch(caminho::startsWith);
    }
}
