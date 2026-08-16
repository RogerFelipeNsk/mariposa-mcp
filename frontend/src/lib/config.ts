/**
 * Fonte unica de verdade sobre onde o backend esta.
 *
 * Toda URL de backend no frontend sai daqui -- nada de string escrita na mao no
 * meio de um componente, que foi exatamente como o endereco do MCP acabou
 * cravado em `localhost` na primeira versao.
 *
 * O comportamento muda entre dev e producao de proposito:
 *
 * - **dev**: as requisicoes sao relativas (`/api/v1`) e o proxy do Vite as
 *   encaminha para `VITE_API_URL`. O navegador so fala com o Vite, entao nao ha
 *   CORS envolvido -- mesmo apontando para o backend publicado no Fly.
 *
 * - **build de producao**: nao existe proxy, entao usamos a URL absoluta de
 *   `VITE_API_URL`. Aqui o CORS conta: a origem do frontend precisa estar em
 *   `CORS_ORIGINS` no backend.
 */

/** O que veio do .env, sem barra(s) no fim. */
const configurada = import.meta.env.VITE_API_URL?.replace(/\/+$/, '') ?? ''

/**
 * Prefixo das requisicoes da SPA.
 * Vazio em dev (caminho relativo + proxy); absoluto no build de producao.
 */
export const API_ORIGIN = import.meta.env.DEV ? '' : configurada

/**
 * Endereco publico do backend, para **exibicao**: e o que uma pessoa copia para
 * conectar um cliente MCP ou abrir o Swagger. Sempre absoluto, mesmo em dev.
 */
export const BACKEND_URL =
  configurada || (import.meta.env.DEV ? 'http://localhost:8080' : window.location.origin)

/** Endpoint do servidor MCP (Streamable HTTP). */
export const MCP_URL = `${BACKEND_URL}/mcp`

/** Documentacao interativa da API. */
export const SWAGGER_URL = `${BACKEND_URL}/swagger-ui.html`
