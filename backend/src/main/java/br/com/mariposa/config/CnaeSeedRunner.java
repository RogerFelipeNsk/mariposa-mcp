package br.com.mariposa.config;

import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * No primeiro boot em um banco vazio, replica o catalogo de CNAEs a partir do
 * snapshot local.
 *
 * <p>Deliberadamente idempotente e silencioso: se a colecao ja tem dados, nao faz
 * nada. E deliberadamente tolerante a falha -- um catalogo ausente nao pode
 * impedir a aplicacao de subir.
 */
@Component
@ConditionalOnProperty(name = "mariposa.cnae.seed-on-startup", havingValue = "true", matchIfMissing = true)
public class CnaeSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CnaeSeedRunner.class);

    private final SincronizarCnaesUseCase sincronizar;

    public CnaeSeedRunner(SincronizarCnaesUseCase sincronizar) {
        this.sincronizar = sincronizar;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            SincronizarCnaesUseCase.Resultado resultado = sincronizar.garantirCatalogoPovoado();
            log.info("Catalogo de CNAEs pronto: origem={} gravados={} total={}",
                    resultado.origem(), resultado.gravados(), resultado.totalNoBanco());
        } catch (RuntimeException e) {
            log.error("Nao foi possivel povoar o catalogo de CNAEs no startup. "
                    + "Use POST /api/v1/cnaes/sincronizar depois. Causa: {}", e.getMessage());
        }
    }
}
