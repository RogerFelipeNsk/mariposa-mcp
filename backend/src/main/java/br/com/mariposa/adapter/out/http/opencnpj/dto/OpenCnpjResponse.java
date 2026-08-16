package br.com.mariposa.adapter.out.http.opencnpj.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Espelho fiel do JSON da Open CNPJ -- snake_case, campos vazios como "", datas
 * como "0000-00-00" e telefones fantasma com DDD "0000".
 *
 * <p>Este record existe para que essa bagunca fique <b>presa dentro do adapter</b>.
 * Nada disso atravessa a porta {@code ConsultaCnpjPort}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenCnpjResponse(
        String cnpj,
        @JsonProperty("razao_social") String razaoSocial,
        @JsonProperty("nome_fantasia") String nomeFantasia,
        @JsonProperty("situacao_cadastral") String situacaoCadastral,
        @JsonProperty("data_situacao_cadastral") String dataSituacaoCadastral,
        @JsonProperty("matriz_filial") String matrizFilial,
        @JsonProperty("data_inicio_atividade") String dataInicioAtividade,
        @JsonProperty("cnae_principal") String cnaePrincipal,
        List<CnaeItem> cnaes,
        @JsonProperty("natureza_juridica") String naturezaJuridica,
        @JsonProperty("tipo_logradouro") String tipoLogradouro,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String cep,
        String uf,
        String municipio,
        @JsonProperty("codigo_municipio") String codigoMunicipio,
        String email,
        List<TelefoneItem> telefones,
        @JsonProperty("capital_social") String capitalSocial,
        @JsonProperty("porte_empresa") String porteEmpresa,
        @JsonProperty("QSA") List<SocioItem> qsa) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CnaeItem(
            String codigo,
            String descricao,
            @JsonProperty("is_principal") boolean principal) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TelefoneItem(
            String ddd,
            String numero,
            @JsonProperty("is_fax") boolean fax) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SocioItem(
            @JsonProperty("nome_socio") String nomeSocio,
            @JsonProperty("cnpj_cpf_socio") String cpfSocio,
            @JsonProperty("qualificacao_socio") String qualificacaoSocio,
            @JsonProperty("data_entrada_sociedade") String dataEntradaSociedade,
            @JsonProperty("faixa_etaria") String faixaEtaria) {
    }
}
