package br.com.mariposa.config;

import br.com.mariposa.adapter.in.rest.MetricaHttpInterceptor;
import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS para o frontend em Vite (http://localhost:5173 no ambiente local).
 * As origens permitidas vem de {@code mariposa.cors.origens} para nao ficarem
 * cravadas no codigo.
 */
@Configuration
public class WebConfiguration implements WebMvcConfigurer {

    private final List<String> origensPermitidas;
    private final RegistrarMetricasUseCase registrarMetricas;
    private final IdentidadeInstancia identidade;
    private final boolean metricasHabilitadas;

    public WebConfiguration(
            @Value("${mariposa.cors.origens}") List<String> origensPermitidas,
            @Value("${mariposa.metricas.habilitadas:true}") boolean metricasHabilitadas,
            RegistrarMetricasUseCase registrarMetricas,
            IdentidadeInstancia identidade) {
        this.origensPermitidas = origensPermitidas;
        this.metricasHabilitadas = metricasHabilitadas;
        this.registrarMetricas = registrarMetricas;
        this.identidade = identidade;
    }

    /** Liga o cronometro de requisicoes REST. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (!metricasHabilitadas) {
            return;
        }
        registry.addInterceptor(new MetricaHttpInterceptor(registrarMetricas, identidade.id()))
                .addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(origensPermitidas.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);

        // O endpoint MCP tambem precisa de CORS quando um cliente roda no navegador.
        registry.addMapping("/mcp/**")
                .allowedOriginPatterns(origensPermitidas.toArray(String[]::new))
                .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Mcp-Session-Id")
                .maxAge(3600);
    }
}
