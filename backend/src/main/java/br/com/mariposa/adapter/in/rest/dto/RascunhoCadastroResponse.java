package br.com.mariposa.adapter.in.rest.dto;

import java.util.List;

/**
 * Resposta de {@code GET /api/v1/consulta-cnpj/{cnpj}}.
 *
 * <p>Alimenta o botao "buscar CNPJ" do formulario: {@code sugestao} ja vem no
 * mesmo formato do POST de cadastro, entao o frontend so precisa espalhar os
 * campos no react-hook-form e deixar o usuario completar as {@code pendencias}.
 */
public record RascunhoCadastroResponse(
        boolean jaCadastrada,
        List<String> pendencias,
        CadastrarEmpresaRequest sugestao,
        List<SocioResponse> quadroSocietario,
        List<String> telefones) {

    public record SocioResponse(
            String nome,
            String cpfMascarado,
            String qualificacao,
            String entradaSociedade,
            String faixaEtaria) {
    }
}
