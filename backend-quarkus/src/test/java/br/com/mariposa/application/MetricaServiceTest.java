package br.com.mariposa.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.application.port.out.MetricaRepositoryPort;
import br.com.mariposa.application.query.FiltroMetricas;
import br.com.mariposa.application.query.ResumoMetricas;
import br.com.mariposa.application.service.MetricaService;
import br.com.mariposa.domain.model.metrica.CanalOrigem;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MetricaService")
class MetricaServiceTest {

    @Test
    @DisplayName("registra a chamada no repositorio")
    void registraChamada() {
        RepositorioFake repositorio = new RepositorioFake();
        MetricaService servico = new MetricaService(repositorio);

        servico.registrarChamada(
                EventoChamada.rest("GET /api/v1/empresas", "GET", 200, 42, null, "maquina-1"));

        assertThat(repositorio.chamadas).hasSize(1);
        assertThat(repositorio.chamadas.getFirst().canal()).isEqualTo(CanalOrigem.REST);
    }

    @Test
    @DisplayName("engole falha do repositorio: metrica nunca derruba a requisicao medida")
    void naoPropagaFalhaNaColeta() {
        MetricaService servico = new MetricaService(new RepositorioQueFalha());

        assertThatCode(() -> servico.registrarChamada(
                EventoChamada.mcp("buscar_cnaes", 10, true, null, "maquina-1")))
                .doesNotThrowAnyException();

        assertThatCode(() -> servico.registrarInicializacao(umaInicializacao()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("mas propaga falha na analise: quem consulta precisa saber que falhou")
    void propagaFalhaNaConsulta() {
        MetricaService servico = new MetricaService(new RepositorioQueFalha());

        assertThatThrownBy(() -> servico.resumir(FiltroMetricas.ultimas24Horas()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("ignora evento nulo em vez de estourar")
    void ignoraNulo() {
        RepositorioFake repositorio = new RepositorioFake();
        MetricaService servico = new MetricaService(repositorio);

        servico.registrarChamada(null);
        servico.registrarInicializacao(null);

        assertThat(repositorio.chamadas).isEmpty();
    }

    @Test
    @DisplayName("limita o numero de registros devolvidos")
    void limitaConsulta() {
        RepositorioFake repositorio = new RepositorioFake();
        MetricaService servico = new MetricaService(repositorio);

        servico.ultimasChamadas(FiltroMetricas.ultimas24Horas(), 99_999);

        assertThat(repositorio.ultimoLimite).isEqualTo(500);
    }

    // ------------------------------------------------------------------ fakes

    private static EventoInicializacao umaInicializacao() {
        return new EventoInicializacao(null, null, "mariposa", "0.1.0", "teste", "maquina-1",
                "gru", 3_000, 3_500, "21", "Linux", 2, 512, 13, 1359);
    }

    private static final class RepositorioFake implements MetricaRepositoryPort {
        private final List<EventoChamada> chamadas = new ArrayList<>();
        private int ultimoLimite;

        @Override public void registrar(EventoChamada evento) { chamadas.add(evento); }
        @Override public void registrar(EventoInicializacao evento) { }
        @Override public ResumoMetricas resumir(FiltroMetricas filtro) {
            return ResumoMetricas.vazio(filtro.desde(), filtro.ate());
        }
        @Override public List<EventoChamada> ultimasChamadas(FiltroMetricas filtro, int limite) {
            this.ultimoLimite = limite;
            return List.of();
        }
        @Override public List<EventoInicializacao> ultimasInicializacoes(int limite) { return List.of(); }
        @Override public long eventosDescartados() { return 0; }
    }

    /** Simula Mongo fora do ar. */
    private static final class RepositorioQueFalha implements MetricaRepositoryPort {
        @Override public void registrar(EventoChamada evento) { throw new IllegalStateException("mongo fora"); }
        @Override public void registrar(EventoInicializacao evento) { throw new IllegalStateException("mongo fora"); }
        @Override public ResumoMetricas resumir(FiltroMetricas filtro) { throw new IllegalStateException("mongo fora"); }
        @Override public List<EventoChamada> ultimasChamadas(FiltroMetricas f, int l) { throw new IllegalStateException("mongo fora"); }
        @Override public List<EventoInicializacao> ultimasInicializacoes(int l) { throw new IllegalStateException("mongo fora"); }
        @Override public long eventosDescartados() { return 0; }
    }
}
