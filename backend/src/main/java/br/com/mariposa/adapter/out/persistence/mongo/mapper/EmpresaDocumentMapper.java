package br.com.mariposa.adapter.out.persistence.mongo.mapper;

import br.com.mariposa.adapter.out.persistence.mongo.document.EmpresaDocument;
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
import java.util.List;

/** Traduz Empresa (dominio) <-> EmpresaDocument (MongoDB). */
public final class EmpresaDocumentMapper {

    private EmpresaDocumentMapper() {
    }

    public static EmpresaDocument paraDocumento(Empresa empresa) {
        EmpresaDocument doc = new EmpresaDocument();
        doc.setId(empresa.id().valor());
        doc.setCnpj(empresa.cnpj().valor());
        doc.setRazaoSocial(empresa.razaoSocial());
        doc.setNomeFantasia(empresa.nomeFantasia());
        doc.setSituacaoCadastral(empresa.situacaoCadastral().name());
        doc.setDataSituacaoCadastral(empresa.dataSituacaoCadastral());
        doc.setNaturezaJuridica(empresa.naturezaJuridica());
        doc.setPorte(empresa.porte().name());
        doc.setCapitalSocial(empresa.capitalSocial());
        doc.setDataInicioAtividade(empresa.dataInicioAtividade());
        doc.setEmail(empresa.email() == null ? null : empresa.email().valor());
        doc.setEndereco(paraDocumento(empresa.endereco()));
        doc.setAtividades(empresa.atividades().stream()
                .map(a -> new EmpresaDocument.AtividadeDocument(a.codigo(), a.descricao(), a.principal()))
                .toList());
        doc.setRepresentantes(empresa.representantes().stream()
                .map(EmpresaDocumentMapper::paraDocumento)
                .toList());
        doc.setStatus(empresa.status().name());
        doc.setObservacoes(empresa.observacoes());
        doc.setCriadoEm(empresa.criadoEm());
        doc.setAtualizadoEm(empresa.atualizadoEm());
        return doc;
    }

    public static Empresa paraDominio(EmpresaDocument doc) {
        List<AtividadeEconomica> atividades = doc.getAtividades() == null ? List.of()
                : doc.getAtividades().stream()
                        .map(a -> new AtividadeEconomica(a.codigo(), a.descricao(), a.principal()))
                        .toList();

        List<Representante> representantes = doc.getRepresentantes() == null ? List.of()
                : doc.getRepresentantes().stream()
                        .map(EmpresaDocumentMapper::paraDominio)
                        .toList();

        return Empresa.builder()
                .id(EmpresaId.de(doc.getId()))
                .cnpj(Cnpj.de(doc.getCnpj()))
                .razaoSocial(doc.getRazaoSocial())
                .nomeFantasia(doc.getNomeFantasia())
                .situacaoCadastral(SituacaoCadastral.de(doc.getSituacaoCadastral()))
                .dataSituacaoCadastral(doc.getDataSituacaoCadastral())
                .naturezaJuridica(doc.getNaturezaJuridica())
                .porte(PorteEmpresa.de(doc.getPorte()))
                .capitalSocial(doc.getCapitalSocial())
                .dataInicioAtividade(doc.getDataInicioAtividade())
                .email(Email.opcional(doc.getEmail()).orElse(null))
                .endereco(paraDominio(doc.getEndereco()))
                .atividades(atividades)
                .representantes(representantes)
                .status(StatusEmpresa.de(doc.getStatus()))
                .observacoes(doc.getObservacoes())
                .criadoEm(doc.getCriadoEm())
                .atualizadoEm(doc.getAtualizadoEm())
                .build();
    }

    private static EmpresaDocument.EnderecoDocument paraDocumento(Endereco e) {
        return new EmpresaDocument.EnderecoDocument(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(),
                e.bairro(), e.cep().valor(), e.municipio(), e.uf(), e.codigoMunicipio());
    }

    private static Endereco paraDominio(EmpresaDocument.EnderecoDocument e) {
        return new Endereco(
                e.tipoLogradouro(), e.logradouro(), e.numero(), e.complemento(),
                e.bairro(), Cep.de(e.cep()), e.municipio(), e.uf(), e.codigoMunicipio());
    }

    private static EmpresaDocument.RepresentanteDocument paraDocumento(Representante r) {
        return new EmpresaDocument.RepresentanteDocument(
                r.nomeCompleto(),
                r.cpf().valor(),
                r.telefone().ddd(),
                r.telefone().numero(),
                r.email() == null ? null : r.email().valor(),
                r.cargo(),
                r.principal());
    }

    private static Representante paraDominio(EmpresaDocument.RepresentanteDocument r) {
        return new Representante(
                r.nomeCompleto(),
                Cpf.de(r.cpf()),
                Telefone.de(r.telefoneDdd(), r.telefoneNumero()),
                Email.opcional(r.email()).orElse(null),
                r.cargo(),
                r.principal());
    }
}
