import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useParams } from 'react-router-dom'
import { DateField, SelectField, TextField } from '@/components/fields'
import { Button } from '@/components/ui/button'
import { Card, PageTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { api, type Entity, type Period, type StatModel } from '@/lib/api'
import { errorMessage } from '@/lib/errors'

interface RowSpec { code: string; name: string; unit: string; parentCode: string; aggregation: string }
interface ColSpec { code: string; name: string; formula: string }
interface Structure { versionId: number; number: number; status: 'DRAFT' | 'PUBLISHED'
  rows: { id: number; parentId: number | null; code: string; name: string; unit: string | null; aggregation: string }[]
  columns: { code: string; name: string; formula: string | null }[] }
interface Assignment { id: number; entityId: number; mode: 'SELF' | 'DESCENDANTS' }

const AGGS = ['SUM', 'AVG', 'MIN', 'MAX', 'NONE']

export default function ModelDesigner() {
  const { t } = useTranslation()
  const { id } = useParams()
  const qc = useQueryClient()
  const [msg, setMsg] = useState('')
  const model = useQuery({ queryKey: ['model', id], queryFn: () => api.get<StatModel>(`/api/models/${id}`) })
  const structure = useQuery({ queryKey: ['structure', id], retry: false, queryFn: () => api.get<Structure>(`/api/models/${id}/structure`) })
  const entities = useQuery({ queryKey: ['entities'], queryFn: () => api.get<Entity[]>('/api/entities') })
  const periods = useQuery({ queryKey: ['periods', id], queryFn: () => api.get<Period[]>(`/api/models/${id}/periods`) })
  const assignments = useQuery({ queryKey: ['assignments', id], queryFn: () => api.get<Assignment[]>(`/api/models/${id}/assignments`) })

  const [rows, setRows] = useState<RowSpec[]>([])
  const [cols, setCols] = useState<ColSpec[]>([])
  useEffect(() => {
    const s = structure.data
    if (!s) return
    const codeById = new Map(s.rows.map((r) => [r.id, r.code]))
    setRows(s.rows.map((r) => ({ code: r.code, name: r.name, unit: r.unit ?? '', parentCode: r.parentId ? codeById.get(r.parentId) ?? '' : '', aggregation: r.aggregation })))
    setCols(s.columns.map((c) => ({ code: c.code, name: c.name, formula: c.formula ?? '' })))
  }, [structure.data])

  const fail = (e: unknown) => setMsg(errorMessage(e, t))
  const save = useMutation({
    mutationFn: () => api.put<Structure>(`/api/models/${id}/structure`, {
      rows: rows.map((r) => ({ ...r, unit: r.unit || null, parentCode: r.parentCode || null })),
      columns: cols.map((c) => ({ ...c, formula: c.formula || null })),
    }),
    onSuccess: () => { setMsg(t('entry.saved')); void qc.invalidateQueries({ queryKey: ['structure', id] }) }, onError: fail,
  })
  const publish = useMutation({ mutationFn: () => api.post(`/api/models/${id}/publish`), onSuccess: () => { setMsg(''); void qc.invalidateQueries({ queryKey: ['structure', id] }) }, onError: fail })

  const [assign, setAssign] = useState({ entityId: '', mode: 'DESCENDANTS' })
  const doAssign = useMutation({ mutationFn: () => api.post(`/api/models/${id}/assignments`, { entityId: Number(assign.entityId), mode: assign.mode }), onSuccess: () => qc.invalidateQueries({ queryKey: ['assignments', id] }), onError: fail })
  const unassign = useMutation({ mutationFn: (aid: number) => api.del(`/api/models/assignments/${aid}`), onSuccess: () => qc.invalidateQueries({ queryKey: ['assignments', id] }) })

  const [period, setPeriod] = useState({ label: '', startDate: '', endDate: '', dueDate: '' })
  const openPeriod = useMutation({ mutationFn: () => api.post(`/api/models/${id}/periods`, { ...period, dueDate: period.dueDate || null }), onSuccess: () => qc.invalidateQueries({ queryKey: ['periods', id] }), onError: fail })
  const closePeriod = useMutation({ mutationFn: (pid: number) => api.put(`/api/models/periods/${pid}/close`), onSuccess: () => qc.invalidateQueries({ queryKey: ['periods', id] }) })

  const entityName = (eid: number) => entities.data?.find((e) => e.id === eid)?.name ?? eid
  const s = structure.data
  return (<>
    <PageTitle actions={<>
      <Button variant="outline" onClick={() => save.mutate()}>{t('common.save')}</Button>
      <Button disabled={s?.status !== 'DRAFT'} onClick={() => publish.mutate()}>{t('models.publish')}</Button>
    </>}>{model.data?.name} {s && <span className="ml-2 rounded bg-muted px-2 py-0.5 text-sm">{t('models.version', { n: s.number })} · {t(`status.${s.status}`)}</span>}</PageTitle>
    {msg && <p role="alert" className="mb-3 text-sm text-destructive">{msg}</p>}

    <Card className="mb-4">
      <div className="mb-2 flex items-center justify-between"><h2 className="font-semibold">{t('models.rows')}</h2>
        <Button size="sm" variant="outline" onClick={() => setRows([...rows, { code: '', name: '', unit: '', parentCode: '', aggregation: 'SUM' }])}><Plus size={14} />{t('models.addRow')}</Button></div>
      <div className="flex flex-col gap-2">{rows.map((r, i) => (
        <div key={i} className="grid grid-cols-[8rem_1fr_6rem_8rem_6rem_2rem] gap-2">
          <Input placeholder={t('common.code')} value={r.code} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, code: e.target.value } : x))} />
          <Input placeholder={t('common.name')} value={r.name} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, name: e.target.value } : x))} />
          <Input placeholder={t('common.unit')} value={r.unit} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, unit: e.target.value } : x))} />
          <Input placeholder={t('models.parentCode')} value={r.parentCode} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, parentCode: e.target.value } : x))} />
          <select className="rounded-md border border-border bg-card px-1 text-sm" value={r.aggregation} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, aggregation: e.target.value } : x))}>{AGGS.map((a) => <option key={a}>{a}</option>)}</select>
          <Button size="icon" variant="ghost" aria-label={t('common.delete')} onClick={() => setRows(rows.filter((_, j) => j !== i))}><Trash2 size={14} /></Button>
        </div>))}</div>
    </Card>

    <Card className="mb-4">
      <div className="mb-2 flex items-center justify-between"><h2 className="font-semibold">{t('models.columns')}</h2>
        <Button size="sm" variant="outline" onClick={() => setCols([...cols, { code: '', name: '', formula: '' }])}><Plus size={14} />{t('models.addColumn')}</Button></div>
      <div className="flex flex-col gap-2">{cols.map((c, i) => (
        <div key={i} className="grid grid-cols-[8rem_1fr_1fr_2rem] gap-2">
          <Input placeholder={t('common.code')} value={c.code} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, code: e.target.value } : x))} />
          <Input placeholder={t('common.name')} value={c.name} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, name: e.target.value } : x))} />
          <Input placeholder={`${t('models.formula')}: [REAL] / [PLAN] * 100`} value={c.formula} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, formula: e.target.value } : x))} />
          <Button size="icon" variant="ghost" aria-label={t('common.delete')} onClick={() => setCols(cols.filter((_, j) => j !== i))}><Trash2 size={14} /></Button>
        </div>))}</div>
    </Card>

    <div className="grid gap-4 md:grid-cols-2">
      <Card>
        <h2 className="mb-2 font-semibold">{t('models.assignments')}</h2>
        <ul className="mb-3 text-sm">{(assignments.data ?? []).map((a) => (
          <li key={a.id} className="flex items-center justify-between border-b border-border py-1">{entityName(a.entityId)} · {t(`models.${a.mode}`)}
            <Button size="sm" variant="ghost" onClick={() => unassign.mutate(a.id)}>{t('common.delete')}</Button></li>))}</ul>
        <div className="flex items-end gap-2">
          <SelectField className="flex-1" label={t('common.entity')} value={assign.entityId} onChange={(v) => setAssign({ ...assign, entityId: v })} placeholder={t('common.select')} options={(entities.data ?? []).map((e) => ({ value: String(e.id), label: `${'— '.repeat(e.level)}${e.name}` }))} />
          <SelectField label={t('models.mode')} value={assign.mode} onChange={(v) => setAssign({ ...assign, mode: v })} options={[{ value: 'SELF', label: t('models.SELF') }, { value: 'DESCENDANTS', label: t('models.DESCENDANTS') }]} />
          <Button disabled={!assign.entityId} onClick={() => doAssign.mutate()}>{t('models.assign')}</Button>
        </div>
      </Card>
      <Card>
        <h2 className="mb-2 font-semibold">{t('models.periods')}</h2>
        <ul className="mb-3 text-sm">{(periods.data ?? []).map((p) => (
          <li key={p.id} className="flex items-center justify-between border-b border-border py-1">{p.label} · {t(`status.${p.status}`)}
            {p.status === 'OPEN' && <Button size="sm" variant="ghost" onClick={() => closePeriod.mutate(p.id)}>{t('models.closePeriod')}</Button>}</li>))}</ul>
        <div className="grid grid-cols-2 gap-2">
          <TextField label={t('models.label')} value={period.label} onChange={(v) => setPeriod({ ...period, label: v })} />
          <DateField label={t('models.due')} value={period.dueDate} onChange={(v) => setPeriod({ ...period, dueDate: v })} />
          <DateField label={t('models.start')} value={period.startDate} onChange={(v) => setPeriod({ ...period, startDate: v })} />
          <DateField label={t('models.end')} value={period.endDate} onChange={(v) => setPeriod({ ...period, endDate: v })} />
        </div>
        <Button className="mt-2" disabled={!period.label || !period.startDate || !period.endDate} onClick={() => openPeriod.mutate()}>{t('models.openPeriod')}</Button>
      </Card>
    </div>
  </>)
}
