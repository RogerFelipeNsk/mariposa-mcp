package br.com.mariposa.config;

import java.net.InetAddress;
import java.net.UnknownHostException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Quem sou eu e onde estou rodando.
 *
 * <p>No Fly.io cada maquina recebe {@code FLY_MACHINE_ID} e {@code FLY_REGION} no
 * ambiente. Fora dele, caimos no hostname. Guardar isso em cada metrica permite
 * responder "essa lentidao foi so numa maquina ou em todas?" quando o app
 * escalar para mais de uma.
 */
@Component
public class IdentidadeInstancia {

    private final String id;
    private final String regiao;
    private final String ambiente;
    private final String versao;
    private final String aplicacao;

    public IdentidadeInstancia(
            @Value("${FLY_MACHINE_ID:}") String maquinaFly,
            @Value("${FLY_REGION:local}") String regiaoFly,
            @Value("${spring.application.name:mariposa-backend}") String aplicacao,
            @Value("${mariposa.versao:0.1.0}") String versao,
            @Value("${mariposa.ambiente:}") String ambiente) {

        this.id = maquinaFly.isBlank() ? hostnameLocal() : maquinaFly;
        this.regiao = regiaoFly;
        this.aplicacao = aplicacao;
        this.versao = versao;
        this.ambiente = ambiente.isBlank() ? (maquinaFly.isBlank() ? "local" : "fly") : ambiente;
    }

    public String id() { return id; }
    public String regiao() { return regiao; }
    public String ambiente() { return ambiente; }
    public String versao() { return versao; }
    public String aplicacao() { return aplicacao; }

    private static String hostnameLocal() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "desconhecida";
        }
    }
}
