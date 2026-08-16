package br.com.mariposa.application.service;

import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.in.command.EnderecoCommand;
import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.application.port.out.ConsultaCnpjPort;
import br.com.mariposa.application.port.out.DadosEmpresaReceita;
import br.com.mariposa.application.port.out.EmpresaRepositoryPort;
import br.com.mariposa.domain.exception.CnpjNaoEncontradoException;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.vo.Cnpj;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Consulta um CNPJ na Receita e monta um <b>rascunho</b> de cadastro.
 *
 * <p>Esse e o fluxo "digitei o CNPJ e o formulario se preencheu sozinho". O que a
 * Receita nao entrega -- CPF e telefone pessoal do representante -- volta como
 * pendencia explicita, para o usuario (ou a IA, via MCP) completar.
 */
public class ConsultaCnpjService implements ConsultarCnpjUseCase {

    private final ConsultaCnpjPort consultaCnpj;
    private final EmpresaRepositoryPort empresas;
    private final CnaeRepositoryPort cnaes;

    public ConsultaCnpjService(
            ConsultaCnpjPort consultaCnpj,
            EmpresaRepositoryPort empresas,
            CnaeRepositoryPort cnaes) {
        this.consultaCnpj = Objects.requireNonNull(consultaCnpj);
        this.empresas = Objects.requireNonNull(empresas);
        this.cnaes = Objects.requireNonNull(cnaes);
    }

    @Override
    public DadosEmpresaReceita consultar(String cnpj) {
        Cnpj documento = Cnpj.de(cnpj);
        return consultaCnpj.consultar(documento)
                .orElseThrow(() -> new CnpjNaoEncontradoException(documento));
    }

    @Override
    public RascunhoCadastro rascunhar(String cnpj) {
        DadosEmpresaReceita dados = consultar(cnpj);
        boolean jaCadastrada = empresas.existePorCnpj(dados.cnpj());
        List<String> pendencias = new ArrayList<>();

        CadastrarEmpresaCommand comando = new CadastrarEmpresaCommand(
                dados.cnpj().valor(),
                dados.razaoSocial(),
                dados.nomeFantasia(),
                dados.situacaoCadastral().name(),
                dados.dataSituacaoCadastral(),
                dados.naturezaJuridica(),
                dados.porte().name(),
                dados.capitalSocial(),
                dados.dataInicioAtividade(),
                dados.email(),
                converterEndereco(dados.endereco()),
                codigoPrincipal(dados, pendencias),
                codigosSecundarios(dados),
                representantesSugeridos(dados, pendencias),
                null);

        if (jaCadastrada) {
            pendencias.add("Este CNPJ ja esta cadastrado na plataforma -- use a edicao em vez do cadastro.");
        }
        conferirCatalogoCnae(comando, pendencias);

        return new RascunhoCadastro(dados, comando, jaCadastrada, List.copyOf(pendencias));
    }

    // ------------------------------------------------------------------ apoio

    private static EnderecoCommand converterEndereco(Endereco endereco) {
        if (endereco == null) {
            return null;
        }
        return new EnderecoCommand(
                endereco.tipoLogradouro(),
                endereco.logradouro(),
                endereco.numero(),
                endereco.complemento(),
                endereco.bairro(),
                endereco.cep().valor(),
                endereco.municipio(),
                endereco.uf(),
                endereco.codigoMunicipio());
    }

    private static String codigoPrincipal(DadosEmpresaReceita dados, List<String> pendencias) {
        return dados.atividadePrincipal()
                .map(AtividadeEconomica::codigo)
                .orElseGet(() -> {
                    pendencias.add("A Receita nao informou o CNAE principal -- selecione um manualmente.");
                    return null;
                });
    }

    private static List<String> codigosSecundarios(DadosEmpresaReceita dados) {
        return dados.atividades().stream()
                .filter(a -> !a.principal())
                .map(AtividadeEconomica::codigo)
                .toList();
    }

    /**
     * O QSA traz o nome do socio, mas com o CPF mascarado ("***763352**") e sem
     * telefone. Entao sugerimos o primeiro socio como representante e sinalizamos
     * o que falta.
     */
    private static List<RepresentanteCommand> representantesSugeridos(
            DadosEmpresaReceita dados, List<String> pendencias) {

        String telefoneDaEmpresa = dados.telefonePrincipal()
                .map(t -> t.ddd() + t.numero())
                .orElse(null);

        if (dados.socios().isEmpty()) {
            pendencias.add("Nenhum socio no quadro societario: informe nome, CPF e telefone do representante.");
            return List.of();
        }

        DadosEmpresaReceita.SocioReceita socio = dados.socios().getFirst();
        pendencias.add("Informe o CPF completo de " + socio.nome()
                + " (a Receita devolve mascarado: " + socio.cpfMascarado() + ").");
        if (telefoneDaEmpresa == null) {
            pendencias.add("Informe o telefone do representante.");
        }

        return List.of(new RepresentanteCommand(
                socio.nome(),
                null,
                telefoneDaEmpresa,
                dados.email(),
                socio.qualificacao(),
                true));
    }

    /** Avisa quando um CNAE da Receita ainda nao existe no nosso catalogo local. */
    private void conferirCatalogoCnae(CadastrarEmpresaCommand comando, List<String> pendencias) {
        List<String> codigos = new ArrayList<>();
        if (comando.cnaePrincipal() != null) {
            codigos.add(comando.cnaePrincipal());
        }
        codigos.addAll(comando.cnaesSecundarios());
        if (codigos.isEmpty()) {
            return;
        }
        List<String> conhecidos = cnaes.porCodigos(codigos).stream()
                .map(br.com.mariposa.domain.model.cnae.Cnae::codigo)
                .toList();
        List<String> ausentes = codigos.stream().filter(c -> !conhecidos.contains(c)).toList();
        if (!ausentes.isEmpty()) {
            pendencias.add("CNAEs fora do catalogo local (sincronize o catalogo): "
                    + String.join(", ", ausentes));
        }
    }
}
