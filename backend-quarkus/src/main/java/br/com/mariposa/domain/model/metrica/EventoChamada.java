package br.com.mariposa.domain.model.metrica;

import br.com.mariposa.domain.exception.ValidacaoException;
import java.time.Instant;
import java.util.UUID;

/**
 * Uma chamada atendida pelo sistema, ja concluida.
 *
 * <p>E um evento: imutavel e sobre o passado. Nao ha comportamento para mudar
 * seu estado, so leitura.
 *
 * <p><b>Cuidado com cardinalidade:</b> {@code operacao} guarda o <i>padrao</i> da
 * rota ({@code GET /api/v1/empresas/&#123;id&#125;}), nunca o caminho concreto com o id
 * dentro. Guardar o caminho concreto criaria um valor distinto por empresa e
 * tornaria qualquer agrupamento inutil.
 *
 * @param canal      REST ou MCP
 * @param operacao   rota (REST) ou nome da ferramenta (MCP)
 * @param metodo     verbo HTTP; nulo no MCP
 * @param status     status HTTP; nulo no MCP
 * @param duracaoMs  tempo de parede da chamada
 * @param codigoErro codigo da excecao de dominio, quando houve falha
 * @param instancia  qual maquina atendeu (util com mais de uma no ar)
 */
public record EventoChamada(
        String id,
        Instant instante,
        CanalOrigem canal,
        String operacao,
        String metodo,
        Integer status,
        long duracaoMs,
        boolean sucesso,
        String codigoErro,
        String instancia) {

    public EventoChamada {
        if (canal == null) {
            throw new ValidacaoException("Canal de origem e obrigatorio na metrica");
        }
        if (operacao == null || operacao.isBlank()) {
            throw new ValidacaoException("Operacao e obrigatoria na metrica");
        }
        if (duracaoMs < 0) {
            throw new ValidacaoException("Duracao nao pode ser negativa");
        }
        id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
        instante = instante == null ? Instant.now() : instante;
        operacao = operacao.trim();
    }

    public static EventoChamada rest(
            String operacao, String metodo, int status, long duracaoMs, String codigoErro, String instancia) {
        return new EventoChamada(
                null, Instant.now(), CanalOrigem.REST, operacao, metodo, status,
                duracaoMs, status < 400, codigoErro, instancia);
    }

    public static EventoChamada mcp(
            String ferramenta, long duracaoMs, boolean sucesso, String codigoErro, String instancia) {
        return new EventoChamada(
                null, Instant.now(), CanalOrigem.MCP, ferramenta, null, null,
                duracaoMs, sucesso, codigoErro, instancia);
    }

    /** Chamadas acima de 1s merecem atencao numa API que so le do proprio banco. */
    public boolean ehLenta() {
        return duracaoMs >= 1_000;
    }
}
