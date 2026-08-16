import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { ApiError, api, type FiltroEmpresas } from '@/lib/api'
import type { EmpresaPayload } from '@/types/api'

/**
 * Hooks de dados das empresas.
 *
 * O TanStack Query cuida de cache, revalidacao e estados de carregamento; nos
 * so precisamos invalidar as chaves certas apos cada mutacao para que a lista e
 * o resumo do cabecalho fiquem sempre coerentes.
 */

const chaves = {
  todas: ['empresas'] as const,
  lista: (filtro: FiltroEmpresas) => ['empresas', 'lista', filtro] as const,
  resumo: ['empresas', 'resumo'] as const,
  detalhe: (id: string) => ['empresas', 'detalhe', id] as const,
}

export function useEmpresas(filtro: FiltroEmpresas) {
  return useQuery({
    queryKey: chaves.lista(filtro),
    queryFn: () => api.empresas.listar(filtro),
    placeholderData: (anterior) => anterior, // evita "piscar" a tabela ao paginar
  })
}

export function useResumoEmpresas() {
  return useQuery({ queryKey: chaves.resumo, queryFn: api.empresas.resumo })
}

export function useEmpresa(id: string | null) {
  return useQuery({
    queryKey: chaves.detalhe(id ?? ''),
    queryFn: () => api.empresas.porId(id as string),
    enabled: Boolean(id),
  })
}

function mensagemDeErro(erro: unknown): string {
  if (erro instanceof ApiError) {
    if (erro.campos?.length) {
      return erro.campos.map((c) => `${c.campo}: ${c.mensagem}`).join('; ')
    }
    return erro.message
  }
  return 'Nao foi possivel completar a operacao.'
}

/** Invalida tudo que depende da colecao de empresas (lista, resumo e detalhes). */
function useInvalidarEmpresas() {
  const client = useQueryClient()
  return () => client.invalidateQueries({ queryKey: chaves.todas })
}

export function useCriarEmpresa() {
  const invalidar = useInvalidarEmpresas()
  return useMutation({
    mutationFn: (payload: EmpresaPayload) => api.empresas.criar(payload),
    onSuccess: (empresa) => {
      invalidar()
      toast.success('Empresa cadastrada', { description: empresa.razaoSocial })
    },
    onError: (erro) => toast.error('Erro ao cadastrar', { description: mensagemDeErro(erro) }),
  })
}

export function useAtualizarEmpresa() {
  const invalidar = useInvalidarEmpresas()
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: Omit<EmpresaPayload, 'cnpj'> }) =>
      api.empresas.atualizar(id, payload),
    onSuccess: (empresa) => {
      invalidar()
      toast.success('Empresa atualizada', { description: empresa.razaoSocial })
    },
    onError: (erro) => toast.error('Erro ao atualizar', { description: mensagemDeErro(erro) }),
  })
}

export function useAlterarStatusEmpresa() {
  const invalidar = useInvalidarEmpresas()
  return useMutation({
    mutationFn: ({ id, ativar }: { id: string; ativar: boolean }) =>
      ativar ? api.empresas.ativar(id) : api.empresas.desativar(id),
    onSuccess: (empresa) => {
      invalidar()
      toast.success(empresa.status === 'ATIVA' ? 'Empresa reativada' : 'Empresa desativada', {
        description: empresa.razaoSocial,
      })
    },
    onError: (erro) => toast.error('Erro ao alterar status', { description: mensagemDeErro(erro) }),
  })
}

export function useRemoverEmpresa() {
  const invalidar = useInvalidarEmpresas()
  return useMutation({
    mutationFn: (id: string) => api.empresas.remover(id),
    onSuccess: () => {
      invalidar()
      toast.success('Empresa removida definitivamente')
    },
    onError: (erro) => toast.error('Erro ao remover', { description: mensagemDeErro(erro) }),
  })
}

export function useConsultarCnpj() {
  return useMutation({
    mutationFn: (cnpj: string) => api.consultarCnpj(cnpj),
    onError: (erro) => toast.error('Consulta de CNPJ falhou', { description: mensagemDeErro(erro) }),
  })
}
