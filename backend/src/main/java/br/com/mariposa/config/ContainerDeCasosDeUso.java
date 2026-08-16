package br.com.mariposa.config;

import br.com.mariposa.application.port.out.CatalogoCnaeExternoPort;
import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.application.port.out.ConsultaCnpjPort;
import br.com.mariposa.application.port.out.EmpresaRepositoryPort;
import br.com.mariposa.application.port.out.MetricaRepositoryPort;
import br.com.mariposa.application.port.out.SnapshotCnaePort;
import br.com.mariposa.application.service.CnaeService;
import br.com.mariposa.application.service.ConsultaCnpjService;
import br.com.mariposa.application.service.EmpresaService;
import br.com.mariposa.application.service.MetricaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * O container de injecao de dependencia da aplicacao.
 *
 * <p>Esta e a peca que amarra a arquitetura hexagonal: as classes de
 * {@code application.service} sao <b>Java puro</b>, sem {@code @Service} nem
 * {@code @Autowired}. Quem as instancia e liga aos adapters e este arquivo.
 *
 * <p>Por que fazer assim, em vez de anotar tudo?
 * <ul>
 *   <li>o nucleo nao depende do Spring -- da para testa-lo com {@code new} e fakes,
 *       sem subir contexto;</li>
 *   <li>a fiacao do sistema fica visivel num lugar so, em vez de espalhada por
 *       anotacoes;</li>
 *   <li>trocar um adapter (Mongo por Postgres, Open CNPJ por outra fonte) e mudar
 *       um argumento aqui.</li>
 * </ul>
 *
 * <p>Os adapters, esses sim, continuam anotados ({@code @Repository},
 * {@code @Component}) -- eles ja pertencem ao mundo do framework.
 */
@Configuration
public class ContainerDeCasosDeUso {

    /**
     * Um unico bean atende as sete portas de entrada de Empresa: o Spring resolve
     * cada ponto de injecao pela interface que o adapter pediu.
     */
    @Bean
    public EmpresaService empresaService(
            EmpresaRepositoryPort empresaRepository,
            CnaeRepositoryPort cnaeRepository) {
        return new EmpresaService(empresaRepository, cnaeRepository);
    }

    @Bean
    public CnaeService cnaeService(
            CnaeRepositoryPort cnaeRepository,
            CatalogoCnaeExternoPort catalogoExterno,
            SnapshotCnaePort snapshot) {
        return new CnaeService(cnaeRepository, catalogoExterno, snapshot);
    }

    /** Atende as duas portas de metricas: coleta e analise. */
    @Bean
    public MetricaService metricaService(MetricaRepositoryPort metricaRepository) {
        return new MetricaService(metricaRepository);
    }

    @Bean
    public ConsultaCnpjService consultaCnpjService(
            ConsultaCnpjPort consultaCnpj,
            EmpresaRepositoryPort empresaRepository,
            CnaeRepositoryPort cnaeRepository) {
        return new ConsultaCnpjService(consultaCnpj, empresaRepository, cnaeRepository);
    }
}
