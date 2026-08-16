package br.com.mariposa.application.service;

import br.com.mariposa.application.port.in.AlterarStatusEmpresaUseCase;
import br.com.mariposa.application.port.in.AtualizarEmpresaUseCase;
import br.com.mariposa.application.port.in.BuscarEmpresaUseCase;
import br.com.mariposa.application.port.in.CadastrarEmpresaUseCase;
import br.com.mariposa.application.port.in.ListarEmpresasUseCase;
import br.com.mariposa.application.port.in.ObterResumoEmpresasUseCase;
import br.com.mariposa.application.port.in.RemoverEmpresaUseCase;
import br.com.mariposa.application.port.in.command.AtualizarEmpresaCommand;
import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.application.port.out.EmpresaRepositoryPort;
import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.exception.CnaeNaoEncontradoException;
import br.com.mariposa.domain.exception.EmpresaJaCadastradaException;
import br.com.mariposa.domain.exception.EmpresaNaoEncontradaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.EmpresaId;
import br.com.mariposa.domain.model.empresa.PorteEmpresa;
import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.empresa.SituacaoCadastral;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Email;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Servico de aplicacao do agregado Empresa.
 *
 * <p>Implementa varias portas de entrada de uma vez porque todas operam sobre o
 * mesmo agregado -- separar em sete classes de tres linhas so criaria ruido.
 * As <i>interfaces</i> continuam segregadas, entao um adapter pode depender
 * apenas de {@code ListarEmpresasUseCase} sem enxergar o resto.
 *
 * <p>Repare que nao ha nenhuma anotacao do Spring aqui: esta classe e Java puro,
 * instanciada explicitamente em {@code config.ContainerDeCasosDeUso}.
 */
public class EmpresaService
        implements CadastrarEmpresaUseCase,
                   AtualizarEmpresaUseCase,
                   AlterarStatusEmpresaUseCase,
                   RemoverEmpresaUseCase,
                   BuscarEmpresaUseCase,
                   ListarEmpresasUseCase,
                   ObterResumoEmpresasUseCase {

    private final EmpresaRepositoryPort empresas;
    private final CnaeRepositoryPort cnaes;

    public EmpresaService(EmpresaRepositoryPort empresas, CnaeRepositoryPort cnaes) {
        this.empresas = Objects.requireNonNull(empresas);
        this.cnaes = Objects.requireNonNull(cnaes);
    }

    // ---------------------------------------------------------------- comandos

    @Override
    public Empresa executar(CadastrarEmpresaCommand comando) {
        Cnpj cnpj = Cnpj.de(comando.cnpj());
        if (empresas.existePorCnpj(cnpj)) {
            throw new EmpresaJaCadastradaException(cnpj);
        }

        Empresa empresa = Empresa.builder()
                .id(EmpresaId.novo())
                .cnpj(cnpj)
                .razaoSocial(comando.razaoSocial())
                .nomeFantasia(comando.nomeFantasia())
                .situacaoCadastral(SituacaoCadastral.de(comando.situacaoCadastral()))
                .dataSituacaoCadastral(comando.dataSituacaoCadastral())
                .naturezaJuridica(comando.naturezaJuridica())
                .porte(PorteEmpresa.de(comando.porte()))
                .capitalSocial(comando.capitalSocial())
                .dataInicioAtividade(comando.dataInicioAtividade())
                .email(Email.opcional(comando.email()).orElse(null))
                .endereco(exigirEndereco(comando.endereco()))
                .atividades(resolverAtividades(comando.cnaePrincipal(), comando.cnaesSecundarios()))
                .representantes(converterRepresentantes(comando.representantes()))
                .observacoes(comando.observacoes())
                .build();

        return empresas.salvar(empresa);
    }

    @Override
    public Empresa executar(String empresaId, AtualizarEmpresaCommand comando) {
        Empresa empresa = porId(empresaId);

        empresa.atualizarDadosCadastrais(
                comando.razaoSocial(),
                comando.nomeFantasia(),
                SituacaoCadastral.de(comando.situacaoCadastral()),
                comando.dataSituacaoCadastral(),
                comando.naturezaJuridica(),
                PorteEmpresa.de(comando.porte()),
                comando.capitalSocial(),
                comando.dataInicioAtividade(),
                Email.opcional(comando.email()).orElse(null),
                comando.observacoes());

        if (comando.endereco() != null) {
            empresa.alterarEndereco(comando.endereco().paraDominio());
        }
        if (comando.cnaePrincipal() != null && !comando.cnaePrincipal().isBlank()) {
            empresa.substituirAtividades(
                    resolverAtividades(comando.cnaePrincipal(), comando.cnaesSecundarios()));
        }
        if (!comando.representantes().isEmpty()) {
            empresa.substituirRepresentantes(converterRepresentantes(comando.representantes()));
        }

        return empresas.salvar(empresa);
    }

    @Override
    public Empresa ativar(String empresaId) {
        Empresa empresa = porId(empresaId);
        empresa.ativar();
        return empresas.salvar(empresa);
    }

    @Override
    public Empresa desativar(String empresaId) {
        Empresa empresa = porId(empresaId);
        empresa.desativar();
        return empresas.salvar(empresa);
    }

    @Override
    public void executar(String empresaId) {
        Empresa empresa = porId(empresaId);
        empresas.remover(empresa.id());
    }

    // ---------------------------------------------------------------- consultas

    @Override
    public Empresa porId(String empresaId) {
        if (empresaId == null || empresaId.isBlank()) {
            throw new ValidacaoException("Informe o id da empresa");
        }
        return empresas.porId(EmpresaId.de(empresaId))
                .orElseThrow(() -> new EmpresaNaoEncontradaException(empresaId));
    }

    @Override
    public Empresa porCnpj(String cnpj) {
        return buscarPorCnpj(cnpj)
                .orElseThrow(() -> new EmpresaNaoEncontradaException(cnpj));
    }

    @Override
    public Optional<Empresa> buscarPorCnpj(String cnpj) {
        return empresas.porCnpj(Cnpj.de(cnpj));
    }

    @Override
    public PaginaEmpresas executar(FiltroEmpresas filtro) {
        return empresas.listar(filtro == null ? FiltroEmpresas.padrao() : filtro);
    }

    @Override
    public ResumoEmpresas executar() {
        return empresas.resumo();
    }

    // ------------------------------------------------------------------ apoio

    /**
     * Traduz codigos CNAE em atividades completas lendo o <b>catalogo local</b>.
     * Se um codigo nao existir, o cadastro falha cedo com uma mensagem clara em
     * vez de gravar uma atividade sem descricao.
     */
    private List<AtividadeEconomica> resolverAtividades(String principal, List<String> secundarios) {
        if (principal == null || principal.isBlank()) {
            throw new ValidacaoException("Informe o CNAE principal da empresa");
        }
        String codigoPrincipal = AtividadeEconomica.normalizarCodigo(principal);

        // LinkedHashSet: remove duplicatas mantendo a ordem informada pelo usuario.
        Set<String> codigosSecundarios = new LinkedHashSet<>();
        for (String codigo : secundarios) {
            if (codigo == null || codigo.isBlank()) {
                continue;
            }
            String normalizado = AtividadeEconomica.normalizarCodigo(codigo);
            if (!normalizado.equals(codigoPrincipal)) {
                codigosSecundarios.add(normalizado);
            }
        }

        Cnae cnaePrincipal = cnaes.porCodigo(codigoPrincipal)
                .orElseThrow(() -> new CnaeNaoEncontradoException(codigoPrincipal));

        List<AtividadeEconomica> atividades = new ArrayList<>();
        atividades.add(cnaePrincipal.comoPrincipal());

        if (!codigosSecundarios.isEmpty()) {
            List<Cnae> encontrados = cnaes.porCodigos(codigosSecundarios);
            Set<String> encontradosPorCodigo = new LinkedHashSet<>();
            encontrados.forEach(c -> encontradosPorCodigo.add(c.codigo()));

            List<String> ausentes = codigosSecundarios.stream()
                    .filter(c -> !encontradosPorCodigo.contains(c))
                    .toList();
            if (!ausentes.isEmpty()) {
                throw new CnaeNaoEncontradoException(String.join(", ", ausentes));
            }
            encontrados.forEach(c -> atividades.add(c.comoSecundaria()));
        }

        return atividades;
    }

    private List<Representante> converterRepresentantes(List<RepresentanteCommand> comandos) {
        if (comandos.isEmpty()) {
            throw new ValidacaoException("Informe pelo menos um representante legal");
        }
        List<Representante> representantes = new ArrayList<>(
                comandos.stream().map(RepresentanteCommand::paraDominio).toList());

        // Conveniencia: se ninguem foi marcado como principal, o primeiro assume.
        boolean temPrincipal = representantes.stream().anyMatch(Representante::principal);
        if (!temPrincipal) {
            representantes.set(0, representantes.getFirst().comoPrincipal());
        }
        return List.copyOf(representantes);
    }

    private static br.com.mariposa.domain.model.empresa.Endereco exigirEndereco(
            br.com.mariposa.application.port.in.command.EnderecoCommand endereco) {
        if (endereco == null) {
            throw new ValidacaoException("Endereco e obrigatorio");
        }
        return endereco.paraDominio();
    }
}
