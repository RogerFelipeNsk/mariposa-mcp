package br.com.mariposa.application.port.out;

import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.PorteEmpresa;
import br.com.mariposa.domain.model.empresa.SituacaoCadastral;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Telefone;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Retrato dos dados publicos de um CNPJ, ja traduzido para os tipos do dominio.
 *
 * <p>Este e o "contrato de entrega" da porta {@link ConsultaCnpjPort}: o formato
 * cru da Open CNPJ (snake_case, telefones com DDD "0000", datas "0000-00-00")
 * morre dentro do adapter e nunca chega aqui.
 */
public record DadosEmpresaReceita(
        Cnpj cnpj,
        String razaoSocial,
        String nomeFantasia,
        SituacaoCadastral situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        boolean matriz,
        LocalDate dataInicioAtividade,
        String naturezaJuridica,
        PorteEmpresa porte,
        BigDecimal capitalSocial,
        String email,
        Endereco endereco,
        List<AtividadeEconomica> atividades,
        List<Telefone> telefones,
        List<SocioReceita> socios) {

    public DadosEmpresaReceita {
        atividades = atividades == null ? List.of() : List.copyOf(atividades);
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
        socios = socios == null ? List.of() : List.copyOf(socios);
    }

    public Optional<AtividadeEconomica> atividadePrincipal() {
        return atividades.stream().filter(AtividadeEconomica::principal).findFirst();
    }

    public Optional<Telefone> telefonePrincipal() {
        return telefones.stream().findFirst();
    }

    /**
     * Socio do quadro societario (QSA). O CPF vem mascarado pela Receita
     * ("***763352**"), entao nao da para virar um {@code Cpf} de verdade -- o
     * usuario precisa completar no formulario.
     */
    public record SocioReceita(
            String nome,
            String cpfMascarado,
            String qualificacao,
            LocalDate entradaSociedade,
            String faixaEtaria) {
    }
}
