import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '@/lib/auth'
import EntitiesPage from '@/pages/entities'
import EntryPage from '@/pages/entry'
import InboxPage from '@/pages/inbox'
import Layout from '@/pages/layout'
import Login from '@/pages/login'
import AuditPage from '@/pages/audit'
import UsersPage from '@/pages/users'
import ModelDesigner from '@/pages/model-designer'
import ModelsPage from '@/pages/models'
import NomenclatorsPage from '@/pages/nomenclators'
import SummaryPage from '@/pages/summary'

const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false } } })

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route element={<Layout />}>
              <Route index element={<InboxPage />} />
              <Route path="entry/:periodId/:entityId" element={<EntryPage />} />
              <Route path="summary" element={<SummaryPage />} />
              <Route path="entities" element={<EntitiesPage />} />
              <Route path="nomenclators" element={<NomenclatorsPage />} />
              <Route path="users" element={<UsersPage />} />
              <Route path="audit" element={<AuditPage />} />
              <Route path="models" element={<ModelsPage />} />
              <Route path="models/:id" element={<ModelDesigner />} />
            </Route>
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  )
}
