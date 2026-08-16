package br.com.mariposa.domain.model.metrica;

import java.util.Arrays;
import java.util.Locale;

/** Por onde a chamada entrou no sistema. */
public enum CanalOrigem {
    /** API REST consumida pelo frontend. */
    REST,
    /** Servidor MCP consumido por clientes de IA. */
    MCP,
    /** Eventos do proprio processo (inicializacao, jobs). */
    SISTEMA;

    public static CanalOrigem de(String valor) {
        if (valor == null || valor.isBlank()) {
            return SISTEMA;
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(c -> c.name().equals(normalizado))
                .findFirst()
                .orElse(SISTEMA);
    }
}
