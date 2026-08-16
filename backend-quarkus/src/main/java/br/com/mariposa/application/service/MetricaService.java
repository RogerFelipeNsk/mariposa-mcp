package br.com.mariposa.application.service;

import br.com.mariposa.application.port.in.ConsultarMetricasUseCase;
import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.application.port.out.MetricaRepositoryPort;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import java.util.List;
import java.util.Objects;

/**
 * Coleta e analise de metricas.
 *
 * <p>Uma regra atravessa toda esta classe: <b>observabilidade nunca pode
 * derrubar o que ela observa</b>. Por isso o registro engole qualquer falha --
 * um Mongo indisponivel deve custar metricas perdidas, jamais uma requisicao
 * com erro 500.
 *
 * <p>A analise, ao contrario, propaga erros normalmente: quem consulta o resumo
 * quer saber se a consulta falhou.
 */
public class MetricaService implements RegistrarMetricasUseCase, ConsultarMetricasUseCase {

    private static final int LIMITE_MAXIMO = 500;

    private final MetricaRepositoryPort repositorio;

    public MetricaService(MetricaRepositoryPort repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    // ------------------------------------------------------------------ coleta

    @Override
    public void registrarChamada(EventoChamada evento) {
        if (evento == null) {
            return;
        }
        try {
            repositorio.registrar(evento);
        } catch (RuntimeException e) {
            // Silencio proposital: nao ha a quem reclamar sem arriscar a requisicao.
            // O adapter ja loga e contabiliza descartes em eventosDescartados().
        }
    }

    @Override
    public void registrarInicializacao(EventoInicializacao evento) {
        if (evento == null) {
            return;
        }
        try {
            repositorio.registrar(evento);
        } catch (RuntimeException e) {
            // Idem: uma falha aqui nao pode impedir a aplicacao de ficar pronta.
        }
    }

    // ------------------------------------------------------------------ analise

    @Override
    public ResumoMetricas resumir(FiltroMetricas filtro) {
        return repositorio.resumir(filtro == null ? FiltroMetricas.ultimas24Horas() : filtro);
    }

    @Override
    public List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite) {
        int limiteEfetivo = limite <= 0 ? 50 : Math.min(limite, LIMITE_MAXIMO);
        return repositorio.ultimasChamadas(
                filtro == null ? FiltroMetricas.ultimas24Horas() : filtro, limiteEfetivo);
    }

    @Override
    public List<EventoInicializacao> ultimasInicializacoes(int limite) {
        return repositorio.ultimasInicializacoes(limite <= 0 ? 20 : Math.min(limite, 100));
    }
}
