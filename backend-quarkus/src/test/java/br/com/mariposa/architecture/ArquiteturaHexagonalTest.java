package br.com.mariposa.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures;

/**
 * Estes testes sao a <b>trava</b> da arquitetura.
 *
 * <p>Sem eles, a primeira anotacao {@code @Autowired} no dominio ou o primeiro
 * import de {@code EmpresaDocument} dentro do servico passariam despercebidos e a
 * arquitetura hexagonal viraria so um diagrama no README. Aqui ela e verificada
 * a cada build.
 */
@AnalyzeClasses(
        packages = "br.com.mariposa",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaHexagonalTest {

    @ArchTest
    static final ArchRule as_camadas_respeitam_a_direcao_das_dependencias =
            Architectures.layeredArchitecture()
                    .consideringOnlyDependenciesInLayers()
                    .layer("Dominio").definedBy("br.com.mariposa.domain..")
                    .layer("Aplicacao").definedBy("br.com.mariposa.application..")
                    .layer("Adapters").definedBy("br.com.mariposa.adapter..")
                    .layer("Configuracao").definedBy("br.com.mariposa.config..")

                    .whereLayer("Adapters").mayOnlyBeAccessedByLayers("Configuracao")
                    .whereLayer("Aplicacao").mayOnlyBeAccessedByLayers("Adapters", "Configuracao")
                    .whereLayer("Dominio").mayOnlyBeAccessedByLayers("Aplicacao", "Adapters", "Configuracao");

    @ArchTest
    static final ArchRule o_dominio_nao_conhece_o_framework =
            noClasses().that().resideInAPackage("br.com.mariposa.domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..",
                            "io.quarkus..",
                            "jakarta..",
                            "com.fasterxml.jackson..",
                            "org.eclipse.microprofile..")
                    .because("o nucleo do negocio deve ser Java puro, testavel sem subir framework");

    @ArchTest
    static final ArchRule o_dominio_nao_conhece_a_aplicacao_nem_os_adapters =
            noClasses().that().resideInAPackage("br.com.mariposa.domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "br.com.mariposa.application..",
                            "br.com.mariposa.adapter..",
                            "br.com.mariposa.config..")
                    .because("a dependencia sempre aponta para dentro, nunca para fora");

    @ArchTest
    static final ArchRule a_aplicacao_nao_conhece_os_adapters =
            noClasses().that().resideInAPackage("br.com.mariposa.application..")
                    .should().dependOnClassesThat().resideInAnyPackage("br.com.mariposa.adapter..")
                    .because("os casos de uso falam com portas, nunca com implementacoes concretas");

    @ArchTest
    static final ArchRule os_servicos_de_aplicacao_nao_usam_anotacoes_de_framework =
            noClasses().that().resideInAPackage("br.com.mariposa.application.service..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..", "io.quarkus..", "jakarta.enterprise..")
                    .because("quem instancia os servicos e o ContainerDeCasosDeUso, nao a descoberta do container");

    @ArchTest
    static final ArchRule os_adapters_de_entrada_nao_falam_com_os_de_saida =
            noClasses().that().resideInAPackage("br.com.mariposa.adapter.in..")
                    .should().dependOnClassesThat().resideInAPackage("br.com.mariposa.adapter.out..")
                    .because("um controller nunca deve pular a camada de aplicacao e ir direto ao banco");

    @ArchTest
    static final ArchRule as_portas_sao_interfaces =
            classes().that().resideInAnyPackage(
                            "br.com.mariposa.application.port.in",
                            "br.com.mariposa.application.port.out")
                    .and().areNotRecords()
                    .and().areNotNestedClasses()
                    .should().beInterfaces()
                    .because("porta e contrato; implementacao e adapter");

    @ArchTest
    static final ArchRule o_driver_do_mongo_fica_no_adapter_de_persistencia =
            noClasses().that().resideOutsideOfPackage("br.com.mariposa.adapter.out.persistence..")
                    .should().dependOnClassesThat().resideInAnyPackage("com.mongodb..", "org.bson..")
                    .because("o modelo de persistencia nao pode vazar para fora do seu adapter");
}
