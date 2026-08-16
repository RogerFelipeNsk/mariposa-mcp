package br.com.mariposa.adapter.in.rest.mapper;

import br.com.mariposa.adapter.in.rest.dto.CadastrarEmpresaRequest;
import br.com.mariposa.adapter.in.rest.dto.CnaeResponse;
import br.com.mariposa.adapter.in.rest.dto.EmpresaResponse;
import br.com.mariposa.adapter.in.rest.dto.EmpresaResumoResponse;
import br.com.mariposa.adapter.in.rest.dto.EnderecoRequest;
import br.com.mariposa.adapter.in.rest.dto.PaginaResponse;
import br.com.mariposa.adapter.in.rest.dto.RascunhoCadastroResponse;
import br.com.mariposa.adapter.in.rest.dto.RepresentanteRequest;
import br.com.mariposa.adapter.in.rest.dto.ResumoEmpresasResponse;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import br.com.mariposa.application.port.in.command.CadastrarEmpresaCommand;
import br.com.mariposa.application.port.in.command.EnderecoCommand;
import br.com.mariposa.application.port.in.command.RepresentanteCommand;
import br.com.mariposa.application.port.out.DadosEmpresaReceita;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.vo.Telefone;
import java.util.Objects;

/** Traduz o dominio para os DTOs da API REST (e vice-versa). */
public final class EmpresaRestMapper {

    private EmpresaRestMapper() {
    }

    public static EmpresaResponse paraResponse(Empresa e) {
        return new EmpresaResponse(
                e.id().valor(),
                e.cnpj().valor(),
                e.cnpj().formatado(),
                e.razaoSocial(),
                e.nomeFantasia(),
                e.situacaoCadastral().name(),
                e.dataSituacaoCadastral(),
                e.naturezaJuridica(),
                e.porte().name(),
                e.porte().descricao(),
                e.capitalSocial(),
                e.dataInicioAtividade(),
                e.anosDeAtividade().orElse(null),
                e.email() == null ? null : e.email().valor(),
                e.status().name(),
                paraResponse(e.endereco()),
                e.atividades().stream().map(EmpresaRestMapper::paraResponse).toList(),
                e.representantes().stream().map(EmpresaRestMapper::paraResponse).toList(),
                e.observacoes(),
                e.criadoEm(),
                e.atualizadoEm());
    }

    public static EmpresaResumoResponse paraResumo(Empresa e) {
        AtividadeEconomica principal = e.atividades().stream()
                .filter(AtividadeEconomica::principal)
                .findFirst()
                .orElse(null);

        return new EmpresaResumoResponse(
                e.id().valor(),
                e.cnpj().valor(),
                e.cnpj().formatado(),
                e.razaoSocial(),
                e.nomeFantasia(),
                e.status().name(),
                e.situacaoCadastral().name(),
                e.endereco().municipio(),
                e.endereco().uf(),
                principal == null ? null : principal.codigoFormatado(),
                principal == null ? null : principal.descricao(),
                e.representantePrincipal().nomeCompleto(),
                e.representantes().size(),
                e.criadoEm());
    }

    public static PaginaResponse<EmpresaResumoResponse> paraPagina(PaginaEmpresas pagina) {
        return PaginaResponse.de(
                pagina.conteudo().stream().map(EmpresaRestMapper::paraResumo).toList(),
                pagina.pagina(),
                pagina.tamanho(),
                pagina.totalElementos(),
                pagina.totalPaginas());
    }

    public static ResumoEmpresasResponse paraResponse(ResumoEmpresas r) {
        return new ResumoEmpresasResponse(
                r.total(),
                r.ativas(),
                r.inativas(),
                r.ativasNaReceita(),
                r.cadastradasUltimos30Dias(),
                r.totalRepresentantes(),
                r.capitalSocialTotal(),
                r.percentualAtivas(),
                r.topUfs().stream().map(EmpresaRestMapper::paraResponse).toList(),
                r.topCnaes().stream().map(EmpresaRestMapper::paraResponse).toList());
    }

    public static CnaeResponse paraResponse(Cnae cnae) {
        return new CnaeResponse(cnae.codigo(), cnae.codigoFormatado(), cnae.descricao(), cnae.rotulo());
    }

    public static RascunhoCadastroResponse paraResponse(ConsultarCnpjUseCase.RascunhoCadastro rascunho) {
        DadosEmpresaReceita dados = rascunho.dados();
        return new RascunhoCadastroResponse(
                rascunho.jaCadastrada(),
                rascunho.pendencias(),
                paraRequest(rascunho.comando()),
                dados.socios().stream()
                        .map(s -> new RascunhoCadastroResponse.SocioResponse(
                                s.nome(),
                                s.cpfMascarado(),
                                s.qualificacao(),
                                s.entradaSociedade() == null ? null : s.entradaSociedade().toString(),
                                s.faixaEtaria()))
                        .toList(),
                dados.telefones().stream().map(Telefone::formatado).toList());
    }

    // ------------------------------------------------------------------ privados

    private static EmpresaResponse.EnderecoResponse paraResponse(Endereco e) {
        return new EmpresaResponse.EnderecoResponse(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(), e.bairro(),
                e.cep().valor(), e.cep().formatado(), e.municipio(), e.uf(),
                e.codigoMunicipio(), e.linhaUnica());
    }

    private static EmpresaResponse.AtividadeResponse paraResponse(AtividadeEconomica a) {
        return new EmpresaResponse.AtividadeResponse(
                a.codigo(), a.codigoFormatado(), a.descricao(), a.principal());
    }

    private static EmpresaResponse.RepresentanteResponse paraResponse(Representante r) {
        return new EmpresaResponse.RepresentanteResponse(
                r.nomeCompleto(),
                r.cpf().valor(),
                r.cpf().formatado(),
                r.telefone().completo(),
                r.telefone().formatado(),
                r.email() == null ? null : r.email().valor(),
                r.cargo(),
                r.principal());
    }

    private static ResumoEmpresasResponse.ContagemResponse paraResponse(ResumoEmpresas.Contagem c) {
        return new ResumoEmpresasResponse.ContagemResponse(c.chave(), c.rotulo(), c.quantidade());
    }

    /** Converte o rascunho de volta para o formato do POST, pronto para o formulario. */
    private static CadastrarEmpresaRequest paraRequest(CadastrarEmpresaCommand c) {
        return new CadastrarEmpresaRequest(
                c.cnpj(),
                c.razaoSocial(),
                c.nomeFantasia(),
                c.situacaoCadastral(),
                c.dataSituacaoCadastral(),
                c.naturezaJuridica(),
                c.porte(),
                c.capitalSocial(),
                c.dataInicioAtividade(),
                c.email(),
                paraRequest(c.endereco()),
                c.cnaePrincipal(),
                c.cnaesSecundarios(),
                c.representantes().stream()
                        .map(EmpresaRestMapper::paraRequest)
                        .filter(Objects::nonNull)
                        .toList(),
                c.observacoes());
    }

    private static EnderecoRequest paraRequest(EnderecoCommand e) {
        if (e == null) {
            return null;
        }
        return new EnderecoRequest(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(),
                e.bairro(), e.cep(), e.municipio(), e.uf(), e.codigoMunicipio());
    }

    private static RepresentanteRequest paraRequest(RepresentanteCommand r) {
        if (r == null) {
            return null;
        }
        return new RepresentanteRequest(
                r.nomeCompleto(), r.cpf(), r.telefone(), r.email(), r.cargo(), r.principal());
    }
}
