package br.com.mariposa.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.util.List;

/** Metricas do cabecalho da tela de empresas. */
public record ResumoEmpresasResponse(
        long total,
        long ativas,
        long inativas,
        long ativasNaReceita,
        long cadastradasUltimos30Dias,
        long totalRepresentantes,
        BigDecimal capitalSocialTotal,
        double percentualAtivas,
        List<ContagemResponse> topUfs,
        List<ContagemResponse> topCnaes) {

    public record ContagemResponse(String chave, String rotulo, long quantidade) {
    }
}
