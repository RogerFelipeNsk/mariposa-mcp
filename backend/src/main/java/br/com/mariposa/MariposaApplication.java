package br.com.mariposa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada do backend Mariposa.
 *
 * <p>Um unico processo publica dois adapters de entrada sobre o mesmo nucleo:
 * <ul>
 *   <li>{@code /api/v1/**} -- API REST consumida pelo frontend React;</li>
 *   <li>{@code /mcp} -- servidor MCP em Streamable HTTP, consumido por clientes de IA.</li>
 * </ul>
 */
@SpringBootApplication
public class MariposaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MariposaApplication.class, args);
    }
}
