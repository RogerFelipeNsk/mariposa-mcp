package br.com.mariposa.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metadados do Swagger UI, disponivel em {@code /swagger-ui.html}. */
@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI mariposaOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Mariposa API")
                .version("0.1.0")
                .description("""
                        Backend hexagonal para cadastro de empresas.

                        As mesmas funcionalidades sao expostas por dois adapters de entrada:
                        esta API REST em `/api/v1` e um servidor MCP (Streamable HTTP) em `/mcp`.
                        """)
                .contact(new Contact().name("Mariposa"))
                .license(new License().name("MIT")));
    }
}
