import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

/** Atrasa a propagacao do valor -- evita disparar uma busca a cada tecla. */
export function useDebounce<T>(valor: T, atraso = 300): T {
  const [debounced, setDebounced] = useState(valor)

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(valor), atraso)
    return () => clearTimeout(timer)
  }, [valor, atraso])

  return debounced
}

/**
 * Busca CNAEs no catalogo local do backend (nunca na API externa).
 * Enquanto o usuario nao digita nada, traz uma amostra para a lista nao ficar vazia.
 */
export function useBuscarCnaes(termo: string) {
  const termoDebounced = useDebounce(termo, 300)

  return useQuery({
    queryKey: ['cnaes', termoDebounced],
    queryFn: () => api.cnaes.buscar(termoDebounced, 30),
    staleTime: 5 * 60 * 1000, // o catalogo praticamente nao muda
  })
}

/** Resolve os rotulos de uma lista de codigos ja selecionados. */
export function useCnaesPorCodigos(codigos: string[]) {
  return useQuery({
    queryKey: ['cnaes', 'codigos', [...codigos].sort()],
    queryFn: async () => {
      const resultados = await Promise.all(codigos.map((codigo) => api.cnaes.buscar(codigo, 1)))
      return resultados.flat()
    },
    enabled: codigos.length > 0,
    staleTime: 5 * 60 * 1000,
  })
}
