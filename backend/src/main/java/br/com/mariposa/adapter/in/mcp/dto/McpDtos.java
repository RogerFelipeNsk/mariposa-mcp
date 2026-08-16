package br.com.mariposa.adapter.in.mcp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Formas de entrada e saida das ferramentas MCP.
 *
 * <p>Sao deliberadamente <b>mais planas e mais anotadas</b> que os DTOs REST: o
 * consumidor aqui e um modelo de linguagem, entao cada campo carrega uma
 * descricao que vira parte do JSON Schema publicado em {@code tools/list}.
 */
public final class McpDtos {

    private McpDtos() {
    }

    /** Endereco completo da empresa. */
    public record EnderecoInput(
            @Schema(description = "Tipo do logradouro, ex.: AVENIDA, RUA") String tipoLogradouro,
            @Schema(description = "Nome do logradouro, sem o tipo") String logradouro,
            @Schema(description = "Numero; use S/N quando nao houver") String numero,
            @Schema(description = "Complemento, opcional") String complemento,
            @Schema(description = "Bairro") String bairro,
            @Schema(description = "CEP com 8 digitos, com ou sem mascara") String cep,
            @Schema(description = "Nome do municipio") String municipio,
            @Schema(description = "Sigla da UF, 2 letras") String uf,
            @Schema(description = "Codigo IBGE do municipio, opcional") String codigoMunicipio) {
    }

    /** Representante legal da empresa. Pelo menos um e obrigatorio. */
    public record RepresentanteInput(
            @Schema(description = "Nome civil completo (nome e sobrenome)") String nomeCompleto,
            @Schema(description = "CPF com 11 digitos, com ou sem mascara. A Receita devolve mascarado: peca ao usuario") String cpf,
            @Schema(description = "Telefone com DDD, ex.: (47) 99999-8888") String telefone,
            @Schema(description = "E-mail, opcional") String email,
            @Schema(description = "Cargo, ex.: Socio-Administrador. Opcional") String cargo,
            @Schema(description = "Marca o contato preferencial. Se nenhum for marcado, o primeiro assume") boolean principal) {
    }

    /** Resultado padrao das ferramentas de escrita. */
    public record OperacaoResultado(
            boolean sucesso,
            String mensagem,
            String empresaId,
            String cnpj) {

        public static OperacaoResultado ok(String mensagem, String empresaId, String cnpj) {
            return new OperacaoResultado(true, mensagem, empresaId, cnpj);
        }
    }

    /** Visao de uma empresa devolvida ao modelo -- enxuta o suficiente para caber no contexto. */
    public record EmpresaView(
            String id,
            String cnpj,
            String razaoSocial,
            String nomeFantasia,
            String status,
            String situacaoCadastral,
            String porte,
            String enderecoCompleto,
            String municipio,
            String uf,
            String cnaePrincipal,
            List<String> cnaesSecundarios,
            List<RepresentanteView> representantes,
            String criadoEm) {
    }

    /** Representante em formato de leitura; o CPF vai mascarado por padrao. */
    public record RepresentanteView(
            String nomeCompleto,
            String cpf,
            String telefone,
            String email,
            String cargo,
            boolean principal) {
    }

    /** Pagina de empresas devolvida por {@code listar_empresas}. */
    public record PaginaView(
            List<EmpresaView> empresas,
            int pagina,
            int tamanho,
            long totalElementos,
            int totalPaginas) {
    }

    /** CNAE do catalogo local. */
    public record CnaeView(String codigo, String descricao) {
    }

    /** Retorno de {@code consultar_cnpj}: dados da Receita + o que ainda falta. */
    public record ConsultaCnpjView(
            boolean jaCadastrada,
            List<String> pendencias,
            String cnpj,
            String razaoSocial,
            String nomeFantasia,
            String situacaoCadastral,
            String naturezaJuridica,
            String porte,
            String capitalSocial,
            String dataInicioAtividade,
            String email,
            EnderecoInput endereco,
            String cnaePrincipal,
            List<String> cnaesSecundarios,
            List<String> telefones,
            List<SocioView> quadroSocietario) {
    }

    /** Socio do QSA. O CPF vem mascarado pela Receita e precisa ser completado pelo usuario. */
    public record SocioView(
            String nome,
            String cpfMascarado,
            String qualificacao,
            String entradaSociedade) {
    }
}
