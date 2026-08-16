import type { ReactNode } from 'react'
import { Label } from '@/components/ui/label'
import { cn } from '@/lib/utils'

interface CampoProps {
  rotulo: string
  htmlFor?: string
  erro?: string
  dica?: string
  obrigatorio?: boolean
  className?: string
  children: ReactNode
}

/** Wrapper de campo: rotulo + controle + mensagem de erro, com espacamento consistente. */
export function Campo({ rotulo, htmlFor, erro, dica, obrigatorio, className, children }: CampoProps) {
  return (
    <div className={cn('space-y-1.5', className)}>
      <Label htmlFor={htmlFor}>
        {rotulo}
        {obrigatorio && <span className="text-destructive">*</span>}
      </Label>
      {children}
      {erro ? (
        <p className="text-xs font-medium text-destructive">{erro}</p>
      ) : dica ? (
        <p className="text-xs text-muted-foreground">{dica}</p>
      ) : null}
    </div>
  )
}
