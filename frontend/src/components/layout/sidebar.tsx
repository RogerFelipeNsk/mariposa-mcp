import { NavLink } from 'react-router-dom'
import { Building2, LayoutDashboard, Plug, Sparkles } from 'lucide-react'
import { cn } from '@/lib/utils'

const itens = [
  { para: '/empresas', rotulo: 'Empresas', icone: Building2 },
  { para: '/integracoes', rotulo: 'Integracoes', icone: Plug },
]

export function Sidebar() {
  return (
    <aside className="hidden w-60 shrink-0 flex-col border-r border-sidebar-border bg-sidebar md:flex">
      <div className="flex h-14 items-center gap-2 border-b border-sidebar-border px-4">
        <div className="flex size-7 items-center justify-center rounded-md bg-primary text-primary-foreground">
          <Sparkles className="size-4" />
        </div>
        <div className="leading-tight">
          <p className="text-sm font-semibold">Mariposa</p>
          <p className="text-[11px] text-muted-foreground">Cadastro de empresas</p>
        </div>
      </div>

      <nav className="flex-1 space-y-1 p-3">
        <p className="px-2 pb-1 text-[11px] font-medium tracking-wide text-muted-foreground uppercase">
          Menu
        </p>
        {itens.map(({ para, rotulo, icone: Icone }) => (
          <NavLink
            key={para}
            to={para}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-2.5 rounded-md px-2.5 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-primary/10 text-primary'
                  : 'text-sidebar-foreground hover:bg-accent hover:text-accent-foreground',
              )
            }
          >
            <Icone className="size-4" />
            {rotulo}
          </NavLink>
        ))}
      </nav>

      <div className="border-t border-sidebar-border p-3">
        <div className="flex items-start gap-2 rounded-md bg-muted/60 p-2.5 text-[11px] leading-relaxed text-muted-foreground">
          <LayoutDashboard className="mt-0.5 size-3.5 shrink-0" />
          <span>
            As mesmas operacoes estao disponiveis via MCP em <code className="font-mono">/mcp</code>.
          </span>
        </div>
      </div>
    </aside>
  )
}
