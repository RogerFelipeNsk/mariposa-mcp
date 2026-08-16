package br.com.mariposa.application.port.in;

import java.time.Instant;

/**
 * Porta de entrada: replica o catalogo oficial de CNAEs para o nosso MongoDB.
 * Roda sob demanda (endpoint administrativo) ou uma unica vez no boot, quando a
 * colecao esta vazia.
 */
public interface SincronizarCnaesUseCase {

    /** Busca a lista completa na API externa e regrava o catalogo local. */
    Resultado sincronizarDaApiExterna();

    /** Carrega o snapshot versionado em {@code resources/data/cnaes.json}. */
    Resultado sincronizarDoArquivoLocal();

    /** Sincroniza apenas se o catalogo local estiver vazio (usado no startup). */
    Resultado garantirCatalogoPovoado();

    /**
     * @param origem       API_EXTERNA | ARQUIVO_LOCAL | JA_POVOADO
     * @param gravados     quantidade de CNAEs escritos nesta execucao
     * @param totalNoBanco total do catalogo apos a operacao
     */
    record Resultado(String origem, long gravados, long totalNoBanco, Instant executadoEm) {

        public static Resultado jaPovoado(long totalNoBanco) {
            return new Resultado("JA_POVOADO", 0, totalNoBanco, Instant.now());
        }
    }
}
