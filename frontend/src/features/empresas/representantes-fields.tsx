import { useFieldArray, type Control, type UseFormRegister, type FieldErrors } from 'react-hook-form'
import { Plus, Star, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Separator } from '@/components/ui/separator'
import { Campo } from '@/features/empresas/campo'
import { mascaraCpf, mascaraTelefone } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { EmpresaFormValues } from '@/schemas/empresa'

interface RepresentantesFieldsProps {
  control: Control<EmpresaFormValues>
  register: UseFormRegister<EmpresaFormValues>
  errors: FieldErrors<EmpresaFormValues>
  setValue: (campo: `representantes.${number}.${'cpf' | 'telefone' | 'principal'}`, valor: never) => void
  representantes: EmpresaFormValues['representantes']
}

/**
 * Lista dinamica de representantes legais.
 *
 * A regra "pelo menos um" e "no maximo um principal" vem do agregado no backend;
 * aqui apenas a espelhamos na UI para o usuario nao descobrir o erro so no submit.
 */
export function RepresentantesFields({
  control,
  register,
  errors,
  setValue,
  representantes,
}: RepresentantesFieldsProps) {
  const { fields, append, remove } = useFieldArray({ control, name: 'representantes' })

  const definirPrincipal = (indice: number) => {
    representantes.forEach((_, i) => {
      setValue(`representantes.${i}.principal`, (i === indice) as never)
    })
  }

  return (
    <div className="space-y-3">
      {fields.map((field, indice) => {
        const erro = errors.representantes?.[indice]
        const ehPrincipal = representantes[indice]?.principal

        return (
          <div
            key={field.id}
            className={cn(
              'rounded-lg border p-3',
              ehPrincipal ? 'border-primary/40 bg-primary/[0.03]' : 'border-border',
            )}
          >
            <div className="mb-3 flex items-center justify-between gap-2">
              <button
                type="button"
                onClick={() => definirPrincipal(indice)}
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-xs font-medium transition-colors',
                  ehPrincipal
                    ? 'bg-primary/10 text-primary'
                    : 'text-muted-foreground hover:bg-accent hover:text-accent-foreground',
                )}
              >
                <Star className={cn('size-3.5', ehPrincipal && 'fill-current')} />
                {ehPrincipal ? 'Contato principal' : 'Definir como principal'}
              </button>

              {fields.length > 1 && (
                <Button
                  type="button"
                  variant="ghost"
                  size="icon"
                  className="size-7 text-muted-foreground hover:text-destructive"
                  onClick={() => remove(indice)}
                  aria-label="Remover representante"
                >
                  <Trash2 className="size-4" />
                </Button>
              )}
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <Campo rotulo="Nome completo" obrigatorio erro={erro?.nomeCompleto?.message} className="sm:col-span-2">
                <Input placeholder="Roger Felipe Pereira" {...register(`representantes.${indice}.nomeCompleto`)} />
              </Campo>

              <Campo rotulo="CPF" obrigatorio erro={erro?.cpf?.message}>
                <Input
                  placeholder="000.000.000-00"
                  inputMode="numeric"
                  {...register(`representantes.${indice}.cpf`, {
                    onChange: (e) => setValue(`representantes.${indice}.cpf`, mascaraCpf(e.target.value) as never),
                  })}
                />
              </Campo>

              <Campo rotulo="Telefone" obrigatorio erro={erro?.telefone?.message}>
                <Input
                  placeholder="(47) 99999-8888"
                  inputMode="numeric"
                  {...register(`representantes.${indice}.telefone`, {
                    onChange: (e) =>
                      setValue(`representantes.${indice}.telefone`, mascaraTelefone(e.target.value) as never),
                  })}
                />
              </Campo>

              <Campo rotulo="E-mail" erro={erro?.email?.message}>
                <Input type="email" placeholder="contato@empresa.com.br" {...register(`representantes.${indice}.email`)} />
              </Campo>

              <Campo rotulo="Cargo" erro={erro?.cargo?.message}>
                <Input placeholder="Socio-Administrador" {...register(`representantes.${indice}.cargo`)} />
              </Campo>
            </div>
          </div>
        )
      })}

      {typeof errors.representantes?.message === 'string' && (
        <p className="text-xs font-medium text-destructive">{errors.representantes.message}</p>
      )}

      <Separator />

      <Button
        type="button"
        variant="outline"
        size="sm"
        onClick={() =>
          append({ nomeCompleto: '', cpf: '', telefone: '', email: '', cargo: undefined, principal: false })
        }
      >
        <Plus className="size-4" />
        Adicionar representante
      </Button>
    </div>
  )
}
