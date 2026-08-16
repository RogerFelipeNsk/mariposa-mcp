package br.com.mariposa.config;

import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import java.lang.management.ManagementFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Grava um retrato do boot quando a aplicacao fica pronta.
 *
 * <p>Escuta {@code ApplicationReadyEvent} -- o ultimo evento do ciclo de vida,
 * disparado depois que todos os {@code ApplicationRunner} terminaram. Isso
 * importa: e o que garante que o catalogo de CNAEs ja foi replicado quando
 * medimos o tempo, entao o numero inclui a semeadura.
 *
 * <p>{@code @Order} baixo garante que ele rode depois do {@link CnaeSeedRunner}.
 */
@Component
@Order(Integer.MAX_VALUE)
public class MetricaInicializacaoRunner {

    private static final Logger log = LoggerFactory.getLogger(MetricaInicializacaoRunner.class);
    private static final long MB = 1024 * 1024;

    private final RegistrarMetricasUseCase registrar;
    private final ConsultarCnaeUseCase cnaes;
    private final ToolCallbackProvider ferramentasMcp;
    private final IdentidadeInstancia identidade;

    public MetricaInicializacaoRunner(
            RegistrarMetricasUseCase registrar,
            ConsultarCnaeUseCase cnaes,
            ToolCallbackProvider ferramentasMcp,
            IdentidadeInstancia identidade) {
        this.registrar = registrar;
        this.cnaes = cnaes;
        this.ferramentasMcp = ferramentasMcp;
        this.identidade = identidade;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void aoFicarPronto(ApplicationReadyEvent evento) {
        try {
            long startupMs = evento.getTimeTaken() == null ? 0 : evento.getTimeTaken().toMillis();
            long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
            Runtime runtime = Runtime.getRuntime();

            EventoInicializacao metrica = new EventoInicializacao(
                    null,
                    null,
                    identidade.aplicacao(),
                    identidade.versao(),
                    identidade.ambiente(),
                    identidade.id(),
                    identidade.regiao(),
                    startupMs,
                    uptimeMs,
                    System.getProperty("java.version"),
                    System.getProperty("os.name") + " " + System.getProperty("os.arch"),
                    runtime.availableProcessors(),
                    runtime.maxMemory() / MB,
                    ferramentasMcp.getToolCallbacks().length,
                    contarCnaes());

            registrar.registrarInicializacao(metrica);

            log.info("Metrica de inicializacao: startup={}ms jvm={}ms (antes do Spring={}ms) "
                            + "cpus={} memoriaMax={}MB ferramentasMcp={} instancia={}",
                    metrica.tempoStartupMs(), metrica.tempoJvmMs(), metrica.tempoAntesDoSpringMs(),
                    metrica.processadores(), metrica.memoriaMaximaMb(),
                    metrica.ferramentasMcp(), metrica.instancia());

        } catch (RuntimeException e) {
            log.warn("Falha ao registrar a metrica de inicializacao: {}", e.getMessage());
        }
    }

    /** O catalogo pode estar indisponivel num boot com Mongo fora; nao vale falhar por isso. */
    private long contarCnaes() {
        try {
            return cnaes.total();
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
