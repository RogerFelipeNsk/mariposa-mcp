import { Outlet } from 'react-router-dom'
import { Sidebar } from '@/components/layout/sidebar'

/** Estrutura da aplicacao: menu lateral fixo + area de conteudo rolavel. */
export function AppShell() {
  return (
    <div className="flex h-full min-h-screen bg-background">
      <Sidebar />
      <main className="flex-1 overflow-y-auto">
        <Outlet />
      </main>
    </div>
  )
}
