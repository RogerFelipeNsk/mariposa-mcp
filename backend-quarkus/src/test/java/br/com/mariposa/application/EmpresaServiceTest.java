package br.com.mariposa.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.in.command.EnderecoCommand;
import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import br.com.mariposa.application.service.EmpresaService;
import br.com.mariposa.domain.exception.CnaeNaoEncontradoException;
import br.com.mariposa.domain.exception.EmpresaJaCadastradaException;
import br.com.mariposa.domain.exception.EmpresaNaoEncontradaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EmpresaService (caso de uso)")
class EmpresaServiceTest {

    private EmpresaService servico;

    @BeforeEach
    void preparar() {
        servico = new EmpresaService(
                new RepositorioEmMemoria.Empresas(),
                new RepositorioEmMemoria.Cnaes(
                        Cnae.de("6202300", "Desenvolvimento e licenciamento de programas customizaveis"),
                        Cnae.de("6204000", "Consultoria em tecnologia da informacao")));
    }

    @Test
    @DisplayName("cadastra resolvendo a descricao do CNAE no catalogo local")
    void cadastraResolvendoCnae() {
        Empresa empresa = servico.executar(umComando());

        assertThat(empresa.atividadePrincipal().descricao())
                .isEqualTo("Desenvolvimento e licenciamento de programas customizaveis");
        assertThat(empresa.atividadesSecundarias()).hasSize(1);
        assertThat(empresa.status()).isEqualTo(StatusEmpresa.ATIVA);
    }

    @Test
    @DisplayName("recusa CNPJ ja cadastrado")
    void recusaDuplicado() {
        servico.executar(umComando());
        assertThatThrownBy(() -> servico.executar(umComando()))
                .isInstanceOf(EmpresaJaCadastradaException.class);
    }

    @Test
    @DisplayName("recusa CNAE fora do catalogo local, em vez de gravar sem descricao")
    void recusaCnaeDesconhecido() {
        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                "12345678000195", "EMPRESA EXEMPLO LTDA", null, "ATIVA", null, null, "ME",
                BigDecimal.TEN, LocalDate.of(2023, 12, 22), null,
                umEndereco(), "9999999", List.of(), List.of(umRepresentante(true)), null);

        assertThatThrownBy(() -> servico.executar(comando))
                .isInstanceOf(CnaeNaoEncontradoException.class)
                .hasMessageContaining("9999999");
    }

    @Test
    @DisplayName("promove o primeiro representante a principal quando nenhum foi marcado")
    void promovePrimeiroRepresentante() {
        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                "12345678000195", "EMPRESA EXEMPLO LTDA", null, "ATIVA", null, null, "ME",
                BigDecimal.TEN, null, null, umEndereco(), "6202300", List.of(),
                List.of(umRepresentante(false)), null);

        Empresa empresa = servico.executar(comando);
        assertThat(empresa.representantePrincipal().principal()).isTrue();
    }

    @Test
    @DisplayName("ignora CNAE secundario repetido do principal")
    void ignoraSecundarioRepetido() {
        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                "12345678000195", "EMPRESA EXEMPLO LTDA", null, "ATIVA", null, null, "ME",
                BigDecimal.TEN, null, null, umEndereco(), "6202300",
                List.of("6202300", "6204000"), List.of(umRepresentante(true)), null);

        Empresa empresa = servico.executar(comando);
        assertThat(empresa.atividades()).hasSize(2);
    }

    @Test
    @DisplayName("desativa e reativa preservando o registro")
    void desativaEReativa() {
        Empresa empresa = servico.executar(umComando());

        assertThat(servico.desativar(empresa.id().valor()).status()).isEqualTo(StatusEmpresa.INATIVA);
        assertThat(servico.ativar(empresa.id().valor()).status()).isEqualTo(StatusEmpresa.ATIVA);
        assertThat(servico.porId(empresa.id().valor())).isNotNull();
    }

    @Test
    @DisplayName("remove definitivamente")
    void remove() {
        Empresa empresa = servico.executar(umComando());
        servico.executar(empresa.id().valor());

        assertThatThrownBy(() -> servico.porId(empresa.id().valor()))
                .isInstanceOf(EmpresaNaoEncontradaException.class);
    }

    @Test
    @DisplayName("exige o CNAE principal")
    void exigeCnaePrincipal() {
        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                "12345678000195", "EMPRESA EXEMPLO LTDA", null, "ATIVA", null, null, "ME",
                BigDecimal.TEN, null, null, umEndereco(), null, List.of(),
                List.of(umRepresentante(true)), null);

        assertThatThrownBy(() -> servico.executar(comando))
                .isInstanceOf(ValidacaoException.class)
                .hasMessageContaining("CNAE principal");
    }

    // ------------------------------------------------------------------ fixtures

    private static CadastrarEmpresaCommand umComando() {
        // Dados sintéticos: não correspondem a pessoas ou empresas reais.
        return new CadastrarEmpresaCommand(
                "12.345.678/0001-95",
                "EMPRESA EXEMPLO LTDA",
                "EMPRESA EXEMPLO",
                "ATIVA",
                LocalDate.of(2023, 12, 22),
                "Sociedade Empresaria Limitada",
                "ME",
                new BigDecimal("20000.00"),
                LocalDate.of(2023, 12, 22),
                "contato@empresa-exemplo.test",
                umEndereco(),
                "6202300",
                List.of("6204000"),
                List.of(umRepresentante(true)),
                null);
    }

    private static EnderecoCommand umEndereco() {
        return new EnderecoCommand("RUA", "Endereco de Teste", "100", null, "Centro de Teste",
                "00000-000", "Cidade Exemplo", "SP", "0000000");
    }

    private static RepresentanteCommand umRepresentante(boolean principal) {
        return new RepresentanteCommand("Pessoa de Teste", "123.456.789-09",
                "(11) 00000-0000", "pessoa.teste@example.test", "Socio-Administrador", principal);
    }
}
