package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.adapter.in.mcp.dto.McpDtos;
import br.com.mariposa.application.port.in.ConsultarCnpjUseCase;
import br.com.mariposa.application.port.out.DadosEmpresaReceita;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.vo.Telefone;
import java.util.List;

/**
 * Traduz o dominio para as visoes consumidas pelo modelo de linguagem.
 *
 * <p>Duas decisoes conscientes aqui: CPF sai <b>mascarado</b> (o modelo nao precisa
 * do numero completo para conversar sobre a empresa) e o CNAE vai como
 * "codigo - descricao" numa string so, que e mais facil de o modelo repetir de
 * volta sem se perder.
 */
final class McpViewMapper {

    private McpViewMapper() {
    }

    static McpDtos.EmpresaView paraView(Empresa e) {
        return new McpDtos.EmpresaView(
                e.id().valor(),
                e.cnpj().formatado(),
                e.razaoSocial(),
                e.nomeFantasia(),
                e.status().name(),
                e.situacaoCadastral().name(),
                e.porte().descricao(),
                e.endereco().linhaUnica(),
                e.endereco().municipio(),
                e.endereco().uf(),
                rotulo(e.atividadePrincipal()),
                e.atividadesSecundarias().stream().map(McpViewMapper::rotulo).toList(),
                e.representantes().stream().map(McpViewMapper::paraView).toList(),
                e.criadoEm().toString());
    }

    static McpDtos.PaginaView paraView(PaginaEmpresas pagina) {
        return new McpDtos.PaginaView(
                pagina.conteudo().stream().map(McpViewMapper::paraView).toList(),
                pagina.pagina(),
                pagina.tamanho(),
                pagina.totalElementos(),
                pagina.totalPaginas());
    }

    static McpDtos.CnaeView paraView(Cnae cnae) {
        return new McpDtos.CnaeView(cnae.codigo(), cnae.descricao());
    }

    static McpDtos.ConsultaCnpjView paraView(ConsultarCnpjUseCase.RascunhoCadastro rascunho) {
        DadosEmpresaReceita d = rascunho.dados();
        return new McpDtos.ConsultaCnpjView(
                rascunho.jaCadastrada(),
                rascunho.pendencias(),
                d.cnpj().formatado(),
                d.razaoSocial(),
                d.nomeFantasia(),
                d.situacaoCadastral().name(),
                d.naturezaJuridica(),
                d.porte().name(),
                d.capitalSocial() == null ? null : d.capitalSocial().toPlainString(),
                d.dataInicioAtividade() == null ? null : d.dataInicioAtividade().toString(),
                d.email(),
                paraInput(d.endereco()),
                d.atividadePrincipal().map(AtividadeEconomica::codigo).orElse(null),
                d.atividades().stream().filter(a -> !a.principal()).map(AtividadeEconomica::codigo).toList(),
                d.telefones().stream().map(Telefone::formatado).toList(),
                d.socios().stream()
                        .map(s -> new McpDtos.SocioView(
                                s.nome(),
                                s.cpfMascarado(),
                                s.qualificacao(),
                                s.entradaSociedade() == null ? null : s.entradaSociedade().toString()))
                        .toList());
    }

    static McpDtos.EnderecoInput paraInput(Endereco e) {
        if (e == null) {
            return null;
        }
        return new McpDtos.EnderecoInput(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(),
                e.bairro(), e.cep().valor(), e.municipio(), e.uf(), e.codigoMunicipio());
    }

    private static McpDtos.RepresentanteView paraView(Representante r) {
        return new McpDtos.RepresentanteView(
                r.nomeCompleto(),
                r.cpf().mascarado(),
                r.telefone().formatado(),
                r.email() == null ? null : r.email().valor(),
                r.cargo(),
                r.principal());
    }

    private static String rotulo(AtividadeEconomica a) {
        return a.codigo() + " - " + a.descricao();
    }

    /** Evita NPE quando o modelo omite uma lista opcional. */
    static <T> List<T> ouVazia(List<T> lista) {
        return lista == null ? List.of() : lista;
    }
}
