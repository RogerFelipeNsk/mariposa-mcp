package br.com.mariposa.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Clientes HTTP dos servicos externos.
 *
 * <p>Cada porta de saida ganha o seu proprio {@link RestClient}, com base URL,
 * cabecalhos e timeouts proprios. Timeout explicito e obrigatorio: sem ele, uma
 * API externa lenta trava as threads do nosso servidor.
 */
@Configuration
public class ClientesHttpConfiguration {

    @Bean
    public RestClient openCnpjRestClient(
            RestClient.Builder builder,
            @Value("${mariposa.opencnpj.base-url}") String baseUrl,
            @Value("${mariposa.opencnpj.connect-timeout:5s}") Duration connectTimeout,
            @Value("${mariposa.opencnpj.read-timeout:20s}") Duration readTimeout) {

        return builder
                .baseUrl(baseUrl)
                .requestFactory(fabrica(connectTimeout, readTimeout))
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .defaultHeader(HttpHeaders.USER_AGENT, "mariposa-backend/0.1.0")
                .build();
    }

    @Bean
    public RestClient listaCnaeRestClient(
            RestClient.Builder builder,
            @Value("${mariposa.lista-cnae.base-url}") String baseUrl,
            @Value("${mariposa.lista-cnae.token:}") String token,
            @Value("${mariposa.lista-cnae.connect-timeout:5s}") Duration connectTimeout,
            @Value("${mariposa.lista-cnae.read-timeout:60s}") Duration readTimeout) {

        return builder
                .baseUrl(baseUrl)
                .requestFactory(fabrica(connectTimeout, readTimeout))
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
    }

    private static SimpleClientHttpRequestFactory fabrica(Duration connectTimeout, Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return factory;
    }
}
