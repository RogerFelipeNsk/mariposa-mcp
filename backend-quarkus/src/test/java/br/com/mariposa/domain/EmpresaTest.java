package br.com.mariposa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import br.com.mariposa.domain.model.vo.Cep;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Cpf;
import br.com.mariposa.domain.model.vo.Telefone;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;

/**
 * Testes do agregado. Repare que nao ha Spring, Mongo nem mock aqui -- o dominio
 * e Java puro, entao os testes tambem sao.
 */
@DisplayName("Empresa (agregado)")
class EmpresaTest {

    @Test
    @DisplayName("cria uma empresa valida com os dados minimos")
    void criaValida() {
        Empresa empresa = umaEmpresa().build();

        assertThat(empresa.status()).isEqualTo(StatusEmpresa.ATIVA);
        assertThat(empresa.atividadePrincipal().codigo()).isEqualTo("6202300");
        assertThat(empresa.representantePrincipal().nomeCompleto()).isEqualTo("Pessoa de Teste");
        assertThat(empresa.id()).isNotNull();
        assertThat(empresa.criadoEm()).isNotNull();
    }

    @Nested
    @DisplayName("invariantes")
    class Invariantes {

        @Test
        @DisplayName("exige pelo menos um representante legal")
        void exigeRepresentante() {
            assertThatThrownBy(() -> umaEmpresa().representantes(List.of()).build())
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("pelo menos um representante");
        }

        @Test
        @DisplayName("exige exatamente uma atividade principal")
        void exigeUmaAtividadePrincipal() {
            assertThatThrownBy(() -> umaEmpresa()
                    .atividades(List.of(
                            AtividadeEconomica.principal("6202300", "Software"),
                            AtividadeEconomica.principal("6204000", "Consultoria")))
                    .build())
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("exatamente uma atividade principal");
        }

        @Test
        @DisplayName("recusa razao social em branco")
        void exigeRazaoSocial() {
            assertThatThrownBy(() -> umaEmpresa().razaoSocial("  ").build())
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("Razao social");
        }

        @Test
        @DisplayName("recusa dois representantes com o mesmo CPF")
        void recusaCpfDuplicado() {
            Representante r = umRepresentante("Pessoa de Teste", "12345678909", true);
            Representante duplicado = umRepresentante("Outra Pessoa de Teste", "12345678909", false);
            assertThatThrownBy(() -> umaEmpresa().representantes(List.of(r, duplicado)).build())
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("duplicados");
        }

        @Test
        @DisplayName("recusa mais de um representante marcado como principal")
        void recusaDoisPrincipais() {
            Representante a = umRepresentante("Pessoa de Teste", "12345678909", true);
            Representante b = umRepresentante("Pessoa Secundaria de Teste", "98765432100", true);
            assertThatThrownBy(() -> umaEmpresa().representantes(List.of(a, b)).build())
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("Apenas um representante");
        }
    }

    @Nested
    @DisplayName("comportamento")
    class Comportamento {

        @Test
        @DisplayName("desativar e ativar sao idempotentes")
        void ativarDesativar() {
            Empresa empresa = umaEmpresa().build();

            empresa.desativar();
            assertThat(empresa.status()).isEqualTo(StatusEmpresa.INATIVA);

            empresa.desativar(); // nao explode
            assertThat(empresa.status()).isEqualTo(StatusEmpresa.INATIVA);

            empresa.ativar();
            assertThat(empresa.status()).isEqualTo(StatusEmpresa.ATIVA);
        }

        @Test
        @DisplayName("nao deixa remover o ultimo representante")
        void naoRemoveUltimoRepresentante() {
            Empresa empresa = umaEmpresa().build();
            assertThatThrownBy(() -> empresa.removerRepresentante(Cpf.de("12345678909")))
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("pelo menos um representante");
        }

        @Test
        @DisplayName("recusa representante com CPF ja cadastrado")
        void recusaRepresentanteRepetido() {
            Empresa empresa = umaEmpresa().build();
            Representante repetido = umRepresentante("Outra Pessoa de Teste", "12345678909", false);
            assertThatThrownBy(() -> empresa.adicionarRepresentante(repetido))
                    .isInstanceOf(ValidacaoException.class)
                    .hasMessageContaining("ja esta cadastrado");
        }

        @Test
        @DisplayName("mantem a atividade principal no inicio da lista")
        void ordenaAtividades() {
            Empresa empresa = umaEmpresa()
                    .atividades(List.of(
                            AtividadeEconomica.secundaria("6204000", "Consultoria"),
                            AtividadeEconomica.principal("6202300", "Software")))
                    .build();

            assertThat(empresa.atividades().getFirst().principal()).isTrue();
            assertThat(empresa.atividadesSecundarias()).hasSize(1);
        }

        @Test
        @DisplayName("adiciona representante e mantem o principal")
        void adicionaRepresentante() {
            Empresa empresa = umaEmpresa().build();
            empresa.adicionarRepresentante(umRepresentante("Pessoa Secundaria de Teste", "98765432100", false));

            assertThat(empresa.representantes()).hasSize(2);
            assertThat(empresa.representantePrincipal().nomeCompleto()).isEqualTo("Pessoa de Teste");
        }
    }

    // ------------------------------------------------------------------ fixtures

    private static Empresa.Builder umaEmpresa() {
        // Dados sintéticos: não correspondem a pessoas ou empresas reais.
        return Empresa.builder()
                .cnpj(Cnpj.de("12345678000195"))
                .razaoSocial("EMPRESA EXEMPLO LTDA")
                .nomeFantasia("EMPRESA EXEMPLO")
                .endereco(umEndereco())
                .atividades(List.of(AtividadeEconomica.principal("6202300", "Software")))
                .representantes(List.of(umRepresentante("Pessoa de Teste", "12345678909", true)));
    }

    private static Endereco umEndereco() {
        return new Endereco("RUA", "Endereco de Teste", "100", null, "Centro de Teste",
                Cep.de("00000000"), "Cidade Exemplo", "SP", "0000000");
    }

    private static Representante umRepresentante(String nome, String cpf, boolean principal) {
        return new Representante(nome, Cpf.de(cpf), Telefone.de("11000000000"), null, "Socio", principal);
    }
}
