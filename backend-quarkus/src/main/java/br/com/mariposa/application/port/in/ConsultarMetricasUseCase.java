package br.com.mariposa.application.port.in;

import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import java.util.List;

/** Porta de entrada da analise. */
public interface ConsultarMetricasUseCase {

    ResumoMetricas resumir(FiltroMetricas filtro);

    List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite);

    List<EventoInicializacao> ultimasInicializacoes(int limite);
}
