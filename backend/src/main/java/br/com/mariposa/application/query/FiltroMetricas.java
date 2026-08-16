package br.com.mariposa.application.query;

import br.com.mariposa.domain.model.metrica.CanalOrigem;
import java.time.Duration;
import java.time.Instant;

/**
 * Janela de analise das metricas.
 *
 * @param desde     inicio da janela
 * @param ate       fim da janela
 * @param canal     REST ou MCP; nulo para os dois
 * @param operacao  filtra uma operacao especifica; nulo para todas
 * @param apenasErros considera so as chamadas que falharam
 */
public record FiltroMetricas(
        Instant desde,
        Instant ate,
        CanalOrigem canal,
        String operacao,
        boolean apenasErros) {

    public FiltroMetricas {
        ate = ate == null ? Instant.now() : ate;
        desde = desde == null ? ate.minus(Duration.ofHours(24)) : desde;
        operacao = (operacao == null || operacao.isBlank()) ? null : operacao.trim();
        if (desde.isAfter(ate)) {
            throw new IllegalArgumentException("A data inicial nao pode ser depois da final");
        }
    }

    /** Janela padrao: ultimas 24 horas, todos os canais. */
    public static FiltroMetricas ultimas24Horas() {
        return new FiltroMetricas(null, null, null, null, false);
    }

    public static FiltroMetricas ultimasHoras(int horas) {
        Instant agora = Instant.now();
        return new FiltroMetricas(agora.minus(Duration.ofHours(Math.max(horas, 1))), agora, null, null, false);
    }

    public Duration janela() {
        return Duration.between(desde, ate);
    }
}
