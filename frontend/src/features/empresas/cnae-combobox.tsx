import { useEffect, useState } from 'react'
import { Check, ChevronsUpDown, Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
} from '@/components/ui/command'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useBuscarCnaes } from '@/hooks/use-cnaes'
import { api } from '@/lib/api'
import { cn } from '@/lib/utils'

interface CnaeComboboxProps {
  valor: string
  onChange: (codigo: string) => void
  placeholder?: string
  invalido?: boolean
}

/**
 * Autocomplete de CNAE.
 *
 * Consulta sempre `/api/v1/cnaes`, que le o catalogo replicado no nosso MongoDB.
 * A busca do cmdk e desligada (`shouldFilter={false}`) porque quem filtra e o
 * backend -- filtrar de novo no cliente esconderia resultados.
 */
export function CnaeCombobox({ valor, onChange, placeholder = 'Buscar CNAE...', invalido }: CnaeComboboxProps) {
  const [aberto, setAberto] = useState(false)
  const [busca, setBusca] = useState('')
  const [rotuloSelecionado, setRotuloSelecionado] = useState<string | null>(null)
  const { data: cnaes = [], isFetching } = useBuscarCnaes(busca)

  // Ao editar uma empresa, o codigo chega pronto e precisamos exibir a descricao.
  useEffect(() => {
    if (!valor) {
      setRotuloSelecionado(null)
      return
    }
    const jaCarregado = cnaes.find((c) => c.codigo === valor)
    if (jaCarregado) {
      setRotuloSelecionado(jaCarregado.rotulo)
      return
    }
    let cancelado = false
    api.cnaes
      .buscar(valor, 1)
      .then(([encontrado]) => {
        if (!cancelado && encontrado) setRotuloSelecionado(encontrado.rotulo)
      })
      .catch(() => undefined)
    return () => {
      cancelado = true
    }
  }, [valor, cnaes])

  return (
    <Popover open={aberto} onOpenChange={setAberto}>
      <PopoverTrigger asChild>
        <Button
          type="button"
          variant="outline"
          role="combobox"
          aria-expanded={aberto}
          aria-invalid={invalido}
          className={cn(
            'w-full justify-between font-normal',
            !valor && 'text-muted-foreground',
            invalido && 'border-destructive',
          )}
        >
          <span className="truncate">{rotuloSelecionado ?? valor ?? placeholder}</span>
          <ChevronsUpDown className="ml-2 size-4 shrink-0 opacity-50" />
        </Button>
      </PopoverTrigger>

      <PopoverContent className="w-[min(560px,calc(100vw-3rem))]">
        <Command shouldFilter={false}>
          <CommandInput placeholder="Codigo ou descricao (ex.: 6202 ou software)" value={busca} onValueChange={setBusca} />
          <CommandList>
            {isFetching && (
              <div className="flex items-center justify-center gap-2 py-6 text-sm text-muted-foreground">
                <Loader2 className="size-4 animate-spin" /> Buscando...
              </div>
            )}
            {!isFetching && cnaes.length === 0 && <CommandEmpty>Nenhum CNAE encontrado.</CommandEmpty>}
            {!isFetching && (
              <CommandGroup>
                {cnaes.map((cnae) => (
                  <CommandItem
                    key={cnae.codigo}
                    value={cnae.codigo}
                    onSelect={() => {
                      onChange(cnae.codigo)
                      setRotuloSelecionado(cnae.rotulo)
                      setAberto(false)
                    }}
                  >
                    <Check className={cn('mt-0.5 size-4', valor === cnae.codigo ? 'opacity-100' : 'opacity-0')} />
                    <span className="min-w-0">
                      <span className="tabular font-medium">{cnae.codigoFormatado}</span>
                      <span className="block text-xs text-muted-foreground">{cnae.descricao}</span>
                    </span>
                  </CommandItem>
                ))}
              </CommandGroup>
            )}
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  )
}
