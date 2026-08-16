package br.com.mariposa.application.query;

import java.math.BigDecimal;
import java.util.List;

/**
 * Metricas exibidas no cabecalho da tela de empresas e devolvidas pela
 * ferramenta MCP {@code resumo_empresas}.
 *
 * @param total                 empresas cadastradas na plataforma
 * @param ativas                empresas com status ATIVA
 * @param inativas              empresas com status INATIVA
 * @param ativasNaReceita       empresas cuja situacao cadastral na Receita e ATIVA
 * @param cadastradasUltimos30Dias volume recente de cadastro
 * @param totalRepresentantes   soma de representantes legais cadastrados
 * @param capitalSocialTotal    soma do capital social declarado
 * @param topUfs                distribuicao por UF (maiores primeiro)
 * @param topCnaes              atividades principais mais frequentes
 */
public record ResumoEmpresas(
        long total,
        long ativas,
        long inativas,
        long ativasNaReceita,
        long cadastradasUltimos30Dias,
        long totalRepresentantes,
        BigDecimal capitalSocialTotal,
        List<Contagem> topUfs,
        List<Contagem> topCnaes) {

    public ResumoEmpresas {
        capitalSocialTotal = capitalSocialTotal == null ? BigDecimal.ZERO : capitalSocialTotal;
        topUfs = topUfs == null ? List.of() : List.copyOf(topUfs);
        topCnaes = topCnaes == null ? List.of() : List.copyOf(topCnaes);
    }

    public static ResumoEmpresas vazio() {
        return new ResumoEmpresas(0, 0, 0, 0, 0, 0, BigDecimal.ZERO, List.of(), List.of());
    }

    /** Percentual de empresas ativas, de 0 a 100, arredondado em uma casa. */
    public double percentualAtivas() {
        if (total == 0) {
            return 0d;
        }
        return Math.round((ativas * 1000d) / total) / 10d;
    }

    /** Par chave/quantidade usado nas distribuicoes. */
    public record Contagem(String chave, String rotulo, long quantidade) {
        public static Contagem de(String chave, long quantidade) {
            return new Contagem(chave, chave, quantidade);
        }
    }
}
