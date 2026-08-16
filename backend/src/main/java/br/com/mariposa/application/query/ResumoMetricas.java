package br.com.mariposa.application.query;

import java.time.Instant;
import java.util.List;

/**
 * Resultado da analise de metricas.
 *
 * <p>Todos os percentis e medias sao calculados por agregacao no MongoDB -- os
 * eventos brutos nunca vem para a memoria da aplicacao.
 *
 * @param p95Ms 95% das chamadas terminaram em ate este tempo. E a metrica que
 *              revela o usuario que espera, e que a media esconde.
 */
public record ResumoMetricas(
        Instant desde,
        Instant ate,
        long totalChamadas,
        long sucessos,
        long falhas,
        double duracaoMediaMs,
        long p50Ms,
        long p95Ms,
        long duracaoMaximaMs,
        long chamadasLentas,
        List<PorCanal> porCanal,
        List<PorOperacao> topPorVolume,
        List<PorOperacao> topPorDuracao,
        List<PorErro> erros) {

    public ResumoMetricas {
        porCanal = porCanal == null ? List.of() : List.copyOf(porCanal);
        topPorVolume = topPorVolume == null ? List.of() : List.copyOf(topPorVolume);
        topPorDuracao = topPorDuracao == null ? List.of() : List.copyOf(topPorDuracao);
        erros = erros == null ? List.of() : List.copyOf(erros);
    }

    public static ResumoMetricas vazio(Instant desde, Instant ate) {
        return new ResumoMetricas(desde, ate, 0, 0, 0, 0, 0, 0, 0, 0,
                List.of(), List.of(), List.of(), List.of());
    }

    /** Percentual de chamadas bem-sucedidas, de 0 a 100. */
    public double taxaSucesso() {
        if (totalChamadas == 0) {
            return 100d;
        }
        return Math.round((sucessos * 1000d) / totalChamadas) / 10d;
    }

    public record PorCanal(String canal, long chamadas, double duracaoMediaMs, long falhas) {
    }

    public record PorOperacao(
            String canal, String operacao, long chamadas, double duracaoMediaMs, long duracaoMaximaMs, long falhas) {
    }

    public record PorErro(String codigo, long ocorrencias, String ultimaOperacao) {
    }
}
