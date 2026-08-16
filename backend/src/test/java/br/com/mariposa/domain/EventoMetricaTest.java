package br.com.mariposa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Eventos de metrica")
class EventoMetricaTest {

    @Test
    @DisplayName("chamada REST deriva sucesso do status HTTP")
    void sucessoVemDoStatus() {
        assertThat(EventoChamada.rest("GET /x", "GET", 200, 10, null, "m1").sucesso()).isTrue();
        assertThat(EventoChamada.rest("GET /x", "GET", 404, 10, "NAO_ENCONTRADO", "m1").sucesso()).isFalse();
        assertThat(EventoChamada.rest("GET /x", "GET", 500, 10, "ERRO", "m1").sucesso()).isFalse();
    }

    @Test
    @DisplayName("gera id e instante quando nao informados")
    void preencheIdEInstante() {
        EventoChamada evento = EventoChamada.mcp("buscar_cnaes", 5, true, null, "m1");
        assertThat(evento.id()).isNotBlank();
        assertThat(evento.instante()).isNotNull();
        assertThat(evento.canal()).isEqualTo(CanalOrigem.MCP);
    }

    @Test
    @DisplayName("marca chamadas acima de 1s como lentas")
    void detectaLentidao() {
        assertThat(EventoChamada.rest("GET /x", "GET", 200, 999, null, "m1").ehLenta()).isFalse();
        assertThat(EventoChamada.rest("GET /x", "GET", 200, 1000, null, "m1").ehLenta()).isTrue();
    }

    @Test
    @DisplayName("recusa duracao negativa e operacao vazia")
    void recusaInvalidos() {
        assertThatThrownBy(() -> new EventoChamada(null, null, CanalOrigem.REST, "GET /x", "GET", 200, -1, true, null, "m1"))
                .isInstanceOf(ValidacaoException.class);
        assertThatThrownBy(() -> new EventoChamada(null, null, CanalOrigem.REST, "  ", "GET", 200, 1, true, null, "m1"))
                .isInstanceOf(ValidacaoException.class);
    }

    @Test
    @DisplayName("separa o tempo de JVM do tempo de Spring")
    void calculaTempoAntesDoSpring() {
        EventoInicializacao boot = new EventoInicializacao(null, null, "app", "1", "local", "m1",
                "gru", 4_000, 4_500, "21", "Linux", 2, 512, 13, 1359);
        assertThat(boot.tempoAntesDoSpringMs()).isEqualTo(500);
    }

    @Test
    @DisplayName("canal desconhecido cai em SISTEMA em vez de estourar")
    void canalTolerante() {
        assertThat(CanalOrigem.de("grpc")).isEqualTo(CanalOrigem.SISTEMA);
        assertThat(CanalOrigem.de("rest")).isEqualTo(CanalOrigem.REST);
        assertThat(CanalOrigem.de(null)).isEqualTo(CanalOrigem.SISTEMA);
    }
}
