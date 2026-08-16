package br.com.mariposa.adapter.out.persistence.mongo.document;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Um boot da aplicacao, gravado em {@code metricas_inicializacoes}.
 *
 * <p>TTL mais longo que o das chamadas (90 dias): sao poucos registros e a serie
 * historica de tempo de startup e justamente o que revela regressao de
 * performance no boot.
 */
@Document(collection = "metricas_inicializacoes")
public record MetricaInicializacaoDocument(
        @Id String id,
        @Indexed(name = "idx_ttl_instante", expireAfterSeconds = 7_776_000) // 90 dias
        Instant instante,
        String aplicacao,
        String versao,
        String ambiente,
        String instancia,
        String regiao,
        long tempoStartupMs,
        long tempoJvmMs,
        String versaoJava,
        String sistemaOperacional,
        int processadores,
        long memoriaMaximaMb,
        int ferramentasMcp,
        long cnaesNoCatalogo) {
}
