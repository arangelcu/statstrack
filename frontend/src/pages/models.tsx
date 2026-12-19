import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { DataTable } from '@/components/data-table/data-table'
import { SelectField, TextField } from '@/components/fields'
import { Button } from '@/components/ui/button'
import { PageTitle } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { api, type StatModel } from '@/lib/api'
import { errorMessage } from '@/lib/errors'

const PERIODICITIES = ['D', 'W', 'M', 'Q', 'A', 'E']

export default function ModelsPage() {
  const { t } = useTranslation()
  const qc = useQueryClient()
  const { data = [] } = useQuery({ queryKey: ['models'], queryFn: () => api.get<StatModel[]>('/api/models') })
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState({ code: '', name: '', periodicity: 'M', shape: 'GRID' })
  const [error, setError] = useState('')
  const create = useMutation({
    mutationFn: () => api.post('/api/models', form),
    onSuccess: () => { setOpen(false); void qc.invalidateQueries({ queryKey: ['models'] }) }, onError: (e) => setError(errorMessage(e, t)),
  })
  const cols: ColumnDef<StatModel>[] = [
    { header: t('common.code'), accessorKey: 'code' }, { header: t('common.name'), accessorKey: 'name' },
    { header: t('models.periodicity'), accessorKey: 'periodicity' },
    { header: t('models.shape'), accessorFn: (m) => t(`models.shape${m.shape}`) },
    { id: 'open', header: '', enableSorting: false, cell: ({ row }) => <Button asChild size="sm" variant="outline"><Link to={`/models/${row.original.id}`}>{t('common.edit')}</Link></Button> },
  ]
  return (<>
    <PageTitle actions={<Button onClick={() => setOpen(true)}>{t('models.new')}</Button>}>{t('models.title')}</PageTitle>
    <DataTable data={data} columns={cols} getRowId={(m) => String(m.id)} />
    <Dialog open={open} onOpenChange={setOpen} title={t('models.new')}>
      <form className="flex flex-col gap-3" onSubmit={(e) => { e.preventDefault(); create.mutate() }}>
        <TextField label={t('common.code')} value={form.code} onChange={(v) => setForm({ ...form, code: v })} required error={error} />
        <TextField label={t('common.name')} value={form.name} onChange={(v) => setForm({ ...form, name: v })} required />
        <SelectField label={t('models.periodicity')} value={form.periodicity} onChange={(v) => setForm({ ...form, periodicity: v })} options={PERIODICITIES.map((p) => ({ value: p, label: p }))} />
        <SelectField label={t('models.shape')} value={form.shape} onChange={(v) => setForm({ ...form, shape: v })} options={[{ value: 'GRID', label: t('models.shapeGRID') }, { value: 'RECORDS', label: t('models.shapeRECORDS') }]} />
        <div className="flex justify-end gap-2"><Button variant="outline" type="button" onClick={() => setOpen(false)}>{t('common.cancel')}</Button><Button type="submit">{t('common.create')}</Button></div>
      </form>
    </Dialog>
  </>)
}
