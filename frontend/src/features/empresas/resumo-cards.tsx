import { Building2, CalendarPlus, CircleCheck, CirclePause, Wallet } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { Card } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { formatarMoeda, formatarNumero } from '@/lib/format'
import { useResumoEmpresas } from '@/hooks/use-empresas'

interface MetricaProps {
  rotulo: string
  valor: string
  detalhe?: string
  icone: LucideIcon
  destaque?: 'primary' | 'success' | 'muted'
}

function Metrica({ rotulo, valor, detalhe, icone: Icone, destaque = 'muted' }: MetricaProps) {
  const cores = {
    primary: 'bg-primary/10 text-primary',
    success: 'bg-[var(--success)]/15 text-[var(--success)]',
    muted: 'bg-muted text-muted-foreground',
  }[destaque]

  return (
    <Card className="p-4">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <p className="truncate text-xs font-medium tracking-wide text-muted-foreground uppercase">
            {rotulo}
          </p>
          <p className="tabular text-2xl font-semibold">{valor}</p>
          {detalhe && <p className="truncate text-xs text-muted-foreground">{detalhe}</p>}
        </div>
        <span className={`flex size-9 shrink-0 items-center justify-center rounded-lg ${cores}`}>
          <Icone className="size-4" />
        </span>
      </div>
    </Card>
  )
}

/** Cabecalho de metricas da tela de empresas. */
export function ResumoCards() {
  const { data, isLoading } = useResumoEmpresas()

  if (isLoading || !data) {
    return (
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-[92px]" />
        ))}
      </div>
    )
  }

  const ufLider = data.topUfs[0]
  const cnaeLider = data.topCnaes[0]

  return (
    <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
      <Metrica
        rotulo="Empresas cadastradas"
        valor={formatarNumero(data.total)}
        detalhe={ufLider ? `${ufLider.chave} lidera com ${ufLider.quantidade}` : 'Nenhuma ainda'}
        icone={Building2}
        destaque="primary"
      />
      <Metrica
        rotulo="Ativas"
        valor={formatarNumero(data.ativas)}
        detalhe={`${data.percentualAtivas}% da base`}
        icone={CircleCheck}
        destaque="success"
      />
      <Metrica
        rotulo="Inativas"
        valor={formatarNumero(data.inativas)}
        detalhe={`${formatarNumero(data.ativasNaReceita)} ativas na Receita`}
        icone={CirclePause}
      />
      <Metrica
        rotulo="Novas (30 dias)"
        valor={formatarNumero(data.cadastradasUltimos30Dias)}
        detalhe={cnaeLider ? `Top CNAE: ${cnaeLider.rotulo}` : undefined}
        icone={CalendarPlus}
      />
      <Metrica
        rotulo="Capital social"
        valor={formatarMoeda(data.capitalSocialTotal)}
        detalhe={`${formatarNumero(data.totalRepresentantes)} representantes`}
        icone={Wallet}
      />
    </div>
  )
}
