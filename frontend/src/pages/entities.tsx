import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { ConfirmDialog } from '@/components/confirm-dialog'
import { DataTable } from '@/components/data-table/data-table'
import { SelectField, TextField } from '@/components/fields'
import { Button } from '@/components/ui/button'
import { PageTitle } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { api, type Entity, type EntityType } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { errorMessage } from '@/lib/errors'

export default function EntitiesPage() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const admin = user?.role === 'ADMIN' || user?.role === 'SUPERADMIN'
  const qc = useQueryClient()
  const entities = useQuery({ queryKey: ['entities'], queryFn: () => api.get<Entity[]>('/api/entities') })
  const types = useQuery({ queryKey: ['entity-types'], queryFn: () => api.get<EntityType[]>('/api/entity-types') })
  const [open, setOpen] = useState(false)
  const [typeOpen, setTypeOpen] = useState(false)
  const [toDelete, setToDelete] = useState<Entity | null>(null)
  const [form, setForm] = useState({ code: '', name: '', typeId: '', parentId: '' })
  const [typeForm, setTypeForm] = useState({ code: '', name: '' })
  const [error, setError] = useState('')
  const refresh = () => { void qc.invalidateQueries({ queryKey: ['entities'] }); void qc.invalidateQueries({ queryKey: ['entity-types'] }) }
  const fail = (e: unknown) => setError(errorMessage(e, t))

  const create = useMutation({
    mutationFn: () => api.post('/api/entities', { code: form.code, name: form.name, typeId: Number(form.typeId), parentId: form.parentId ? Number(form.parentId) : null }),
    onSuccess: () => { setOpen(false); setError(''); refresh() }, onError: fail,
  })
  const createType = useMutation({ mutationFn: () => api.post('/api/entity-types', typeForm), onSuccess: () => { setTypeOpen(false); setError(''); refresh() }, onError: fail })
  const remove = useMutation({ mutationFn: (id: number) => api.del(`/api/entities/${id}`), onSuccess: refresh, onError: fail })
  const typeName = (id: number) => types.data?.find((x) => x.id === id)?.name ?? ''

  const cols: ColumnDef<Entity>[] = [
    { header: t('common.name'), accessorKey: 'name', enableSorting: false, cell: ({ row }) => <span style={{ paddingLeft: row.original.level * 18 }}>{row.original.name}</span> },
    { header: t('common.code'), accessorKey: 'code' },
    { header: t('common.type'), accessorFn: (e) => typeName(e.typeId) },
    ...(admin ? [{ id: 'del', header: '', enableSorting: false, cell: ({ row }: { row: { original: Entity } }) => (
      <Button variant="ghost" size="sm" onClick={() => setToDelete(row.original)}>{t('common.delete')}</Button>) } as ColumnDef<Entity>] : []),
  ]
  return (<>
    <PageTitle actions={admin && <><Button variant="outline" onClick={() => setTypeOpen(true)}>{t('entities.newType')}</Button><Button onClick={() => setOpen(true)}>{t('entities.new')}</Button></>}>{t('entities.title')}</PageTitle>
    {error && <p role="alert" className="mb-2 text-sm text-destructive">{error}</p>}
    <DataTable data={entities.data ?? []} columns={cols} getRowId={(e) => String(e.id)} />

    <Dialog open={open} onOpenChange={setOpen} title={t('entities.new')}>
      <form className="flex flex-col gap-3" onSubmit={(e) => { e.preventDefault(); create.mutate() }}>
        <TextField label={t('common.code')} value={form.code} onChange={(v) => setForm({ ...form, code: v })} required />
        <TextField label={t('common.name')} value={form.name} onChange={(v) => setForm({ ...form, name: v })} required />
        <SelectField label={t('common.type')} value={form.typeId} onChange={(v) => setForm({ ...form, typeId: v })} placeholder={t('common.select')} options={(types.data ?? []).map((x) => ({ value: String(x.id), label: x.name }))} />
        <SelectField label={t('entities.parent')} value={form.parentId} onChange={(v) => setForm({ ...form, parentId: v })} placeholder={t('entities.root')} options={(entities.data ?? []).map((x) => ({ value: String(x.id), label: `${'— '.repeat(x.level)}${x.name}` }))} />
        <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setOpen(false)}>{t('common.cancel')}</Button><Button type="submit" disabled={!form.typeId}>{t('common.create')}</Button></div>
      </form>
    </Dialog>
    <Dialog open={typeOpen} onOpenChange={setTypeOpen} title={t('entities.newType')}>
      <form className="flex flex-col gap-3" onSubmit={(e) => { e.preventDefault(); createType.mutate() }}>
        <TextField label={t('common.code')} value={typeForm.code} onChange={(v) => setTypeForm({ ...typeForm, code: v })} required />
        <TextField label={t('common.name')} value={typeForm.name} onChange={(v) => setTypeForm({ ...typeForm, name: v })} required />
        <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setTypeOpen(false)}>{t('common.cancel')}</Button><Button type="submit">{t('common.create')}</Button></div>
      </form>
    </Dialog>
    <ConfirmDialog open={!!toDelete} onOpenChange={(o) => !o && setToDelete(null)} title={toDelete?.name ?? ''} destructive onConfirm={() => toDelete && remove.mutate(toDelete.id)} />
  </>)
}
