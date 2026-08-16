import { useState } from 'react'
import { MoreHorizontal, Pencil, Power, PowerOff, Trash2 } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { useAlterarStatusEmpresa, useRemoverEmpresa } from '@/hooks/use-empresas'
import { formatarData } from '@/lib/format'
import type { EmpresaResumo, Pagina } from '@/types/api'

interface EmpresasTableProps {
  pagina?: Pagina<EmpresaResumo>
  carregando: boolean
  onEditar: (id: string) => void
}

export function EmpresasTable({ pagina, carregando, onEditar }: EmpresasTableProps) {
  const [paraRemover, setParaRemover] = useState<EmpresaResumo | null>(null)
  const alterarStatus = useAlterarStatusEmpresa()
  const remover = useRemoverEmpresa()

  if (carregando && !pagina) {
    return (
      <div className="space-y-2 p-4">
        {Array.from({ length: 5 }).map((_, i) => <Skeleton key={i} className="h-12" />)}
      </div>
    )
  }

  if (!pagina || pagina.conteudo.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center gap-2 px-6 py-16 text-center">
        <p className="font-medium">Nenhuma empresa encontrada</p>
        <p className="max-w-sm text-sm text-muted-foreground">
          Clique em <strong>Nova empresa</strong>, informe o CNPJ e deixe a consulta a Receita preencher
          o formulario para voce.
        </p>
      </div>
    )
  }

  return (
    <>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Empresa</TableHead>
            <TableHead>CNPJ</TableHead>
            <TableHead className="hidden lg:table-cell">Atividade principal</TableHead>
            <TableHead className="hidden md:table-cell">Local</TableHead>
            <TableHead className="hidden xl:table-cell">Representante</TableHead>
            <TableHead>Status</TableHead>
            <TableHead className="hidden sm:table-cell">Cadastro</TableHead>
            <TableHead className="w-10" />
          </TableRow>
        </TableHeader>

        <TableBody>
          {pagina.conteudo.map((empresa) => (
            <TableRow key={empresa.id}>
              <TableCell className="max-w-64">
                <p className="truncate font-medium">{empresa.razaoSocial}</p>
                {empresa.nomeFantasia && (
                  <p className="truncate text-xs text-muted-foreground">{empresa.nomeFantasia}</p>
                )}
              </TableCell>

              <TableCell className="tabular whitespace-nowrap">{empresa.cnpjFormatado}</TableCell>

              <TableCell className="hidden max-w-64 lg:table-cell">
                <p className="tabular text-xs">{empresa.cnaePrincipal}</p>
                <p className="truncate text-xs text-muted-foreground">{empresa.cnaePrincipalDescricao}</p>
              </TableCell>

              <TableCell className="hidden whitespace-nowrap md:table-cell">
                {empresa.municipio}/{empresa.uf}
              </TableCell>

              <TableCell className="hidden max-w-48 xl:table-cell">
                <p className="truncate">{empresa.representantePrincipal}</p>
                {empresa.quantidadeRepresentantes > 1 && (
                  <p className="text-xs text-muted-foreground">
                    +{empresa.quantidadeRepresentantes - 1} representante(s)
                  </p>
                )}
              </TableCell>

              <TableCell>
                <Badge variant={empresa.status === 'ATIVA' ? 'success' : 'muted'}>
                  {empresa.status === 'ATIVA' ? 'Ativa' : 'Inativa'}
                </Badge>
              </TableCell>

              <TableCell className="hidden whitespace-nowrap text-muted-foreground sm:table-cell">
                {formatarData(empresa.criadoEm)}
              </TableCell>

              <TableCell>
                <DropdownMenu>
                  <DropdownMenuTrigger asChild>
                    <Button variant="ghost" size="icon" className="size-8" aria-label="Acoes">
                      <MoreHorizontal className="size-4" />
                    </Button>
                  </DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuLabel>Acoes</DropdownMenuLabel>
                    <DropdownMenuItem onClick={() => onEditar(empresa.id)}>
                      <Pencil /> Editar
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      onClick={() =>
                        alterarStatus.mutate({ id: empresa.id, ativar: empresa.status !== 'ATIVA' })
                      }
                    >
                      {empresa.status === 'ATIVA' ? <PowerOff /> : <Power />}
                      {empresa.status === 'ATIVA' ? 'Desativar' : 'Reativar'}
                    </DropdownMenuItem>
                    <DropdownMenuSeparator />
                    <DropdownMenuItem variant="destructive" onClick={() => setParaRemover(empresa)}>
                      <Trash2 /> Apagar
                    </DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>

      <AlertDialog open={Boolean(paraRemover)} onOpenChange={(estado) => !estado && setParaRemover(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Apagar esta empresa?</AlertDialogTitle>
            <AlertDialogDescription>
              <strong>{paraRemover?.razaoSocial}</strong> sera removida definitivamente, junto com
              endereco, atividades e representantes. Esta acao nao pode ser desfeita — se a intencao e
              apenas tira-la de circulacao, use <strong>Desativar</strong>.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancelar</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive text-destructive-foreground hover:bg-destructive/90"
              onClick={() => {
                if (paraRemover) remover.mutate(paraRemover.id)
                setParaRemover(null)
              }}
            >
              Apagar definitivamente
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  )
}
