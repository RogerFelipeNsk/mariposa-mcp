import { Navigate, Route, Routes } from 'react-router-dom'
import { AppShell } from '@/components/layout/app-shell'
import { EmpresasPage } from '@/features/empresas/empresas-page'
import { IntegracoesPage } from '@/features/integracoes/integracoes-page'

export default function App() {
  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route index element={<Navigate to="/empresas" replace />} />
        <Route path="/empresas" element={<EmpresasPage />} />
        <Route path="/integracoes" element={<IntegracoesPage />} />
        <Route path="*" element={<Navigate to="/empresas" replace />} />
      </Route>
    </Routes>
  )
}
