package br.com.mariposa.adapter.out.http.opencnpj;

import br.com.mariposa.adapter.out.http.opencnpj.dto.OpenCnpjResponse;
import br.com.mariposa.application.port.out.ConsultaCnpjPort;
import br.com.mariposa.application.port.out.DadosEmpresaReceita;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.PorteEmpresa;
import br.com.mariposa.domain.model.empresa.SituacaoCadastral;
import br.com.mariposa.domain.model.vo.Cep;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Telefone;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Adapter de saida para a API publica <a href="https://api.opencnpj.org">Open
 * CNPJ</a>.
 *
 * <p>
 * Alem de chamar o endpoint, este adapter e responsavel por <b>higienizar</b> a
 * resposta: datas sentinela ("0000-00-00"), telefones invalidos, capital social
 * com virgula decimal e strings vazias viram {@code null} ou sao descartados
 * antes de virar tipos de dominio.
 */
@Component
public class OpenCnpjAdapter implements ConsultaCnpjPort {

    private static final Logger log = LoggerFactory.getLogger(OpenCnpjAdapter.class);
    private static final String DATA_SENTINELA = "0000-00-00";

    private final RestClient restClient;

    public OpenCnpjAdapter(RestClient openCnpjRestClient) {
        this.restClient = openCnpjRestClient;
    }

    @Override
    public Optional<DadosEmpresaReceita> consultar(Cnpj cnpj) {
        try {
            OpenCnpjResponse resposta = restClient.get()
                    .uri("/{cnpj}", cnpj.valor())
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        // 404 vira Optional.empty(); 429 e um erro que vale reportar.
                        if (res.getStatusCode().value() == 429) {
                            throw new ConsultaExternaException(
                                    "Limite de requisicoes da Open CNPJ atingido. Tente novamente em instantes.");
                        }
                    })
                    .body(OpenCnpjResponse.class);

            if (resposta == null || resposta.cnpj() == null) {
                return Optional.empty();
            }
            return Optional.of(converter(resposta));

        } catch (ConsultaExternaException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new ConsultaExternaException("Nao foi possivel contatar a Open CNPJ: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            log.warn("Falha ao consultar CNPJ {} na Open CNPJ", cnpj.valor(), e);
            throw new ConsultaExternaException("Falha ao consultar o CNPJ na Open CNPJ: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ traducao

    private static DadosEmpresaReceita converter(OpenCnpjResponse r) {
        return new DadosEmpresaReceita(
                Cnpj.de(r.cnpj()),
                r.razaoSocial(),
                textoOuNulo(r.nomeFantasia()),
                SituacaoCadastral.de(r.situacaoCadastral()),
                data(r.dataSituacaoCadastral()),
                "Matriz".equalsIgnoreCase(r.matrizFilial()),
                data(r.dataInicioAtividade()),
                textoOuNulo(r.naturezaJuridica()),
                PorteEmpresa.de(r.porteEmpresa()),
                dinheiro(r.capitalSocial()),
                textoOuNulo(r.email()),
                endereco(r),
                atividades(r),
                telefones(r),
                socios(r));
    }

    private static Endereco endereco(OpenCnpjResponse r) {
        try {
            return new Endereco(
                    textoOuNulo(r.tipoLogradouro()),
                    r.logradouro(),
                    r.numero(),
                    textoOuNulo(r.complemento()),
                    r.bairro(),
                    Cep.de(r.cep()),
                    r.municipio(),
                    r.uf(),
                    textoOuNulo(r.codigoMunicipio()));
        } catch (ValidacaoException e) {
            throw new ConsultaExternaException(
                    "A Open CNPJ devolveu um endereco incompleto para este CNPJ: " + e.getMessage(), e);
        }
    }

    private static List<AtividadeEconomica> atividades(OpenCnpjResponse r) {
        if (r.cnaes() == null) {
            return List.of();
        }
        return r.cnaes().stream()
                .filter(c -> c.codigo() != null && c.descricao() != null)
                .map(c -> new AtividadeEconomica(c.codigo(), c.descricao(), c.principal()))
                .toList();
    }

    /** Descarta os telefones-fantasma que a Receita devolve como DDD "0000". */
    private static List<Telefone> telefones(OpenCnpjResponse r) {
        if (r.telefones() == null) {
            return List.of();
        }
        return r.telefones().stream()
                .filter(t -> !t.fax())
                .map(t -> {
                    try {
                        return Telefone.de(t.ddd(), t.numero());
                    } catch (ValidacaoException e) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .filter(t -> !t.numero().chars().allMatch(c -> c == '0'))
                .toList();
    }

    private static List<DadosEmpresaReceita.SocioReceita> socios(OpenCnpjResponse r) {
        if (r.qsa() == null) {
            return List.of();
        }
        return r.qsa().stream()
                .filter(s -> s.nomeSocio() != null && !s.nomeSocio().isBlank())
                .map(s -> new DadosEmpresaReceita.SocioReceita(
                        s.nomeSocio(),
                        s.cpfSocio(),
                        s.qualificacaoSocio(),
                        data(s.dataEntradaSociedade()),
                        s.faixaEtaria()))
                .toList();
    }

    private static String textoOuNulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    /** "0000-00-00" e "" nao sao datas -- viram null. */
    private static LocalDate data(String valor) {
        if (valor == null || valor.isBlank() || DATA_SENTINELA.equals(valor)) {
            return null;
        }
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** "20000,00" -> 20000.00. */
    private static BigDecimal dinheiro(String valor) {
        if (valor == null || valor.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(valor.replace(".", "").replace(",", "."));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
