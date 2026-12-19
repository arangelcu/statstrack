import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DataTable } from '@/components/data-table/data-table'
import { SelectField, TextField } from '@/components/fields'
import { Form, FormFooter } from '@/components/form'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { PageTitle } from '@/components/ui/card'
import { Switch } from '@/components/ui/switch'
import { Panel } from '@/components/ui/panel'
import { api, type Entity, type Role } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { errorMessage } from '@/lib/errors'

type ScopeRole = 'REPORTER' | 'REVIEWER' | 'VIEWER'
interface Scope { entityId: number; scopeRole: ScopeRole; includeDescendants: boolean }
interface AdminUser { id: number; username: string; displayName: string; email: string | null; role: Role; active: boolean; scopes: Scope[] }
interface UserForm { id: number | null; username: string; displayName: string; email: string; role: Role; password: string; active: boolean; scopes: Scope[] }

const EMPTY: UserForm = { id: null, username: '', displayName: '', email: '', role: 'REPORTER', password: '', active: true, scopes: [] }
const ROLES: Role[] = ['ADMIN', 'DESIGNER', 'REPORTER', 'VIEWER']
const SCOPE_ROLES: ScopeRole[] = ['REPORTER', 'REVIEWER', 'VIEWER']

export default function UsersPage() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const superadmin = user?.role === 'SUPERADMIN'
  const qc = useQueryClient()
  const users = useQuery({ queryKey: ['users'], queryFn: () => api.get<AdminUser[]>('/api/users') })
  const entities = useQuery({ queryKey: ['entities'], queryFn: () => api.get<Entity[]>('/api/entities') })
  const [form, setForm] = useState<UserForm | null>(null)
  const [tenantOpen, setTenantOpen] = useState(false)
  const [tenant, setTenant] = useState({ code: '', name: '', adminUsername: '', adminPassword: '' })
  const [error, setError] = useState('')
  const fail = (e: unknown) => setError(errorMessage(e, t))
  const entityName = (id: number) => entities.data?.find((e) => e.id === id)?.name ?? id

  const save = useMutation({
    mutationFn: (f: UserForm) => {
      const body = { username: f.username, displayName: f.displayName, email: f.email || null, role: f.role, password: f.password || null, active: f.active, scopes: f.scopes }
      return f.id ? api.put(`/api/users/${f.id}`, body) : api.post('/api/users', body)
    },
    onSuccess: () => { setForm(null); setError(''); void qc.invalidateQueries({ queryKey: ['users'] }) }, onError: fail,
  })
  const createTenant = useMutation({
    mutationFn: () => api.post('/api/tenants', tenant),
    onSuccess: () => { setTenantOpen(false); setError(''); setTenant({ code: '', name: '', adminUsername: '', adminPassword: '' }) }, onError: fail,
  })

  const cols: ColumnDef<AdminUser>[] = [
    { header: t('users.username'), accessorKey: 'username' },
    { header: t('common.name'), accessorKey: 'displayName' },
    { header: t('users.role'), accessorFn: (u) => t(`roles.${u.role}`) },
    { header: t('users.scopes'), enableSorting: false, accessorFn: (u) => u.scopes.map((s) => `${t(`scopeRoles.${s.scopeRole}`)} · ${entityName(s.entityId)}${s.includeDescendants ? ' ⤵' : ''}`).join(', ') },
    { header: t('users.active'), enableSorting: false, cell: ({ row }) => <Switch checked={row.original.active} label={row.original.active ? t('status.active') : t('status.inactive')} /> },
    { id: 'edit', header: '', enableSorting: false, cell: ({ row }) => (
      <Button size="icon" aria-label={t('common.edit')} onClick={() => setForm({ id: row.original.id, username: row.original.username, displayName: row.original.displayName,
        email: row.original.email ?? '', role: row.original.role, password: '', active: row.original.active, scopes: row.original.scopes })}><Pencil size={14} /></Button>) },
  ]
  const setScope = (i: number, patch: Partial<Scope>) => form && setForm({ ...form, scopes: form.scopes.map((s, j) => (j === i ? { ...s, ...patch } : s)) })
  const needsScopes = form && form.role !== 'ADMIN' && form.role !== 'SUPERADMIN'

  const panelOpen = !!form || tenantOpen
  return (<>
    {!panelOpen && (<>
    <PageTitle count={users.data?.length} actions={<>
      {superadmin && <Button variant="outline" onClick={() => setTenantOpen(true)}><Plus size={14} />{t('users.newTenant')}</Button>}
      <Button onClick={() => setForm(EMPTY)}><Plus size={14} />{t('common.add')}</Button></>}>{t('users.title')}</PageTitle>
    {error && <Notice kind="error">{error}</Notice>}
    <DataTable data={users.data ?? []} columns={cols} getRowId={(u) => String(u.id)} />

    </>)}
    <Panel open={!!form} onOpenChange={(o) => !o && setForm(null)} notice={error && <Notice kind="error">{error}</Notice>} title={form?.id ? t('users.edit') : t('users.new')}>
      {form && <Form onSubmit={() => save.mutate(form)}>
        <TextField label={t('users.username')} value={form.username} onChange={(v) => setForm({ ...form, username: v })} required disabled={!!form.id} />
        <TextField label={t('common.name')} value={form.displayName} onChange={(v) => setForm({ ...form, displayName: v })} required />
        <TextField label={t('users.email')} value={form.email} onChange={(v) => setForm({ ...form, email: v })} />
        <SelectField label={t('users.role')} hint={form.role === 'DESIGNER' ? t('users.designerHint') : undefined} value={form.role} onChange={(v) => setForm({ ...form, role: v as Role })} options={ROLES.map((r) => ({ value: r, label: t(`roles.${r}`) }))} />
        <TextField label={t('users.password')} type="password" value={form.password} onChange={(v) => setForm({ ...form, password: v })} required={!form.id} hint={form.id ? t('users.passwordKeep') : t('users.passwordHint')} />
        <Switch checked={form.active} onChange={(v) => setForm({ ...form, active: v })} label={form.active ? t('status.active') : t('status.inactive')} />
        {needsScopes && <div className="flex flex-col gap-2">
          <div className="flex items-center justify-between"><h3 className="text-sm font-semibold">{t('users.scopes')}</h3>
            <Button type="button" size="sm" variant="outline" onClick={() => setForm({ ...form, scopes: [...form.scopes, { entityId: entities.data?.[0]?.id ?? 0, scopeRole: 'REPORTER', includeDescendants: false }] })}><Plus size={14} />{t('users.addScope')}</Button></div>
          {form.scopes.map((s, i) => (
            <div key={i} className="flex items-end gap-2">
              <SelectField className="flex-1" label={t('users.entity')} value={String(s.entityId)} onChange={(v) => setScope(i, { entityId: Number(v) })}
                options={(entities.data ?? []).map((x) => ({ value: String(x.id), label: `${'— '.repeat(x.level)}${x.name}` }))} />
              <SelectField label={t('users.scopeRole')} value={s.scopeRole} onChange={(v) => setScope(i, { scopeRole: v as ScopeRole })} options={SCOPE_ROLES.map((r) => ({ value: r, label: t(`scopeRoles.${r}`) }))} />
              <label className="flex items-center gap-1 pb-2 text-sm"><input type="checkbox" checked={s.includeDescendants} onChange={(e) => setScope(i, { includeDescendants: e.target.checked })} />{t('users.descendants')}</label>
              <Button type="button" size="icon" aria-label={t('common.delete')} onClick={() => setForm({ ...form, scopes: form.scopes.filter((_, j) => j !== i) })}><Trash2 size={14} /></Button>
            </div>))}
        </div>}
        <FormFooter onCancel={() => setForm(null)} />
      </Form>}
    </Panel>
    <Panel open={tenantOpen} onOpenChange={setTenantOpen} notice={error && <Notice kind="error">{error}</Notice>} title={t('users.newTenant')}>
      <Form onSubmit={() => createTenant.mutate()}>
        <TextField label={t('common.code')} value={tenant.code} onChange={(v) => setTenant({ ...tenant, code: v })} required hint="a-z, 0-9, -" />
        <TextField label={t('common.name')} value={tenant.name} onChange={(v) => setTenant({ ...tenant, name: v })} required />
        <TextField label={t('users.adminUsername')} value={tenant.adminUsername} onChange={(v) => setTenant({ ...tenant, adminUsername: v })} required />
        <TextField label={t('users.password')} type="password" value={tenant.adminPassword} onChange={(v) => setTenant({ ...tenant, adminPassword: v })} required hint={t('users.passwordHint')} />
        <FormFooter onCancel={() => setTenantOpen(false)} />
      </Form>
    </Panel>
  </>)
}
