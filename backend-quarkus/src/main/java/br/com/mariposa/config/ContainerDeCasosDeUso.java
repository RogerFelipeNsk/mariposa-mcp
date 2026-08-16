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
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * O container de injecao de dependencia -- versao CDI.
 *
 * <p>Mesma ideia da versao Spring: os servicos de aplicacao sao <b>Java puro</b>,
 * sem anotacao nenhuma, e sao instanciados a mao aqui. So muda o vocabulario:
 * {@code @Bean} vira {@code @Produces}, {@code @Configuration} vira
 * {@code @ApplicationScoped}.
 *
 * <p>Que os mesmos servicos funcionem sob dois containers sem uma linha alterada
 * e a prova pratica de que valeu manter o framework fora do nucleo.
 */
@ApplicationScoped
public class ContainerDeCasosDeUso {

    /**
     * Um unico bean atende as sete portas de entrada de Empresa.
     *
     * <p>Igual ao Spring: o CDI registra o bean sob <b>todos</b> os tipos que a
     * classe retornada implementa, entao {@code EmpresaService} satisfaz de uma
     * vez {@code CadastrarEmpresaUseCase}, {@code ListarEmpresasUseCase} e as
     * demais. Nao e preciso um produtor por porta.
     */
    @Produces
    @ApplicationScoped
    public EmpresaService empresaService(
            EmpresaRepositoryPort empresaRepository,
            CnaeRepositoryPort cnaeRepository) {
        return new EmpresaService(empresaRepository, cnaeRepository);
    }

    @Produces
    @ApplicationScoped
    public CnaeService cnaeService(
            CnaeRepositoryPort cnaeRepository,
            CatalogoCnaeExternoPort catalogoExterno,
            SnapshotCnaePort snapshot) {
        return new CnaeService(cnaeRepository, catalogoExterno, snapshot);
    }

    @Produces
    @ApplicationScoped
    public ConsultaCnpjService consultaCnpjService(
            ConsultaCnpjPort consultaCnpj,
            EmpresaRepositoryPort empresaRepository,
            CnaeRepositoryPort cnaeRepository) {
        return new ConsultaCnpjService(consultaCnpj, empresaRepository, cnaeRepository);
    }

    @Produces
    @ApplicationScoped
    public MetricaService metricaService(MetricaRepositoryPort metricaRepository) {
        return new MetricaService(metricaRepository);
    }
}
