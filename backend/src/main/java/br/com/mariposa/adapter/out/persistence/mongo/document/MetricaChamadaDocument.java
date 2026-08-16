package br.com.mariposa.adapter.out.persistence.mongo.document;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Uma chamada atendida, gravada em {@code metricas_chamadas}.
 *
 * <p>O indice em {@code instante} tem TTL: o MongoDB apaga sozinho os documentos
 * mais velhos que o prazo configurado. Sem isso, uma colecao que recebe um
 * registro por requisicao cresce para sempre.
 *
 * <p>O indice composto (instante + canal) atende as agregacoes do resumo, que
 * sempre filtram por janela de tempo e frequentemente por canal.
 */
@Document(collection = "metricas_chamadas")
@CompoundIndex(name = "idx_janela_canal", def = "{'instante': -1, 'canal': 1}")
public record MetricaChamadaDocument(
        @Id String id,
        @Indexed(name = "idx_ttl_instante", expireAfterSeconds = 2_592_000) // 30 dias
        Instant instante,
        String canal,
        @Indexed String operacao,
        String metodo,
        Integer status,
        long duracaoMs,
        boolean sucesso,
        String codigoErro,
        String instancia) {
}
