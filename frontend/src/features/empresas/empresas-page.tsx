import { useState } from 'react'
import { ChevronLeft, ChevronRight, Plus, Search } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { PageHeader } from '@/components/layout/page-header'
import { EmpresaFormDialog } from '@/features/empresas/empresa-form-dialog'
import { EmpresasTable } from '@/features/empresas/empresas-table'
import { ResumoCards } from '@/features/empresas/resumo-cards'
import { useEmpresas } from '@/hooks/use-empresas'
import { useDebounce } from '@/hooks/use-cnaes'
import { UFS, formatarNumero } from '@/lib/format'
import type { StatusEmpresa } from '@/types/api'

const TODOS = '__todos__'

export function EmpresasPage() {
  const [termo, setTermo] = useState('')
  const [status, setStatus] = useState<StatusEmpresa | ''>('')
  const [uf, setUf] = useState('')
  const [pagina, setPagina] = useState(0)

  const [dialogAberto, setDialogAberto] = useState(false)
  const [empresaEmEdicao, setEmpresaEmEdicao] = useState<string | null>(null)

  const termoDebounced = useDebounce(termo, 350)
  const { data, isFetching } = useEmpresas({
    termo: termoDebounced,
    status,
    uf,
    pagina,
    tamanho: 10,
  })

  const abrirNovo = () => {
    setEmpresaEmEdicao(null)
    setDialogAberto(true)
  }

  const abrirEdicao = (id: string) => {
    setEmpresaEmEdicao(id)
    setDialogAberto(true)
  }

  /** Qualquer mudanca de filtro volta para a primeira pagina. */
  const aoFiltrar = <T,>(setter: (valor: T) => void) => (valor: T) => {
    setter(valor)
    setPagina(0)
  }

  return (
    <div className="mx-auto max-w-[1400px] space-y-6 p-6">
      <PageHeader
        titulo="Empresas"
        descricao="Cadastro, consulta e manutencao das empresas da plataforma."
        acao={
          <Button onClick={abrirNovo}>
            <Plus className="size-4" />
            Nova empresa
          </Button>
        }
      />

      <ResumoCards />

      <Card className="overflow-hidden">
        <div className="flex flex-wrap items-center gap-2 border-b border-border p-3">
          <div className="relative min-w-56 flex-1">
            <Search className="absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              className="pl-8"
              placeholder="Buscar por razao social, nome fantasia ou CNPJ"
              value={termo}
              onChange={(e) => aoFiltrar(setTermo)(e.target.value)}
            />
          </div>

          <Select
            value={status || TODOS}
            onValueChange={(v) => aoFiltrar(setStatus)(v === TODOS ? '' : (v as StatusEmpresa))}
          >
            <SelectTrigger className="w-36"><SelectValue placeholder="Status" /></SelectTrigger>
            <SelectContent>
              <SelectItem value={TODOS}>Todos os status</SelectItem>
              <SelectItem value="ATIVA">Ativas</SelectItem>
              <SelectItem value="INATIVA">Inativas</SelectItem>
            </SelectContent>
          </Select>

          <Select value={uf || TODOS} onValueChange={(v) => aoFiltrar(setUf)(v === TODOS ? '' : v)}>
            <SelectTrigger className="w-28"><SelectValue placeholder="UF" /></SelectTrigger>
            <SelectContent>
              <SelectItem value={TODOS}>Todas UFs</SelectItem>
              {UFS.map((sigla) => <SelectItem key={sigla} value={sigla}>{sigla}</SelectItem>)}
            </SelectContent>
          </Select>
        </div>

        <EmpresasTable pagina={data} carregando={isFetching} onEditar={abrirEdicao} />

        {data && data.totalElementos > 0 && (
          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border px-3 py-2.5 text-sm text-muted-foreground">
            <span>
              {formatarNumero(data.totalElementos)} empresa(s) · pagina {data.pagina + 1} de{' '}
              {Math.max(data.totalPaginas, 1)}
            </span>
            <div className="flex gap-1">
              <Button
                variant="outline"
                size="sm"
                disabled={data.primeira}
                onClick={() => setPagina((p) => Math.max(p - 1, 0))}
              >
                <ChevronLeft className="size-4" /> Anterior
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={data.ultima}
                onClick={() => setPagina((p) => p + 1)}
              >
                Proxima <ChevronRight className="size-4" />
              </Button>
            </div>
          </div>
        )}
      </Card>

      <EmpresaFormDialog
        aberto={dialogAberto}
        empresaId={empresaEmEdicao}
        onFechar={() => setDialogAberto(false)}
      />
    </div>
  )
}
