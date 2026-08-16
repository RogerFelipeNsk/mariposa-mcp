package br.com.mariposa.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Representacao completa de uma empresa devolvida pela API. */
public record EmpresaResponse(
        String id,
        String cnpj,
        String cnpjFormatado,
        String razaoSocial,
        String nomeFantasia,
        String situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        String naturezaJuridica,
        String porte,
        String porteDescricao,
        BigDecimal capitalSocial,
        LocalDate dataInicioAtividade,
        Integer anosDeAtividade,
        String email,
        String status,
        EnderecoResponse endereco,
        List<AtividadeResponse> atividades,
        List<RepresentanteResponse> representantes,
        String observacoes,
        Instant criadoEm,
        Instant atualizadoEm) {

    public record EnderecoResponse(
            String tipoLogradouro,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cep,
            String cepFormatado,
            String municipio,
            String uf,
            String codigoMunicipio,
            String linhaUnica) {
    }

    public record AtividadeResponse(
            String codigo,
            String codigoFormatado,
            String descricao,
            boolean principal) {
    }

    public record RepresentanteResponse(
            String nomeCompleto,
            String cpf,
            String cpfFormatado,
            String telefone,
            String telefoneFormatado,
            String email,
            String cargo,
            boolean principal) {
    }
}
