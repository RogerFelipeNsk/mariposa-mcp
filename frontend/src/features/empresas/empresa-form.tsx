import { useEffect } from 'react'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Info, Loader2, Search, TriangleAlert } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Separator } from '@/components/ui/separator'
import { Campo } from '@/features/empresas/campo'
import { CnaeCombobox } from '@/features/empresas/cnae-combobox'
import { CnaesSecundarios } from '@/features/empresas/cnaes-secundarios'
import { RepresentantesFields } from '@/features/empresas/representantes-fields'
import { useConsultarCnpj } from '@/hooks/use-empresas'
import { mascaraCep, mascaraCnpj, UFS, rotuloPorte, rotuloSituacao } from '@/lib/format'
import { cnpjValido } from '@/lib/validadores'
import { empresaSchema, empresaVazia, type EmpresaFormValues } from '@/schemas/empresa'
import type { Empresa } from '@/types/api'

interface EmpresaFormProps {
  empresa?: Empresa | null
  enviando: boolean
  onSubmit: (valores: EmpresaFormValues) => void
  onCancelar: () => void
}

/** Converte a empresa vinda da API para os valores do formulario. */
function paraFormulario(empresa: Empresa): EmpresaFormValues {
  return {
    cnpj: empresa.cnpjFormatado,
    razaoSocial: empresa.razaoSocial,
    nomeFantasia: empresa.nomeFantasia ?? undefined,
    situacaoCadastral: empresa.situacaoCadastral,
    naturezaJuridica: empresa.naturezaJuridica ?? undefined,
    porte: empresa.porte,
    capitalSocial: String(empresa.capitalSocial ?? 0),
    dataInicioAtividade: empresa.dataInicioAtividade ?? undefined,
    email: empresa.email ?? '',
    endereco: {
      tipoLogradouro: empresa.endereco.tipoLogradouro ?? undefined,
      logradouro: empresa.endereco.logradouro,
      numero: empresa.endereco.numero ?? undefined,
      complemento: empresa.endereco.complemento ?? undefined,
      bairro: empresa.endereco.bairro,
      cep: empresa.endereco.cepFormatado ?? empresa.endereco.cep,
      municipio: empresa.endereco.municipio,
      uf: empresa.endereco.uf,
      codigoMunicipio: empresa.endereco.codigoMunicipio ?? undefined,
    },
    cnaePrincipal: empresa.atividades.find((a) => a.principal)?.codigo ?? '',
    cnaesSecundarios: empresa.atividades.filter((a) => !a.principal).map((a) => a.codigo),
    representantes: empresa.representantes.map((r) => ({
      nomeCompleto: r.nomeCompleto,
      cpf: r.cpfFormatado ?? r.cpf,
      telefone: r.telefoneFormatado ?? r.telefone,
      email: r.email ?? '',
      cargo: r.cargo ?? undefined,
      principal: r.principal,
    })),
    observacoes: empresa.observacoes ?? undefined,
  }
}

export function EmpresaForm({ empresa, enviando, onSubmit, onCancelar }: EmpresaFormProps) {
  const edicao = Boolean(empresa)
  const consultaCnpj = useConsultarCnpj()

  const {
    register,
    handleSubmit,
    control,
    setValue,
    watch,
    reset,
    formState: { errors },
  } = useForm<EmpresaFormValues>({
    resolver: zodResolver(empresaSchema),
    defaultValues: empresa ? paraFormulario(empresa) : empresaVazia,
    mode: 'onBlur',
  })

  useEffect(() => {
    reset(empresa ? paraFormulario(empresa) : empresaVazia)
  }, [empresa, reset])

  const cnpj = watch('cnpj')
  const cnaePrincipal = watch('cnaePrincipal')
  const cnaesSecundarios = watch('cnaesSecundarios')
  const representantes = watch('representantes')

  /**
   * Busca o CNPJ na Receita e derrama o resultado no formulario.
   *
   * O backend ja devolve a sugestao no mesmo formato do POST, entao aqui e quase
   * um "espalhar campos". O que a Receita nao entrega (CPF e telefone do
   * representante) fica em branco e aparece na lista de pendencias.
   */
  const buscarCnpj = async () => {
    const rascunho = await consultaCnpj.mutateAsync(cnpj)
    const { sugestao } = rascunho

    setValue('razaoSocial', sugestao.razaoSocial)
    setValue('nomeFantasia', sugestao.nomeFantasia ?? undefined)
    setValue('situacaoCadastral', (sugestao.situacaoCadastral ?? 'ATIVA') as EmpresaFormValues['situacaoCadastral'])
    setValue('naturezaJuridica', sugestao.naturezaJuridica ?? undefined)
    setValue('porte', (sugestao.porte ?? 'NAO_INFORMADO') as EmpresaFormValues['porte'])
    setValue('capitalSocial', String(sugestao.capitalSocial ?? 0))
    setValue('dataInicioAtividade', sugestao.dataInicioAtividade ?? undefined)
    setValue('email', sugestao.email ?? '')
    setValue('endereco', {
      tipoLogradouro: sugestao.endereco.tipoLogradouro ?? undefined,
      logradouro: sugestao.endereco.logradouro,
      numero: sugestao.endereco.numero ?? undefined,
      complemento: sugestao.endereco.complemento ?? undefined,
      bairro: sugestao.endereco.bairro,
      cep: mascaraCep(sugestao.endereco.cep),
      municipio: sugestao.endereco.municipio,
      uf: sugestao.endereco.uf,
      codigoMunicipio: sugestao.endereco.codigoMunicipio ?? undefined,
    })
    setValue('cnaePrincipal', sugestao.cnaePrincipal ?? '')
    setValue('cnaesSecundarios', sugestao.cnaesSecundarios ?? [])

    if (sugestao.representantes.length > 0) {
      setValue(
        'representantes',
        sugestao.representantes.map((r, i) => ({
          nomeCompleto: r.nomeCompleto,
          cpf: '',                       // a Receita devolve mascarado: precisa ser digitado
          telefone: r.telefone ?? '',
          email: r.email ?? '',
          cargo: r.cargo ?? undefined,
          principal: i === 0,
        })),
      )
    }
  }

  const pendencias = consultaCnpj.data?.pendencias ?? []

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
      {/* ------------------------------------------------ identificacao */}
      <section className="space-y-3">
        <h3 className="text-sm font-semibold">Identificacao</h3>

        <div className="grid gap-3 sm:grid-cols-2">
          <Campo
            rotulo="CNPJ"
            obrigatorio
            erro={errors.cnpj?.message}
            dica={edicao ? 'O CNPJ nao pode ser alterado' : 'Digite e clique em buscar para preencher automaticamente'}
          >
            <div className="flex gap-2">
              <Input
                placeholder="00.000.000/0000-00"
                inputMode="numeric"
                disabled={edicao}
                {...register('cnpj', {
                  onChange: (e) => setValue('cnpj', mascaraCnpj(e.target.value)),
                })}
              />
              {!edicao && (
                <Button
                  type="button"
                  variant="secondary"
                  onClick={buscarCnpj}
                  disabled={!cnpjValido(cnpj ?? '') || consultaCnpj.isPending}
                >
                  {consultaCnpj.isPending ? <Loader2 className="size-4 animate-spin" /> : <Search className="size-4" />}
                  Buscar
                </Button>
              )}
            </div>
          </Campo>

          <Campo rotulo="Nome fantasia" erro={errors.nomeFantasia?.message}>
            <Input placeholder="SOLICITI" {...register('nomeFantasia')} />
          </Campo>

          <Campo rotulo="Razao social" obrigatorio erro={errors.razaoSocial?.message} className="sm:col-span-2">
            <Input placeholder="Razao social conforme a Receita" {...register('razaoSocial')} />
          </Campo>

          <Campo rotulo="Natureza juridica" erro={errors.naturezaJuridica?.message}>
            <Input placeholder="Sociedade Empresaria Limitada" {...register('naturezaJuridica')} />
          </Campo>

          <Campo rotulo="E-mail da empresa" erro={errors.email?.message}>
            <Input type="email" placeholder="contato@empresa.com.br" {...register('email')} />
          </Campo>

          <Campo rotulo="Situacao na Receita" erro={errors.situacaoCadastral?.message}>
            <Controller
              control={control}
              name="situacaoCadastral"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>
                    {Object.entries(rotuloSituacao).map(([valor, rotulo]) => (
                      <SelectItem key={valor} value={valor}>{rotulo}</SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              )}
            />
          </Campo>

          <Campo rotulo="Porte" erro={errors.porte?.message}>
            <Controller
              control={control}
              name="porte"
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>
                    {Object.entries(rotuloPorte).map(([valor, rotulo]) => (
                      <SelectItem key={valor} value={valor}>{rotulo}</SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              )}
            />
          </Campo>

          <Campo rotulo="Capital social (R$)" erro={errors.capitalSocial?.message}>
            <Input type="number" step="0.01" min="0" {...register('capitalSocial')} />
          </Campo>

          <Campo rotulo="Data de abertura" erro={errors.dataInicioAtividade?.message}>
            <Input type="date" {...register('dataInicioAtividade')} />
          </Campo>
        </div>

        {pendencias.length > 0 && (
          <div className="flex gap-2 rounded-md border border-amber-500/30 bg-amber-500/10 p-3 text-xs">
            <TriangleAlert className="mt-0.5 size-4 shrink-0 text-amber-600" />
            <div className="space-y-1">
              <p className="font-medium text-amber-700 dark:text-amber-400">Complete manualmente:</p>
              <ul className="list-inside list-disc space-y-0.5 text-amber-700/90 dark:text-amber-400/90">
                {pendencias.map((p) => <li key={p}>{p}</li>)}
              </ul>
            </div>
          </div>
        )}
      </section>

      <Separator />

      {/* ------------------------------------------------ endereco */}
      <section className="space-y-3">
        <h3 className="text-sm font-semibold">Endereco</h3>

        <div className="grid gap-3 sm:grid-cols-6">
          <Campo rotulo="CEP" obrigatorio erro={errors.endereco?.cep?.message} className="sm:col-span-2">
            <Input
              placeholder="00000-000"
              inputMode="numeric"
              {...register('endereco.cep', {
                onChange: (e) => setValue('endereco.cep', mascaraCep(e.target.value)),
              })}
            />
          </Campo>

          <Campo rotulo="Tipo" erro={errors.endereco?.tipoLogradouro?.message} className="sm:col-span-1">
            <Input placeholder="RUA" {...register('endereco.tipoLogradouro')} />
          </Campo>

          <Campo rotulo="Logradouro" obrigatorio erro={errors.endereco?.logradouro?.message} className="sm:col-span-3">
            <Input placeholder="Minas Gerais" {...register('endereco.logradouro')} />
          </Campo>

          <Campo rotulo="Numero" erro={errors.endereco?.numero?.message} className="sm:col-span-1">
            <Input placeholder="649" {...register('endereco.numero')} />
          </Campo>

          <Campo rotulo="Complemento" erro={errors.endereco?.complemento?.message} className="sm:col-span-2">
            <Input placeholder="Sala 2" {...register('endereco.complemento')} />
          </Campo>

          <Campo rotulo="Bairro" obrigatorio erro={errors.endereco?.bairro?.message} className="sm:col-span-3">
            <Input placeholder="Centro" {...register('endereco.bairro')} />
          </Campo>

          <Campo rotulo="Municipio" obrigatorio erro={errors.endereco?.municipio?.message} className="sm:col-span-4">
            <Input placeholder="Indaial" {...register('endereco.municipio')} />
          </Campo>

          <Campo rotulo="UF" obrigatorio erro={errors.endereco?.uf?.message} className="sm:col-span-2">
            <Controller
              control={control}
              name="endereco.uf"
              render={({ field }) => (
                <Select value={field.value || undefined} onValueChange={field.onChange}>
                  <SelectTrigger><SelectValue placeholder="UF" /></SelectTrigger>
                  <SelectContent>
                    {UFS.map((uf) => <SelectItem key={uf} value={uf}>{uf}</SelectItem>)}
                  </SelectContent>
                </Select>
              )}
            />
          </Campo>
        </div>
      </section>

      <Separator />

      {/* ------------------------------------------------ atividades */}
      <section className="space-y-3">
        <div>
          <h3 className="text-sm font-semibold">Atividades economicas</h3>
          <p className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <Info className="size-3.5" />
            Buscamos no catalogo replicado no nosso banco, nao na API externa.
          </p>
        </div>

        <Campo rotulo="CNAE principal" obrigatorio erro={errors.cnaePrincipal?.message}>
          <Controller
            control={control}
            name="cnaePrincipal"
            render={({ field }) => (
              <CnaeCombobox valor={field.value} onChange={field.onChange} invalido={Boolean(errors.cnaePrincipal)} />
            )}
          />
        </Campo>

        <Campo rotulo="CNAEs secundarios">
          <CnaesSecundarios
            codigos={cnaesSecundarios ?? []}
            cnaePrincipal={cnaePrincipal}
            onChange={(codigos) => setValue('cnaesSecundarios', codigos)}
          />
        </Campo>
      </section>

      <Separator />

      {/* ------------------------------------------------ representantes */}
      <section className="space-y-3">
        <div>
          <h3 className="text-sm font-semibold">Representantes legais</h3>
          <p className="text-xs text-muted-foreground">
            Pelo menos um representante com nome completo, CPF e telefone.
          </p>
        </div>

        <RepresentantesFields
          control={control}
          register={register}
          errors={errors}
          setValue={setValue as never}
          representantes={representantes ?? []}
        />
      </section>

      <Separator />

      <Campo rotulo="Observacoes" erro={errors.observacoes?.message}>
        <Textarea rows={2} placeholder="Anotacoes internas sobre este cadastro" {...register('observacoes')} />
      </Campo>

      <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <Button type="button" variant="outline" onClick={onCancelar} disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" disabled={enviando}>
          {enviando && <Loader2 className="size-4 animate-spin" />}
          {edicao ? 'Salvar alteracoes' : 'Cadastrar empresa'}
        </Button>
      </div>
    </form>
  )
}
