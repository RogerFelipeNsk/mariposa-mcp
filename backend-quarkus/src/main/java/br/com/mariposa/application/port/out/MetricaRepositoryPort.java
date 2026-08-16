package br.com.mariposa.application.port.out;

import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import java.util.List;

/**
 * Porta de saida das metricas.
 *
 * <p><b>A escrita e best-effort e assincrona.</b> {@code registrar} devolve o
 * controle imediatamente, enfileirando o evento; a gravacao acontece em lote,
 * fora da thread da requisicao. Metrica nunca pode atrasar nem derrubar a
 * chamada que ela esta medindo -- e por isso que o metodo nao devolve nada e
 * nao lanca excecao.
 */
public interface MetricaRepositoryPort {

    /** Enfileira uma chamada concluida. Nunca lanca. */
    void registrar(EventoChamada evento);

    /** Grava um boot. Sincrono: acontece uma vez, fora do caminho de requisicao. */
    void registrar(EventoInicializacao evento);

    ResumoMetricas resumir(FiltroMetricas filtro);

    /** Chamadas mais recentes, para inspecao pontual. */
    List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite);

    List<EventoInicializacao> ultimasInicializacoes(int limite);

    /** Quantos eventos foram descartados por excesso de fila (sinal de sobrecarga). */
    long eventosDescartados();
}
