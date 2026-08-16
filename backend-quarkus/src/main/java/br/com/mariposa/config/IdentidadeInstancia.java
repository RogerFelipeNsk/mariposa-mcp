package br.com.mariposa.config;

import jakarta.enterprise.context.ApplicationScoped;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Quem sou eu e onde estou rodando -- gravado em cada metrica.
 *
 * <p>Diferenca de comportamento em relacao ao Spring que vale registrar: o
 * SmallRye Config <b>converte string vazia para null</b> e entao reclama que a
 * propriedade e obrigatoria. Ou seja, {@code defaultValue = ""} nao funciona
 * como o {@code ${VAR:}} do Spring. A forma correta aqui e {@link Optional},
 * que expressa "pode nao existir" sem ambiguidade.
 */
@ApplicationScoped
public class IdentidadeInstancia {

    private final String id;
    private final String regiao;
    private final String ambiente;
    private final String versao;
    private final String aplicacao;

    public IdentidadeInstancia(
            @ConfigProperty(name = "FLY_MACHINE_ID") Optional<String> maquinaFly,
            @ConfigProperty(name = "FLY_REGION", defaultValue = "local") String regiaoFly,
            @ConfigProperty(name = "quarkus.application.name") String aplicacao,
            @ConfigProperty(name = "mariposa.versao", defaultValue = "0.1.0") String versao,
            @ConfigProperty(name = "mariposa.ambiente") Optional<String> ambiente) {

        String maquina = maquinaFly.filter(v -> !v.isBlank()).orElse(null);
        this.id = maquina == null ? hostnameLocal() : maquina;
        this.regiao = regiaoFly;
        this.aplicacao = aplicacao;
        this.versao = versao;
        this.ambiente = ambiente.filter(v -> !v.isBlank())
                .orElse(maquina == null ? "local" : "fly");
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
