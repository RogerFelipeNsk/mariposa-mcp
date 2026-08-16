package br.com.mariposa.adapter.out.persistence.mongo.document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Representacao da empresa <b>no MongoDB</b> -- deliberadamente separada do
 * agregado de dominio.
 *
 * <p>Manter as duas classes evita que uma decisao de modelagem do banco (nome de
 * campo, tipo, indice) vaze para as regras de negocio. O preco e um mapper; o
 * beneficio e poder evoluir schema e dominio em ritmos diferentes.
 */
@Document(collection = "empresas")
public class EmpresaDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String cnpj;

    @Indexed
    private String razaoSocial;

    private String nomeFantasia;
    private String situacaoCadastral;
    private LocalDate dataSituacaoCadastral;
    private String naturezaJuridica;
    private String porte;
    private BigDecimal capitalSocial;
    private LocalDate dataInicioAtividade;
    private String email;

    private EnderecoDocument endereco;
    private List<AtividadeDocument> atividades;
    private List<RepresentanteDocument> representantes;

    @Indexed
    private String status;

    private String observacoes;

    @Indexed
    @Field("criadoEm")
    private Instant criadoEm;

    private Instant atualizadoEm;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCnpj() { return cnpj; }
    public void setCnpj(String cnpj) { this.cnpj = cnpj; }

    public String getRazaoSocial() { return razaoSocial; }
    public void setRazaoSocial(String razaoSocial) { this.razaoSocial = razaoSocial; }

    public String getNomeFantasia() { return nomeFantasia; }
    public void setNomeFantasia(String nomeFantasia) { this.nomeFantasia = nomeFantasia; }

    public String getSituacaoCadastral() { return situacaoCadastral; }
    public void setSituacaoCadastral(String situacaoCadastral) { this.situacaoCadastral = situacaoCadastral; }

    public LocalDate getDataSituacaoCadastral() { return dataSituacaoCadastral; }
    public void setDataSituacaoCadastral(LocalDate v) { this.dataSituacaoCadastral = v; }

    public String getNaturezaJuridica() { return naturezaJuridica; }
    public void setNaturezaJuridica(String naturezaJuridica) { this.naturezaJuridica = naturezaJuridica; }

    public String getPorte() { return porte; }
    public void setPorte(String porte) { this.porte = porte; }

    public BigDecimal getCapitalSocial() { return capitalSocial; }
    public void setCapitalSocial(BigDecimal capitalSocial) { this.capitalSocial = capitalSocial; }

    public LocalDate getDataInicioAtividade() { return dataInicioAtividade; }
    public void setDataInicioAtividade(LocalDate v) { this.dataInicioAtividade = v; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public EnderecoDocument getEndereco() { return endereco; }
    public void setEndereco(EnderecoDocument endereco) { this.endereco = endereco; }

    public List<AtividadeDocument> getAtividades() { return atividades; }
    public void setAtividades(List<AtividadeDocument> atividades) { this.atividades = atividades; }

    public List<RepresentanteDocument> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<RepresentanteDocument> r) { this.representantes = r; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }

    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }

    /** Sub-documento de endereco. */
    public record EnderecoDocument(
            String tipoLogradouro,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cep,
            String municipio,
            String uf,
            String codigoMunicipio) {
    }

    /** Sub-documento de atividade economica (CNAE). */
    public record AtividadeDocument(String codigo, String descricao, boolean principal) {
    }

    /** Sub-documento de representante legal. */
    public record RepresentanteDocument(
            String nomeCompleto,
            String cpf,
            String telefoneDdd,
            String telefoneNumero,
            String email,
            String cargo,
            boolean principal) {
    }
}
