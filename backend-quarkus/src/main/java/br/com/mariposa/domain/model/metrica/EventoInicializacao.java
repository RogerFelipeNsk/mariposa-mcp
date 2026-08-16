package br.com.mariposa.domain.model.metrica;

import br.com.mariposa.domain.exception.ValidacaoException;
import java.time.Instant;
import java.util.UUID;

/**
 * Retrato de um boot da aplicacao.
 *
 * <p>Serve para responder duas perguntas: "quanto tempo levamos para subir?" e
 * "com que recursos subimos?". No Fly, onde a maquina hiberna e acorda, cada
 * registro aqui e um cold start medido.
 *
 * @param tempoStartupMs tempo ate o contexto do Spring ficar pronto
 * @param tempoJvmMs     uptime total do processo, inclui o que veio antes do Spring
 * @param ferramentasMcp quantas ferramentas o servidor MCP publicou
 * @param cnaesNoCatalogo tamanho do catalogo local no momento do boot
 */
public record EventoInicializacao(
        String id,
        Instant instante,
        String aplicacao,
        String versao,
        String ambiente,
        String instancia,
        String regiao,
        long tempoStartupMs,
        long tempoJvmMs,
        String versaoJava,
        String sistemaOperacional,
        int processadores,
        long memoriaMaximaMb,
        int ferramentasMcp,
        long cnaesNoCatalogo) {

    public EventoInicializacao {
        if (tempoStartupMs < 0 || tempoJvmMs < 0) {
            throw new ValidacaoException("Tempo de inicializacao nao pode ser negativo");
        }
        id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
        instante = instante == null ? Instant.now() : instante;
    }

    /** Quanto do boot aconteceu antes do Spring assumir (JVM, classloading). */
    public long tempoAntesDoSpringMs() {
        return Math.max(tempoJvmMs - tempoStartupMs, 0);
    }
}
