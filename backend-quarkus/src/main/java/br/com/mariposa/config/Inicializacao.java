package br.com.mariposa.config;

import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import br.com.mariposa.domain.model.metrica.EventoInicializacao;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.lang.management.ManagementFactory;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Semeia o catalogo de CNAEs e grava a metrica de boot.
 *
 * <p>No Spring eram duas classes ({@code ApplicationRunner} +
 * {@code ApplicationReadyEvent}). No Quarkus os dois cabem em um
 * {@code StartupEvent}, na ordem em que estao escritos.
 *
 * <p>Uma diferenca importante de medicao: o Quarkus nao expoe "tempo ate o
 * contexto ficar pronto" como o Spring faz. Usamos o uptime da JVM no momento do
 * evento, que e a medida equivalente mais proxima.
 */
@ApplicationScoped
public class Inicializacao {

    private static final Logger log = Logger.getLogger(Inicializacao.class);
    private static final long MB = 1024 * 1024;

    private final SincronizarCnaesUseCase sincronizar;
    private final RegistrarMetricasUseCase registrar;
    private final ConsultarCnaeUseCase cnaes;
    private final IdentidadeInstancia identidade;
    private final boolean semearNoStartup;

    public Inicializacao(
            SincronizarCnaesUseCase sincronizar,
            RegistrarMetricasUseCase registrar,
            ConsultarCnaeUseCase cnaes,
            IdentidadeInstancia identidade,
            @ConfigProperty(name = "mariposa.cnae.seed-on-startup", defaultValue = "true") boolean semearNoStartup) {
        this.sincronizar = sincronizar;
        this.registrar = registrar;
        this.cnaes = cnaes;
        this.identidade = identidade;
        this.semearNoStartup = semearNoStartup;
    }

    void aoIniciar(@Observes StartupEvent evento) {
        semearCatalogo();
        registrarMetricaDeBoot();
    }

    private void semearCatalogo() {
        if (!semearNoStartup) {
            return;
        }
        try {
            SincronizarCnaesUseCase.Resultado resultado = sincronizar.garantirCatalogoPovoado();
            log.infof("Catalogo de CNAEs pronto: origem=%s gravados=%d total=%d",
                    resultado.origem(), resultado.gravados(), resultado.totalNoBanco());
        } catch (RuntimeException e) {
            log.errorf("Nao foi possivel povoar o catalogo de CNAEs no startup. "
                    + "Use POST /api/v1/cnaes/sincronizar depois. Causa: %s", e.getMessage());
        }
    }

    private void registrarMetricaDeBoot() {
        try {
            long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
            Runtime runtime = Runtime.getRuntime();

            EventoInicializacao metrica = new EventoInicializacao(
                    null, null,
                    identidade.aplicacao(), identidade.versao(), identidade.ambiente(),
                    identidade.id(), identidade.regiao(),
                    uptimeMs, uptimeMs,
                    System.getProperty("java.version"),
                    System.getProperty("os.name") + " " + System.getProperty("os.arch"),
                    runtime.availableProcessors(),
                    runtime.maxMemory() / MB,
                    13,
                    contarCnaes());

            registrar.registrarInicializacao(metrica);
            log.infof("Metrica de inicializacao: startup=%dms cpus=%d memoriaMax=%dMB instancia=%s",
                    metrica.tempoStartupMs(), metrica.processadores(),
                    metrica.memoriaMaximaMb(), metrica.instancia());
        } catch (RuntimeException e) {
            log.warnf("Falha ao registrar a metrica de inicializacao: %s", e.getMessage());
        }
    }

    private long contarCnaes() {
        try {
            return cnaes.total();
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
