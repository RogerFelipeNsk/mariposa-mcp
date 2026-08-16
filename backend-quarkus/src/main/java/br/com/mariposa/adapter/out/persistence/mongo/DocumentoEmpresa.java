package br.com.mariposa.adapter.out.persistence.mongo;

import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.EmpresaId;
import br.com.mariposa.domain.model.empresa.Endereco;
import br.com.mariposa.domain.model.empresa.PorteEmpresa;
import br.com.mariposa.domain.model.empresa.Representante;
import br.com.mariposa.domain.model.empresa.SituacaoCadastral;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import br.com.mariposa.domain.model.vo.Cep;
import br.com.mariposa.domain.model.vo.Cnpj;
import br.com.mariposa.domain.model.vo.Cpf;
import br.com.mariposa.domain.model.vo.Email;
import br.com.mariposa.domain.model.vo.Telefone;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.bson.types.Decimal128;

/**
 * Conversao entre {@link Empresa} e {@code org.bson.Document}.
 *
 * <p>Aqui esta a maior diferenca de estilo em relacao a versao Spring: sem Spring
 * Data, nao existe classe de documento anotada nem mapeamento automatico. O
 * driver do MongoDB e usado direto e a traducao e escrita a mao, campo a campo.
 *
 * <p>Custa mais linhas e ganha em transparencia: o formato gravado esta todo
 * visivel neste arquivo, sem convencao implicita.
 *
 * <p>O formato e <b>deliberadamente identico</b> ao que a versao Spring grava
 * (inclusive {@code Decimal128} para dinheiro), para que os dois backends possam
 * ler e escrever na mesma base.
 */
final class DocumentoEmpresa {

    private DocumentoEmpresa() {
    }

    static Document deDominio(Empresa e) {
        return new Document("_id", e.id().valor())
                .append("cnpj", e.cnpj().valor())
                .append("razaoSocial", e.razaoSocial())
                .append("nomeFantasia", e.nomeFantasia())
                .append("situacaoCadastral", e.situacaoCadastral().name())
                .append("dataSituacaoCadastral", e.dataSituacaoCadastral())
                .append("naturezaJuridica", e.naturezaJuridica())
                .append("porte", e.porte().name())
                .append("capitalSocial", new Decimal128(e.capitalSocial()))
                .append("dataInicioAtividade", e.dataInicioAtividade())
                .append("email", e.email() == null ? null : e.email().valor())
                .append("endereco", enderecoDeDominio(e.endereco()))
                .append("atividades", e.atividades().stream().map(DocumentoEmpresa::atividadeDeDominio).toList())
                .append("representantes", e.representantes().stream().map(DocumentoEmpresa::representanteDeDominio).toList())
                .append("status", e.status().name())
                .append("observacoes", e.observacoes())
                .append("criadoEm", e.criadoEm())
                .append("atualizadoEm", e.atualizadoEm());
    }

    static Empresa paraDominio(Document d) {
        List<AtividadeEconomica> atividades = new ArrayList<>();
        for (Document a : listaDeDocumentos(d, "atividades")) {
            atividades.add(new AtividadeEconomica(
                    a.getString("codigo"), a.getString("descricao"), Boolean.TRUE.equals(a.getBoolean("principal"))));
        }

        List<Representante> representantes = new ArrayList<>();
        for (Document r : listaDeDocumentos(d, "representantes")) {
            representantes.add(new Representante(
                    r.getString("nomeCompleto"),
                    Cpf.de(r.getString("cpf")),
                    Telefone.de(r.getString("telefoneDdd"), r.getString("telefoneNumero")),
                    Email.opcional(r.getString("email")).orElse(null),
                    r.getString("cargo"),
                    Boolean.TRUE.equals(r.getBoolean("principal"))));
        }

        Document end = d.get("endereco", Document.class);

        return Empresa.builder()
                .id(EmpresaId.de(d.getString("_id")))
                .cnpj(Cnpj.de(d.getString("cnpj")))
                .razaoSocial(d.getString("razaoSocial"))
                .nomeFantasia(d.getString("nomeFantasia"))
                .situacaoCadastral(SituacaoCadastral.de(d.getString("situacaoCadastral")))
                .dataSituacaoCadastral(data(d, "dataSituacaoCadastral"))
                .naturezaJuridica(d.getString("naturezaJuridica"))
                .porte(PorteEmpresa.de(d.getString("porte")))
                .capitalSocial(dinheiro(d.get("capitalSocial")))
                .dataInicioAtividade(data(d, "dataInicioAtividade"))
                .email(Email.opcional(d.getString("email")).orElse(null))
                .endereco(new Endereco(
                        end.getString("tipoLogradouro"), end.getString("logradouro"), end.getString("numero"),
                        end.getString("complemento"), end.getString("bairro"), Cep.de(end.getString("cep")),
                        end.getString("municipio"), end.getString("uf"), end.getString("codigoMunicipio")))
                .atividades(atividades)
                .representantes(representantes)
                .status(StatusEmpresa.de(d.getString("status")))
                .observacoes(d.getString("observacoes"))
                .criadoEm(instante(d, "criadoEm"))
                .atualizadoEm(instante(d, "atualizadoEm"))
                .build();
    }

    // ------------------------------------------------------------------ apoio

    private static Document enderecoDeDominio(Endereco e) {
        return new Document("tipoLogradouro", e.tipoLogradouro())
                .append("logradouro", e.logradouro())
                .append("numero", e.numero())
                .append("complemento", e.complemento())
                .append("bairro", e.bairro())
                .append("cep", e.cep().valor())
                .append("municipio", e.municipio())
                .append("uf", e.uf())
                .append("codigoMunicipio", e.codigoMunicipio());
    }

    private static Document atividadeDeDominio(AtividadeEconomica a) {
        return new Document("codigo", a.codigo())
                .append("descricao", a.descricao())
                .append("principal", a.principal());
    }

    private static Document representanteDeDominio(Representante r) {
        return new Document("nomeCompleto", r.nomeCompleto())
                .append("cpf", r.cpf().valor())
                .append("telefoneDdd", r.telefone().ddd())
                .append("telefoneNumero", r.telefone().numero())
                .append("email", r.email() == null ? null : r.email().valor())
                .append("cargo", r.cargo())
                .append("principal", r.principal());
    }

    @SuppressWarnings("unchecked")
    private static List<Document> listaDeDocumentos(Document d, String campo) {
        Object valor = d.get(campo);
        return valor instanceof List<?> lista ? (List<Document>) lista : List.of();
    }

    /**
     * O driver grava {@code LocalDate} como Date UTC. Na leitura pode voltar como
     * {@code LocalDate} (codec JSR-310) ou {@code Date}, dependendo de quem
     * escreveu -- tratamos os dois para manter compatibilidade com a versao Spring.
     */
    private static LocalDate data(Document d, String campo) {
        Object valor = d.get(campo);
        if (valor instanceof LocalDate local) {
            return local;
        }
        if (valor instanceof java.util.Date date) {
            return date.toInstant().atZone(java.time.ZoneOffset.UTC).toLocalDate();
        }
        return null;
    }

    private static Instant instante(Document d, String campo) {
        Object valor = d.get(campo);
        if (valor instanceof Instant instant) {
            return instant;
        }
        if (valor instanceof java.util.Date date) {
            return date.toInstant();
        }
        return null;
    }

    private static BigDecimal dinheiro(Object valor) {
        if (valor instanceof Decimal128 decimal) {
            return decimal.bigDecimalValue();
        }
        if (valor instanceof Number numero) {
            return BigDecimal.valueOf(numero.doubleValue());
        }
        if (valor instanceof String texto) {
            return new BigDecimal(texto); // documentos legados gravados como string
        }
        return BigDecimal.ZERO;
    }
}
