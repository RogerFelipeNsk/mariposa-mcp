/// <reference types="vite/client" />

/**
 * Tipagem das variaveis de ambiente do frontend.
 *
 * Sem isto, `import.meta.env.VITE_API_URL` seria `any` e um erro de digitacao
 * no nome da variavel passaria batido ate virar bug em producao.
 */
interface ImportMetaEnv {
  /**
   * URL publica do backend, sem barra no fim.
   * Ex.: https://mariposa-backend.fly.dev
   *
   * Em desenvolvimento serve de alvo para o proxy do Vite.
   * No build de producao, entra no bundle como base absoluta das requisicoes.
   */
  readonly VITE_API_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
