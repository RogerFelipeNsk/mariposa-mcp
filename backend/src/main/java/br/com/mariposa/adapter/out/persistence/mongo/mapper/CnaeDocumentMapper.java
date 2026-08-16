package br.com.mariposa.adapter.out.persistence.mongo.mapper;

import br.com.mariposa.adapter.out.persistence.mongo.document.CnaeDocument;
import br.com.mariposa.domain.model.cnae.Cnae;
import java.text.Normalizer;
import java.util.Locale;

/** Traduz Cnae (dominio) <-> CnaeDocument (MongoDB). */
public final class CnaeDocumentMapper {

    private CnaeDocumentMapper() {
    }

    public static CnaeDocument paraDocumento(Cnae cnae) {
        return new CnaeDocument(cnae.codigo(), cnae.descricao(), normalizar(cnae.descricao()));
    }

    public static Cnae paraDominio(CnaeDocument doc) {
        return new Cnae(doc.codigo(), doc.descricao());
    }

    /**
     * Minusculas e sem acentos. Guardar essa versao no documento permite buscar
     * "acucar" e achar "Fabricacao de acucar" sem depender de collation.
     */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return semAcento.toLowerCase(Locale.ROOT).trim();
    }
}
