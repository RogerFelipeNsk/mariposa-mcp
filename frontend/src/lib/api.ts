import { API_ORIGIN } from '@/lib/config'
import type {
  Cnae,
  Empresa,
  EmpresaPayload,
  EmpresaResumo,
  ErroApi,
  Pagina,
  RascunhoCadastro,
  ResumoEmpresas,
  StatusEmpresa,
} from '@/types/api'

// Vazio em dev (o proxy do Vite resolve); absoluto no build de producao.
const BASE = `${API_ORIGIN}/api/v1`

/** Erro tipado: preserva o `codigo` e os erros por campo devolvidos pelo backend. */
export class ApiError extends Error {
  readonly codigo: string
  readonly status: number
  readonly campos?: ErroApi['campos']

  constructor(erro: ErroApi) {
    super(erro.mensagem)
    this.name = 'ApiError'
    this.codigo = erro.codigo
    this.status = erro.status
    this.campos = erro.campos
  }
}

async function request<T>(caminho: string, init?: RequestInit): Promise<T> {
  const resposta = await fetch(`${BASE}${caminho}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {}),
    },
  })

  if (resposta.status === 204) {
    return undefined as T
  }

  const corpo = await resposta.text()
  const dados = corpo ? JSON.parse(corpo) : null

  if (!resposta.ok) {
    throw new ApiError(
      dados ?? {
        codigo: 'ERRO_DESCONHECIDO',
        mensagem: `Falha na requisicao (HTTP ${resposta.status})`,
        status: resposta.status,
      },
    )
  }

  return dados as T
}

export interface FiltroEmpresas {
  termo?: string
  status?: StatusEmpresa | ''
  uf?: string
  cnae?: string
  pagina?: number
  tamanho?: number
}

function querystring(filtro: FiltroEmpresas): string {
  const params = new URLSearchParams()
  if (filtro.termo) params.set('termo', filtro.termo)
  if (filtro.status) params.set('status', filtro.status)
  if (filtro.uf) params.set('uf', filtro.uf)
  if (filtro.cnae) params.set('cnae', filtro.cnae)
  params.set('pagina', String(filtro.pagina ?? 0))
  params.set('tamanho', String(filtro.tamanho ?? 20))
  return params.toString()
}

export const api = {
  empresas: {
    listar: (filtro: FiltroEmpresas) =>
      request<Pagina<EmpresaResumo>>(`/empresas?${querystring(filtro)}`),

    resumo: () => request<ResumoEmpresas>('/empresas/resumo'),

    porId: (id: string) => request<Empresa>(`/empresas/${id}`),

    criar: (payload: EmpresaPayload) =>
      request<Empresa>('/empresas', { method: 'POST', body: JSON.stringify(payload) }),

    atualizar: (id: string, payload: Omit<EmpresaPayload, 'cnpj'>) =>
      request<Empresa>(`/empresas/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),

    ativar: (id: string) => request<Empresa>(`/empresas/${id}/ativar`, { method: 'PATCH' }),

    desativar: (id: string) => request<Empresa>(`/empresas/${id}/desativar`, { method: 'PATCH' }),

    remover: (id: string) => request<void>(`/empresas/${id}`, { method: 'DELETE' }),
  },

  cnaes: {
    buscar: (termo: string, limite = 20) =>
      request<Cnae[]>(`/cnaes?termo=${encodeURIComponent(termo)}&limite=${limite}`),
  },

  consultarCnpj: (cnpj: string) =>
    request<RascunhoCadastro>(`/consulta-cnpj/${cnpj.replace(/\D/g, '')}`),
}
