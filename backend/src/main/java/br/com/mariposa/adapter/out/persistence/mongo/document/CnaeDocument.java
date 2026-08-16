package br.com.mariposa.adapter.out.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Catalogo de CNAEs replicado da API Lista CNAE.
 *
 * <p>O proprio codigo de 7 digitos e o {@code _id}: e naturalmente unico e deixa
 * o upsert em lote trivial.
 *
 * @param codigo    7 digitos, ex.: "6202300"
 * @param descricao texto oficial
 * @param busca     descricao normalizada (minuscula, sem acento) para busca rapida
 */
@Document(collection = "cnaes")
public record CnaeDocument(
        @Id String codigo,
        String descricao,
        @Indexed String busca) {
}
