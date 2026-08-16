package br.com.mariposa.application.port.in;

import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;

/**
 * Porta de entrada da coleta. Quem chama sao os proprios adapters de entrada
 * (o interceptor HTTP e o decorador de ferramentas MCP).
 */
public interface RegistrarMetricasUseCase {

    void registrarChamada(EventoChamada evento);

    void registrarInicializacao(EventoInicializacao evento);
}
