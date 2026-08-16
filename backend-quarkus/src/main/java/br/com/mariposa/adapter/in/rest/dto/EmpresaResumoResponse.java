package br.com.mariposa.adapter.in.rest.dto;

import java.time.Instant;

/** Versao enxuta usada na listagem -- evita trafegar o agregado inteiro na tabela. */
public record EmpresaResumoResponse(
        String id,
        String cnpj,
        String cnpjFormatado,
        String razaoSocial,
        String nomeFantasia,
        String status,
        String situacaoCadastral,
        String municipio,
        String uf,
        String cnaePrincipal,
        String cnaePrincipalDescricao,
        String representantePrincipal,
        int quantidadeRepresentantes,
        Instant criadoEm) {
}
