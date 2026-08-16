package br.com.mariposa.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;

/**
 * Ajustes de mapeamento do MongoDB.
 *
 * <p>Por padrao o Spring Data grava {@code BigDecimal} como <b>string</b>, para nao
 * perder precisao em drivers antigos. O efeito colateral e que
 * {@code capitalSocial} nao entra em {@code $sum} nem em ordenacao numerica --
 * foi exatamente o que quebrou o total de capital social no resumo.
 *
 * <p>Trocamos para {@code Decimal128}, o tipo decimal nativo do Mongo: mantem a
 * precisao e continua sendo um numero para as agregacoes.
 */
@Configuration
public class MongoConfiguration {

    @Bean
    public MongoCustomConversions mongoCustomConversions() {
        return MongoCustomConversions.create(adapter ->
                adapter.bigDecimal(MongoCustomConversions.BigDecimalRepresentation.DECIMAL128));
    }
}
