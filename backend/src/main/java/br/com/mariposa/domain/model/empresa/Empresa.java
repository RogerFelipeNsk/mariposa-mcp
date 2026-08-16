package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Cpf;
import br.com.mariposa.domain.model.vo.Email;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Raiz do agregado Empresa.
 *
 * <p>Todas as regras de negocio moram aqui, em Java puro -- sem Spring, sem Mongo,
 * sem anotacoes de framework. Isso e o "hexagono": ele nao sabe quem o chama
 * (REST ou MCP) nem onde e persistido.
 *
 * <p>Invariantes garantidas:
 * <ul>
 *   <li>CNPJ valido e imutavel apos a criacao;</li>
 *   <li>razao social preenchida;</li>
 *   <li>endereco completo;</li>
 *   <li>pelo menos um representante legal;</li>
 *   <li>exatamente uma atividade economica principal;</li>
 *   <li>no maximo um representante marcado como principal.</li>
 * </ul>
 */
public final class Empresa {

    private final EmpresaId id;
    private final Cnpj cnpj;
    private final Instant criadoEm;

    private String razaoSocial;
    private String nomeFantasia;
    private SituacaoCadastral situacaoCadastral;
    private LocalDate dataSituacaoCadastral;
    private String naturezaJuridica;
    private PorteEmpresa porte;
    private BigDecimal capitalSocial;
    private LocalDate dataInicioAtividade;
    private Email email;
    private Endereco endereco;
    private List<AtividadeEconomica> atividades;
    private List<Representante> representantes;
    private StatusEmpresa status;
    private String observacoes;
    private Instant atualizadoEm;

    private Empresa(Builder builder) {
        this.id = Objects.requireNonNullElseGet(builder.id, EmpresaId::novo);
        this.cnpj = builder.cnpj;
        this.criadoEm = Objects.requireNonNullElseGet(builder.criadoEm, Instant::now);
        this.atualizadoEm = Objects.requireNonNullElse(builder.atualizadoEm, this.criadoEm);
        this.razaoSocial = builder.razaoSocial;
        this.nomeFantasia = builder.nomeFantasia;
        this.situacaoCadastral =
                Objects.requireNonNullElse(builder.situacaoCadastral, SituacaoCadastral.NAO_INFORMADA);
        this.dataSituacaoCadastral = builder.dataSituacaoCadastral;
        this.naturezaJuridica = builder.naturezaJuridica;
        this.porte = Objects.requireNonNullElse(builder.porte, PorteEmpresa.NAO_INFORMADO);
        this.capitalSocial = Objects.requireNonNullElse(builder.capitalSocial, BigDecimal.ZERO);
        this.dataInicioAtividade = builder.dataInicioAtividade;
        this.email = builder.email;
        this.endereco = builder.endereco;
        this.atividades = List.copyOf(builder.atividades);
        this.representantes = List.copyOf(builder.representantes);
        this.status = Objects.requireNonNullElse(builder.status, StatusEmpresa.ATIVA);
        this.observacoes = builder.observacoes;
        validar();
    }

    public static Builder builder() {
        return new Builder();
    }

    // ------------------------------------------------------------------
    // Comportamento
    // ------------------------------------------------------------------

    /** Atualiza os dados cadastrais. O CNPJ nunca muda -- se mudou, e outra empresa. */
    public void atualizarDadosCadastrais(
            String razaoSocial,
            String nomeFantasia,
            SituacaoCadastral situacaoCadastral,
            LocalDate dataSituacaoCadastral,
            String naturezaJuridica,
            PorteEmpresa porte,
            BigDecimal capitalSocial,
            LocalDate dataInicioAtividade,
            Email email,
            String observacoes) {
        this.razaoSocial = razaoSocial;
        this.nomeFantasia = nomeFantasia;
        this.situacaoCadastral = Objects.requireNonNullElse(situacaoCadastral, this.situacaoCadastral);
        this.dataSituacaoCadastral = dataSituacaoCadastral;
        this.naturezaJuridica = naturezaJuridica;
        this.porte = Objects.requireNonNullElse(porte, PorteEmpresa.NAO_INFORMADO);
        this.capitalSocial = Objects.requireNonNullElse(capitalSocial, BigDecimal.ZERO);
        this.dataInicioAtividade = dataInicioAtividade;
        this.email = email;
        this.observacoes = observacoes;
        tocar();
    }

    public void alterarEndereco(Endereco novoEndereco) {
        this.endereco = novoEndereco;
        tocar();
    }

    public void substituirAtividades(List<AtividadeEconomica> novasAtividades) {
        this.atividades = List.copyOf(novasAtividades);
        tocar();
    }

    public void substituirRepresentantes(List<Representante> novosRepresentantes) {
        this.representantes = List.copyOf(novosRepresentantes);
        tocar();
    }

    public void adicionarRepresentante(Representante representante) {
        boolean jaExiste = representantes.stream()
                .anyMatch(r -> r.cpf().equals(representante.cpf()));
        if (jaExiste) {
            throw new ValidacaoException(
                    "Representante com CPF " + representante.cpf().formatado() + " ja esta cadastrado");
        }
        List<Representante> novos = new ArrayList<>(representantes);
        novos.add(representante);
        this.representantes = List.copyOf(novos);
        tocar();
    }

    public void removerRepresentante(Cpf cpf) {
        List<Representante> restantes = representantes.stream()
                .filter(r -> !r.cpf().equals(cpf))
                .toList();
        if (restantes.size() == representantes.size()) {
            throw new ValidacaoException("Representante nao encontrado: " + cpf.formatado());
        }
        if (restantes.isEmpty()) {
            throw new ValidacaoException("A empresa deve manter pelo menos um representante legal");
        }
        this.representantes = restantes;
        tocar();
    }

    /** Idempotente: reativar uma empresa ja ativa nao faz nada. */
    public void ativar() {
        if (status.estaAtiva()) {
            return;
        }
        this.status = StatusEmpresa.ATIVA;
        tocar();
    }

    /** Desativacao logica: o registro continua no banco, apenas sai do fluxo operacional. */
    public void desativar() {
        if (!status.estaAtiva()) {
            return;
        }
        this.status = StatusEmpresa.INATIVA;
        tocar();
    }

    // ------------------------------------------------------------------
    // Consultas de dominio
    // ------------------------------------------------------------------

    public AtividadeEconomica atividadePrincipal() {
        return atividades.stream()
                .filter(AtividadeEconomica::principal)
                .findFirst()
                .orElseThrow(() -> new ValidacaoException("Empresa sem atividade principal definida"));
    }

    public List<AtividadeEconomica> atividadesSecundarias() {
        return atividades.stream().filter(a -> !a.principal()).toList();
    }

    public Representante representantePrincipal() {
        return representantes.stream()
                .filter(Representante::principal)
                .findFirst()
                .orElseGet(() -> representantes.getFirst());
    }

    public Optional<Email> emailOpcional() {
        return Optional.ofNullable(email);
    }

    /** Idade da empresa em anos completos, quando a data de abertura e conhecida. */
    public Optional<Integer> anosDeAtividade() {
        return Optional.ofNullable(dataInicioAtividade)
                .map(inicio -> java.time.Period.between(inicio, LocalDate.now()).getYears());
    }

    // ------------------------------------------------------------------
    // Invariantes
    // ------------------------------------------------------------------

    private void validar() {
        if (cnpj == null) {
            throw new ValidacaoException("CNPJ e obrigatorio");
        }
        if (razaoSocial == null || razaoSocial.isBlank()) {
            throw new ValidacaoException("Razao social e obrigatoria");
        }
        this.razaoSocial = razaoSocial.trim();
        this.nomeFantasia = (nomeFantasia == null || nomeFantasia.isBlank()) ? null : nomeFantasia.trim();
        if (endereco == null) {
            throw new ValidacaoException("Endereco e obrigatorio");
        }
        if (representantes.isEmpty()) {
            throw new ValidacaoException("Informe pelo menos um representante legal");
        }
        long cpfsDistintos = representantes.stream().map(Representante::cpf).distinct().count();
        if (cpfsDistintos != representantes.size()) {
            throw new ValidacaoException("Ha representantes duplicados (mesmo CPF)");
        }
        long principais = representantes.stream().filter(Representante::principal).count();
        if (principais > 1) {
            throw new ValidacaoException("Apenas um representante pode ser marcado como principal");
        }
        if (atividades.isEmpty()) {
            throw new ValidacaoException("Informe pelo menos a atividade economica principal (CNAE)");
        }
        long atividadesPrincipais = atividades.stream().filter(AtividadeEconomica::principal).count();
        if (atividadesPrincipais != 1) {
            throw new ValidacaoException(
                    "A empresa deve ter exatamente uma atividade principal (encontradas: "
                            + atividadesPrincipais + ")");
        }
        long codigosDistintos = atividades.stream().map(AtividadeEconomica::codigo).distinct().count();
        if (codigosDistintos != atividades.size()) {
            throw new ValidacaoException("Ha CNAEs duplicados na lista de atividades");
        }
        if (capitalSocial.signum() < 0) {
            throw new ValidacaoException("Capital social nao pode ser negativo");
        }
        // Mantem a atividade principal sempre na frente da lista.
        this.atividades = atividades.stream()
                .sorted(Comparator.comparing((AtividadeEconomica a) -> a.principal()).reversed()
                        .thenComparing(AtividadeEconomica::codigo))
                .toList();
    }

    private void tocar() {
        validar();
        this.atualizadoEm = Instant.now();
    }

    // ------------------------------------------------------------------
    // Acessores
    // ------------------------------------------------------------------

    public EmpresaId id() { return id; }
    public Cnpj cnpj() { return cnpj; }
    public String razaoSocial() { return razaoSocial; }
    public String nomeFantasia() { return nomeFantasia; }
    public SituacaoCadastral situacaoCadastral() { return situacaoCadastral; }
    public LocalDate dataSituacaoCadastral() { return dataSituacaoCadastral; }
    public String naturezaJuridica() { return naturezaJuridica; }
    public PorteEmpresa porte() { return porte; }
    public BigDecimal capitalSocial() { return capitalSocial; }
    public LocalDate dataInicioAtividade() { return dataInicioAtividade; }
    public Email email() { return email; }
    public Endereco endereco() { return endereco; }
    public List<AtividadeEconomica> atividades() { return atividades; }
    public List<Representante> representantes() { return representantes; }
    public StatusEmpresa status() { return status; }
    public String observacoes() { return observacoes; }
    public Instant criadoEm() { return criadoEm; }
    public Instant atualizadoEm() { return atualizadoEm; }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Empresa outra && id.equals(outra.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Empresa[" + cnpj.formatado() + " - " + razaoSocial + " (" + status + ")]";
    }

    /** Builder: com ~17 campos, um construtor posicional seria ilegivel e fragil. */
    public static final class Builder {
        private EmpresaId id;
        private Cnpj cnpj;
        private String razaoSocial;
        private String nomeFantasia;
        private SituacaoCadastral situacaoCadastral;
        private LocalDate dataSituacaoCadastral;
        private String naturezaJuridica;
        private PorteEmpresa porte;
        private BigDecimal capitalSocial;
        private LocalDate dataInicioAtividade;
        private Email email;
        private Endereco endereco;
        private List<AtividadeEconomica> atividades = List.of();
        private List<Representante> representantes = List.of();
        private StatusEmpresa status;
        private String observacoes;
        private Instant criadoEm;
        private Instant atualizadoEm;

        public Builder id(EmpresaId id) { this.id = id; return this; }
        public Builder cnpj(Cnpj cnpj) { this.cnpj = cnpj; return this; }
        public Builder razaoSocial(String v) { this.razaoSocial = v; return this; }
        public Builder nomeFantasia(String v) { this.nomeFantasia = v; return this; }
        public Builder situacaoCadastral(SituacaoCadastral v) { this.situacaoCadastral = v; return this; }
        public Builder dataSituacaoCadastral(LocalDate v) { this.dataSituacaoCadastral = v; return this; }
        public Builder naturezaJuridica(String v) { this.naturezaJuridica = v; return this; }
        public Builder porte(PorteEmpresa v) { this.porte = v; return this; }
        public Builder capitalSocial(BigDecimal v) { this.capitalSocial = v; return this; }
        public Builder dataInicioAtividade(LocalDate v) { this.dataInicioAtividade = v; return this; }
        public Builder email(Email v) { this.email = v; return this; }
        public Builder endereco(Endereco v) { this.endereco = v; return this; }
        public Builder atividades(List<AtividadeEconomica> v) { this.atividades = v == null ? List.of() : v; return this; }
        public Builder representantes(List<Representante> v) { this.representantes = v == null ? List.of() : v; return this; }
        public Builder status(StatusEmpresa v) { this.status = v; return this; }
        public Builder observacoes(String v) { this.observacoes = v; return this; }
        public Builder criadoEm(Instant v) { this.criadoEm = v; return this; }
        public Builder atualizadoEm(Instant v) { this.atualizadoEm = v; return this; }

        public Empresa build() {
            return new Empresa(this);
        }
    }
}
