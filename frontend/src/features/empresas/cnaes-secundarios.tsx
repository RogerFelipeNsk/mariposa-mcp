import { X } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { CnaeCombobox } from '@/features/empresas/cnae-combobox'
import { useCnaesPorCodigos } from '@/hooks/use-cnaes'

interface CnaesSecundariosProps {
  codigos: string[]
  cnaePrincipal: string
  onChange: (codigos: string[]) => void
}

/** Lista editavel de CNAEs secundarios, com os rotulos resolvidos no catalogo local. */
export function CnaesSecundarios({ codigos, cnaePrincipal, onChange }: CnaesSecundariosProps) {
  const { data: cnaes = [] } = useCnaesPorCodigos(codigos)

  const adicionar = (codigo: string) => {
    if (!codigo || codigo === cnaePrincipal || codigos.includes(codigo)) return
    onChange([...codigos, codigo])
  }

  const remover = (codigo: string) => onChange(codigos.filter((c) => c !== codigo))

  return (
    <div className="space-y-2">
      <CnaeCombobox valor="" onChange={adicionar} placeholder="Adicionar CNAE secundario..." />

      {codigos.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {codigos.map((codigo) => {
            const cnae = cnaes.find((c) => c.codigo === codigo)
            return (
              <Badge key={codigo} variant="secondary" className="gap-1 py-1 pr-1 pl-2">
                <span className="tabular">{cnae?.codigoFormatado ?? codigo}</span>
                {cnae && <span className="max-w-56 truncate text-muted-foreground">{cnae.descricao}</span>}
                <Button
                  type="button"
                  variant="ghost"
                  size="icon"
                  className="size-4 hover:bg-transparent hover:text-destructive"
                  onClick={() => remover(codigo)}
                  aria-label={`Remover CNAE ${codigo}`}
                >
                  <X className="size-3" />
                </Button>
              </Badge>
            )
          })}
        </div>
      )}
    </div>
  )
}
