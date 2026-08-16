import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Skeleton } from '@/components/ui/skeleton'
import { EmpresaForm } from '@/features/empresas/empresa-form'
import { useAtualizarEmpresa, useCriarEmpresa, useEmpresa } from '@/hooks/use-empresas'
import { soDigitos } from '@/lib/format'
import type { EmpresaFormValues } from '@/schemas/empresa'
import type { EmpresaPayload } from '@/types/api'

interface EmpresaFormDialogProps {
  aberto: boolean
  empresaId: string | null
  onFechar: () => void
}

/** Normaliza mascaras e remove strings vazias antes de enviar ao backend. */
function paraPayload(valores: EmpresaFormValues): EmpresaPayload {
  const vazioParaNulo = (v?: string | null) => (v && v.trim() !== '' ? v.trim() : null)

  return {
    cnpj: soDigitos(valores.cnpj),
    razaoSocial: valores.razaoSocial.trim(),
    nomeFantasia: vazioParaNulo(valores.nomeFantasia),
    situacaoCadastral: valores.situacaoCadastral,
    naturezaJuridica: vazioParaNulo(valores.naturezaJuridica),
    porte: valores.porte,
    capitalSocial: valores.capitalSocial === '' ? 0 : Number(valores.capitalSocial),
    dataInicioAtividade: vazioParaNulo(valores.dataInicioAtividade),
    email: vazioParaNulo(valores.email),
    endereco: {
      tipoLogradouro: vazioParaNulo(valores.endereco.tipoLogradouro),
      logradouro: valores.endereco.logradouro.trim(),
      numero: vazioParaNulo(valores.endereco.numero),
      complemento: vazioParaNulo(valores.endereco.complemento),
      bairro: valores.endereco.bairro.trim(),
      cep: soDigitos(valores.endereco.cep),
      municipio: valores.endereco.municipio.trim(),
      uf: valores.endereco.uf.toUpperCase(),
      codigoMunicipio: vazioParaNulo(valores.endereco.codigoMunicipio),
    },
    cnaePrincipal: valores.cnaePrincipal,
    cnaesSecundarios: valores.cnaesSecundarios,
    representantes: valores.representantes.map((r) => ({
      nomeCompleto: r.nomeCompleto.trim(),
      cpf: soDigitos(r.cpf),
      telefone: soDigitos(r.telefone),
      email: vazioParaNulo(r.email),
      cargo: vazioParaNulo(r.cargo),
      principal: r.principal,
    })),
    observacoes: vazioParaNulo(valores.observacoes),
  }
}

export function EmpresaFormDialog({ aberto, empresaId, onFechar }: EmpresaFormDialogProps) {
  const edicao = Boolean(empresaId)
  const { data: empresa, isLoading } = useEmpresa(aberto ? empresaId : null)
  const criar = useCriarEmpresa()
  const atualizar = useAtualizarEmpresa()

  const enviando = criar.isPending || atualizar.isPending

  const enviar = async (valores: EmpresaFormValues) => {
    const payload = paraPayload(valores)
    if (empresaId) {
      const { cnpj: _ignorado, ...semCnpj } = payload
      void _ignorado // o CNPJ e imutavel: o backend nem aceita esse campo no PUT
      await atualizar.mutateAsync({ id: empresaId, payload: semCnpj })
    } else {
      await criar.mutateAsync(payload)
    }
    onFechar()
  }

  return (
    <Dialog open={aberto} onOpenChange={(estado) => !estado && onFechar()}>
      <DialogContent className="max-h-[92vh] max-w-3xl overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{edicao ? 'Editar empresa' : 'Nova empresa'}</DialogTitle>
          <DialogDescription>
            {edicao
              ? 'Atualize os dados cadastrais. O CNPJ nao pode ser alterado.'
              : 'Digite o CNPJ e clique em buscar para preencher os dados automaticamente.'}
          </DialogDescription>
        </DialogHeader>

        {edicao && isLoading ? (
          <div className="space-y-3">
            {Array.from({ length: 6 }).map((_, i) => <Skeleton key={i} className="h-9" />)}
          </div>
        ) : (
          <EmpresaForm
            empresa={edicao ? empresa : null}
            enviando={enviando}
            onSubmit={enviar}
            onCancelar={onFechar}
          />
        )}
      </DialogContent>
    </Dialog>
  )
}
