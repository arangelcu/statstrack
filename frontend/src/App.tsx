import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from '@/lib/auth'
import EntitiesPage from '@/pages/entities'
import EntryPage from '@/pages/entry'
import InboxPage from '@/pages/inbox'
import Layout from '@/pages/layout'
import Login from '@/pages/login'
import AuditPage from '@/pages/audit'
import ProfilePage from '@/pages/profile'
import UsersPage from '@/pages/users'
import ModelDesigner from '@/pages/model-designer'
import { BusyMask } from '@/components/busy-mask'
import { Toaster } from '@/components/toaster'
import ModelsPage from '@/pages/models'
import NomenclatorsPage from '@/pages/nomenclators'
import SummaryPage from '@/pages/summary'

const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false } } })

/** Administrators and model designers. */
function DesignerOnly({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  return user && ['ADMIN', 'SUPERADMIN', 'DESIGNER'].includes(user.role) ? <>{children}</> : <Navigate to="/" replace />
}

function AdminOnly({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  return user && (user.role === 'ADMIN' || user.role === 'SUPERADMIN') ? <>{children}</> : <Navigate to="/" replace />
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <Toaster />
        <BusyMask />
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route element={<Layout />}>
              <Route index element={<InboxPage />} />
              <Route path="entry/:periodId/:entityId" element={<EntryPage />} />
              <Route path="summary" element={<SummaryPage />} />
              <Route path="entities" element={<EntitiesPage />} />
              <Route path="nomenclators" element={<NomenclatorsPage />} />
              <Route path="users" element={<AdminOnly><UsersPage /></AdminOnly>} />
              <Route path="profile" element={<ProfilePage />} />
              <Route path="audit" element={<AdminOnly><AuditPage /></AdminOnly>} />
              <Route path="models" element={<DesignerOnly><ModelsPage /></DesignerOnly>} />
              <Route path="models/:id" element={<DesignerOnly><ModelDesigner /></DesignerOnly>} />
            </Route>
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  )
}
