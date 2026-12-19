import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DataTable } from '@/components/data-table/data-table'
import { SelectField, TextField } from '@/components/fields'
import { Form, FormFooter } from '@/components/form'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { FileButton } from '@/components/file-button'
import { Card, PageTitle } from '@/components/ui/card'
import { Panel } from '@/components/ui/panel'
import { api, type Nomenclator, type NomenclatorItem } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { errorMessage } from '@/lib/errors'

export default function NomenclatorsPage() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const admin = user?.role === 'ADMIN' || user?.role === 'SUPERADMIN' || user?.role === 'DESIGNER'
  const qc = useQueryClient()
  const [selected, setSelected] = useState<Nomenclator | null>(null)
  const [open, setOpen] = useState(false)
  const [itemOpen, setItemOpen] = useState(false)
  const [form, setForm] = useState({ code: '', name: '', structure: 'LINEAR' })
  const [item, setItem] = useState({ code: '', name: '', parentId: '' })
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const fail = (e: unknown) => setError(errorMessage(e, t))

  const noms = useQuery({ queryKey: ['nomenclators'], queryFn: () => api.get<Nomenclator[]>('/api/nomenclators') })
  const items = useQuery({ queryKey: ['items', selected?.id], enabled: !!selected, queryFn: () => api.get<NomenclatorItem[]>(`/api/nomenclators/${selected!.id}/items`) })
  const create = useMutation({ mutationFn: () => api.post('/api/nomenclators', form), onSuccess: () => { setOpen(false); setError(''); void qc.invalidateQueries({ queryKey: ['nomenclators'] }) }, onError: fail })
  const addItem = useMutation({
    mutationFn: () => api.post(`/api/nomenclators/${selected!.id}/items`, { code: item.code, name: item.name, parentId: item.parentId ? Number(item.parentId) : null }),
    onSuccess: () => { setItemOpen(false); setError(''); void qc.invalidateQueries({ queryKey: ['items', selected?.id] }) }, onError: fail,
  })
  const importItems = useMutation({
    mutationFn: (f: File) => api.upload<{ created: number; updated: number; skipped: string[] }>(`/api/nomenclators/${selected!.id}/import`, f),
    onSuccess: (r) => { setError(''); setInfo(t('import.result', { created: r.created, updated: r.updated, skipped: r.skipped.length }) + (r.skipped.length ? ` — ${r.skipped.slice(0, 5).join('; ')}` : '')); void qc.invalidateQueries({ queryKey: ['items', selected?.id] }) },
    onError: fail,
  })
  const removeItem = useMutation({ mutationFn: (id: number) => api.del(`/api/nomenclators/items/${id}`), onSuccess: () => qc.invalidateQueries({ queryKey: ['items', selected?.id] }), onError: fail })

  const nomCols: ColumnDef<Nomenclator>[] = [
    { header: t('common.code'), accessorKey: 'code' }, { header: t('common.name'), accessorKey: 'name' },
    { header: t('nomenclators.structure'), accessorFn: (n) => t(`nomenclators.${n.structure}`) },
    { id: 'open', header: '', enableSorting: false, cell: ({ row }) => <Button size="sm" variant="outline" onClick={() => setSelected(row.original)}>{t('nomenclators.items')}</Button> },
  ]
  const depth = (i: NomenclatorItem) => i.path.split('/').filter(Boolean).length - 1
  const itemCols: ColumnDef<NomenclatorItem>[] = [
    { header: t('common.name'), accessorKey: 'name', enableSorting: false, cell: ({ row }) => <span style={{ paddingLeft: depth(row.original) * 18 }}>{row.original.name}</span> },
    { header: t('common.code'), accessorKey: 'code' },
    ...(admin ? [{ id: 'del', header: '', enableSorting: false, cell: ({ row }: { row: { original: NomenclatorItem } }) => <Button size="icon" aria-label={t('common.delete')} onClick={() => removeItem.mutate(row.original.id)}><Trash2 size={14} /></Button> } as ColumnDef<NomenclatorItem>] : []),
  ]
  const panelOpen = open || itemOpen
  return (<>
    {!panelOpen && (<>
    <PageTitle count={noms.data?.length} actions={admin && <Button onClick={() => setOpen(true)}><Plus size={14} />{t('common.add')}</Button>}>{t('nomenclators.title')}</PageTitle>
    {error && <Notice kind="error">{error}</Notice>}
    <DataTable data={noms.data ?? []} columns={nomCols} getRowId={(n) => String(n.id)} />
    {selected && (
      <Card className="mt-6">
        <div className="mb-3 flex items-center justify-between"><h2 className="text-sm normal-case text-foreground">{selected.name}</h2>
          {admin && <div className="flex gap-2"><FileButton label={t('import.items')} onFile={(f) => importItems.mutate(f)} /><Button size="sm" onClick={() => setItemOpen(true)}><Plus size={14} />{t('common.add')}</Button></div>}</div>
        {info && <Notice kind="info">{info}</Notice>}
        <DataTable data={items.data ?? []} columns={itemCols} getRowId={(i) => String(i.id)} />
      </Card>)}
    </>)}
    <Panel open={open} onOpenChange={setOpen} notice={error && <Notice kind="error">{error}</Notice>} title={t('nomenclators.new')}>
      <Form onSubmit={() => create.mutate()}>
        <TextField label={t('common.code')} value={form.code} onChange={(v) => setForm({ ...form, code: v })} required />
        <TextField label={t('common.name')} value={form.name} onChange={(v) => setForm({ ...form, name: v })} required />
        <SelectField label={t('nomenclators.structure')} value={form.structure} onChange={(v) => setForm({ ...form, structure: v })} options={[{ value: 'LINEAR', label: t('nomenclators.LINEAR') }, { value: 'TREE', label: t('nomenclators.TREE') }]} />
        <FormFooter onCancel={() => setOpen(false)} />
      </Form>
    </Panel>
    <Panel open={itemOpen} onOpenChange={setItemOpen} notice={error && <Notice kind="error">{error}</Notice>} title={t('nomenclators.newItem')}>
      <Form onSubmit={() => addItem.mutate()}>
        <TextField label={t('common.code')} value={item.code} onChange={(v) => setItem({ ...item, code: v })} required />
        <TextField label={t('common.name')} value={item.name} onChange={(v) => setItem({ ...item, name: v })} required />
        {selected?.structure === 'TREE' && <SelectField label={t('entities.parent')} value={item.parentId} onChange={(v) => setItem({ ...item, parentId: v })} placeholder={t('entities.root')} options={(items.data ?? []).map((i) => ({ value: String(i.id), label: i.name }))} />}
        <FormFooter onCancel={() => setItemOpen(false)} />
      </Form>
    </Panel>
  </>)
}
