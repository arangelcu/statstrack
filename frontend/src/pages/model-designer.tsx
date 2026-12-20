import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, ChevronLeft, ChevronRight, Plus, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router-dom'
import { DateField, SelectField, TextField } from '@/components/fields'
import { Button } from '@/components/ui/button'
import { Card, PageTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Notice } from '@/components/ui/notice'
import { api, type Entity, type Nomenclator, type NomenclatorItem, type Period, type StatModel } from '@/lib/api'
import { errorMessage } from '@/lib/errors'
import { cn } from '@/lib/utils'

const STEPS = ['design', 'publish', 'assign', 'periods'] as const

interface RowSpec { code: string; name: string; unit: string; parentCode: string; aggregation: string }
interface ColSpec { code: string; name: string; formula: string; accumulateOf: string; accumulateScope: string; dataType: string }
interface Structure { versionId: number; number: number; status: 'DRAFT' | 'PUBLISHED'
  rows: { id: number; parentId: number | null; code: string; name: string; unit: string | null; aggregation: string }[]
  columns: { code: string; name: string; formula: string | null; accumulateOf: string | null; accumulateScope: string | null; dataType: string }[] }
interface Assignment { id: number; entityId: number; mode: 'SELF' | 'DESCENDANTS' }

const AGGS = ['SUM', 'AVG', 'MIN', 'MAX', 'NONE']

export default function ModelDesigner() {
  const { t } = useTranslation()
  const { id } = useParams()
  const qc = useQueryClient()
  const [msg, setMsg] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const model = useQuery({ queryKey: ['model', id], queryFn: () => api.get<StatModel>(`/api/models/${id}`) })
  const structure = useQuery({ queryKey: ['structure', id], retry: false, queryFn: () => api.get<Structure>(`/api/models/${id}/structure`) })
  const entities = useQuery({ queryKey: ['entities'], queryFn: () => api.get<Entity[]>('/api/entities') })
  const periods = useQuery({ queryKey: ['periods', id], queryFn: () => api.get<Period[]>(`/api/models/${id}/periods`) })
  const assignments = useQuery({ queryKey: ['assignments', id], queryFn: () => api.get<Assignment[]>(`/api/models/${id}/assignments`) })

  const noms = useQuery({ queryKey: ['nomenclators'], queryFn: () => api.get<Nomenclator[]>('/api/nomenclators') })
  const units = useQuery({ queryKey: ['units', noms.data?.find((n) => n.code === 'UNITS')?.id], enabled: !!noms.data?.some((n) => n.code === 'UNITS'),
    queryFn: () => api.get<NomenclatorItem[]>(`/api/nomenclators/${noms.data!.find((n) => n.code === 'UNITS')!.id}/items`) })
  const [nomId, setNomId] = useState('')
  const [rows, setRows] = useState<RowSpec[]>([])
  const [cols, setCols] = useState<ColSpec[]>([])
  useEffect(() => {
    const s = structure.data
    if (!s) return
    const codeById = new Map(s.rows.map((r) => [r.id, r.code]))
    setRows(s.rows.map((r) => ({ code: r.code, name: r.name, unit: r.unit ?? '', parentCode: r.parentId ? codeById.get(r.parentId) ?? '' : '', aggregation: r.aggregation })))
    setCols(s.columns.map((c) => ({ code: c.code, name: c.name, formula: c.formula ?? '', accumulateOf: c.accumulateOf ?? '', accumulateScope: c.accumulateScope ?? 'YEAR', dataType: c.dataType ?? 'NUMBER' })))
  }, [structure.data])

  const fail = (e: unknown) => setMsg({ kind: 'error', text: errorMessage(e, t) })
  /** Catches blank or repeated codes before the server does, naming the offending one. */
  const validate = (): string | null => {
    for (const [list, key] of [[rows, 'rows'], [cols, 'columns']] as const) {
      const seen = new Set<string>()
      for (const x of list) {
        if (!x.code.trim() || !x.name.trim()) return t('models.blankCodeName', { part: t(`models.${key}`) })
        if (seen.has(x.code.trim())) return t('models.duplicateCode', { code: x.code.trim() })
        seen.add(x.code.trim())
      }
    }
    return null
  }
  const save = useMutation({
    mutationFn: () => api.put<Structure>(`/api/models/${id}/structure`, {
      rows: rows.map((r) => ({ ...r, unit: r.unit || null, parentCode: r.parentCode || null })),
      columns: cols.map((c) => ({ ...c, formula: c.formula || null, accumulateOf: c.accumulateOf || null, accumulateScope: c.accumulateOf ? c.accumulateScope : null, dataType: c.dataType })),
    }),
    onSuccess: () => { setMsg({ kind: 'success', text: t('entry.saved') }); void qc.invalidateQueries({ queryKey: ['structure', id] }) }, onError: fail,
  })
  const importRows = useMutation({
    mutationFn: () => api.post(`/api/models/${id}/structure/rows-from-nomenclator`, { nomenclatorId: Number(nomId), aggregation: 'SUM', unit: null }),
    onSuccess: () => { setMsg({ kind: 'success', text: t('models.rowsImported') }); void qc.invalidateQueries({ queryKey: ['structure', id] }) }, onError: fail,
  })
  const publish = useMutation({ mutationFn: () => api.post(`/api/models/${id}/publish`), onSuccess: () => { setMsg(null); void qc.invalidateQueries({ queryKey: ['structure', id] }) }, onError: fail })

  const [assign, setAssign] = useState({ entityId: '', mode: 'DESCENDANTS' })
  const doAssign = useMutation({ mutationFn: () => api.post(`/api/models/${id}/assignments`, { entityId: Number(assign.entityId), mode: assign.mode }), onSuccess: () => qc.invalidateQueries({ queryKey: ['assignments', id] }), onError: fail })
  const unassign = useMutation({ mutationFn: (aid: number) => api.del(`/api/models/assignments/${aid}`), onSuccess: () => qc.invalidateQueries({ queryKey: ['assignments', id] }) })

  const [period, setPeriod] = useState({ label: '', startDate: '', endDate: '', dueDate: '' })
  const openPeriod = useMutation({ mutationFn: () => api.post(`/api/models/${id}/periods`, { label: period.label, startDate: period.startDate || null, endDate: period.endDate || null, dueDate: period.dueDate || null }), onSuccess: () => qc.invalidateQueries({ queryKey: ['periods', id] }), onError: fail })
  const [gen, setGen] = useState({ from: '', to: '' })
  const [genCount, setGenCount] = useState<number | null>(null)
  const generate = useMutation({ mutationFn: () => api.post<unknown[]>(`/api/models/${id}/periods/generate`, { from: gen.from, to: gen.to, dueDays: 5 }), onSuccess: (r) => { setGenCount(r.length); qc.invalidateQueries({ queryKey: ['periods', id] }) }, onError: (e) => { setGenCount(null); fail(e) } })
  const closePeriod = useMutation({ mutationFn: (pid: number) => api.put(`/api/models/periods/${pid}/close`), onSuccess: () => qc.invalidateQueries({ queryKey: ['periods', id] }) })

  /** Rows that can be the parent of row `i`: named rows other than itself and its own descendants (no cycles). */
  const parentOptions = (i: number) => {
    const blocked = new Set<string>([rows[i].code])
    let grew = true
    while (grew) { grew = false; for (const r of rows) if (r.parentCode && blocked.has(r.parentCode) && !blocked.has(r.code)) { blocked.add(r.code); grew = true } }
    return rows.filter((r) => r.code && !blocked.has(r.code))
  }
  /** Changing a row code keeps its children attached to it. */
  const renameRow = (i: number, code: string) => {
    const old = rows[i].code
    setRows(rows.map((x, j) => j === i ? { ...x, code } : (old && x.parentCode === old ? { ...x, parentCode: code } : x)))
  }
  const removeRow = (i: number) => {
    const old = rows[i].code
    setRows(rows.filter((_, j) => j !== i).map((x) => (old && x.parentCode === old ? { ...x, parentCode: '' } : x)))
  }

  const entityName = (eid: number) => entities.data?.find((e) => e.id === eid)?.name ?? eid
  const s = structure.data
  const [step, setStep] = useState(1)
  /** Assigning and opening periods need a published version; a draft after the first version means an earlier one is published. */
  const published = !!structure.data && (structure.data.status === 'PUBLISHED' || structure.data.number > 1)
  const records = model.data?.shape === 'RECORDS'
  const event = model.data?.periodicity === 'E'
  return (<>
    <PageTitle raw>{model.data?.name} {s && <span className="ml-2 rounded bg-muted px-2 py-0.5 text-sm">{t('models.version', { n: s.number })} · {t(`status.${s.status}`)}</span>}</PageTitle>
    {msg && <Notice kind={msg.kind}>{msg.text}</Notice>}

    <ol aria-label={t('models.steps')} className="mb-4 flex flex-wrap gap-2">
      {STEPS.map((st, n) => {
        const num = n + 1, locked = num >= 3 && !published
        return (<li key={st}>
          <button type="button" disabled={locked} aria-current={step === num ? 'step' : undefined} onClick={() => setStep(num)}
            className={cn('flex items-center gap-2 rounded-full border px-3 py-1.5 text-sm font-medium disabled:cursor-not-allowed disabled:opacity-50',
              step === num ? 'border-primary bg-primary text-primary-foreground' : 'border-border bg-card hover:bg-muted')}>
            <span className={cn('grid h-5 w-5 place-items-center rounded-full text-xs', step === num ? 'bg-white/25' : 'bg-muted')}>{num < step || (num === 2 && published) ? <Check size={12} /> : num}</span>
            {t(`models.step.${st}`)}
          </button></li>)
      })}
    </ol>

    {step === 1 && !records && <Card className="mb-4">
      <div className="mb-2 flex items-center justify-between"><h2 className="font-semibold">{t('models.rows')}</h2>
        <div className="flex items-center gap-2">
          <select aria-label={t('models.fromNomenclator')} className="h-8 rounded-md border bg-background px-2 text-sm" value={nomId} onChange={(e) => setNomId(e.target.value)}>
            <option value="">{t('models.fromNomenclator')}</option>
            {noms.data?.map((n) => <option key={n.id} value={n.id}>{n.name}</option>)}
          </select>
          <Button size="sm" variant="outline" disabled={!nomId || s?.status !== 'DRAFT'} onClick={() => importRows.mutate()}>{t('models.importRows')}</Button>
          <Button size="sm" variant="outline" onClick={() => setRows([...rows, { code: '', name: '', unit: '', parentCode: '', aggregation: 'SUM' }])}><Plus size={14} />{t('models.addRow')}</Button>
        </div></div>
      <div className="flex flex-col gap-2">{rows.map((r, i) => (
        <div key={i} className="grid grid-cols-[8rem_1fr_6rem_8rem_6rem_2rem] gap-2">
          <Input placeholder={t('common.code')} value={r.code} onChange={(e) => renameRow(i, e.target.value)} />
          <Input placeholder={t('common.name')} value={r.name} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, name: e.target.value } : x))} />
          <select aria-label={t('common.unit')} className="rounded-md border border-border bg-card px-1 text-sm" value={r.unit}
            onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, unit: e.target.value } : x))}>
            <option value="">{t('common.unit')}</option>
            {r.unit && !units.data?.some((u) => u.code === r.unit) && <option value={r.unit}>{r.unit}</option>}
            {(units.data ?? []).filter((u) => u.active).map((u) => <option key={u.code} value={u.code}>{u.code} · {u.name}</option>)}
          </select>
          <select aria-label={t('models.parentRow')} className="rounded-md border border-border bg-card px-1 text-sm" value={r.parentCode}
            onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, parentCode: e.target.value } : x))}>
            <option value="">{t('models.noParent')}</option>
            {parentOptions(i).map((o) => <option key={o.code} value={o.code}>{o.code} · {o.name}</option>)}
          </select>
          <select className="rounded-md border border-border bg-card px-1 text-sm" value={r.aggregation} onChange={(e) => setRows(rows.map((x, j) => j === i ? { ...x, aggregation: e.target.value } : x))}>{AGGS.map((a) => <option key={a}>{a}</option>)}</select>
          <Button size="icon" aria-label={t('common.delete')} onClick={() => removeRow(i)}><Trash2 size={14} /></Button>
        </div>))}</div>
    </Card>}

    {step === 1 && <Card className="mb-4">
      <div className="mb-2 flex items-center justify-between"><h2 className="font-semibold">{records ? t('models.fields') : t('models.columns')}</h2>
        <Button size="sm" variant="outline" onClick={() => setCols([...cols, { code: '', name: '', formula: '', accumulateOf: '', accumulateScope: 'YEAR', dataType: 'NUMBER' }])}><Plus size={14} />{t('models.addColumn')}</Button></div>
      <div className="flex flex-col gap-2">{cols.map((c, i) => (
        records ? (
        <div key={i} className="grid grid-cols-[8rem_1fr_9rem_2rem] gap-2">
          <Input placeholder={t('common.code')} value={c.code} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, code: e.target.value } : x))} />
          <Input placeholder={t('common.name')} value={c.name} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, name: e.target.value } : x))} />
          <select aria-label={t('models.dataType')} className="rounded-md border border-border bg-card px-1 text-sm" value={c.dataType} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, dataType: e.target.value } : x))}>
            <option value="NUMBER">{t('models.typeNUMBER')}</option><option value="TEXT">{t('models.typeTEXT')}</option><option value="DATE">{t('models.typeDATE')}</option>
          </select>
          <Button size="icon" aria-label={t('common.delete')} onClick={() => setCols(cols.filter((_, j) => j !== i))}><Trash2 size={14} /></Button>
        </div>) : (
        <div key={i} className="grid grid-cols-[8rem_1fr_1fr_9rem_7rem_2rem] gap-2">
          <Input placeholder={t('common.code')} value={c.code} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, code: e.target.value } : x))} />
          <Input placeholder={t('common.name')} value={c.name} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, name: e.target.value } : x))} />
          <div className="flex gap-1">
            <Input placeholder={`${t('models.formula')}: [REAL] / [PLAN] * 100`} value={c.formula} disabled={!!c.accumulateOf} onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, formula: e.target.value } : x))} />
            <select aria-label={t('models.insertColumn')} className="w-16 rounded-md border border-border bg-card px-1 text-sm" value="" disabled={!!c.accumulateOf}
              onChange={(e) => e.target.value && setCols(cols.map((x, j) => j === i ? { ...x, formula: `${x.formula}${x.formula && !x.formula.endsWith(' ') ? ' ' : ''}[${e.target.value}]` } : x))}>
              <option value="">[ ]</option>
              {cols.filter((o, j) => j !== i && o.code).map((o) => <option key={o.code} value={o.code}>{o.code}</option>)}
            </select>
          </div>
          <select aria-label={t('models.accumulateOf')} className="rounded-md border border-border bg-card px-1 text-sm" value={c.accumulateOf}
            onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, accumulateOf: e.target.value, formula: e.target.value ? '' : x.formula } : x))}>
            <option value="">{t('models.accumulateNone')}</option>
            {cols.filter((o, j) => j !== i && o.code && !o.accumulateOf).map((o) => <option key={o.code} value={o.code}>{o.code}</option>)}
          </select>
          <select aria-label={t('models.scope')} className="rounded-md border border-border bg-card px-1 text-sm" value={c.accumulateScope} disabled={!c.accumulateOf}
            onChange={(e) => setCols(cols.map((x, j) => j === i ? { ...x, accumulateScope: e.target.value } : x))}>
            <option value="YEAR">{t('models.scopeYEAR')}</option><option value="ALL">{t('models.scopeALL')}</option><option value="PREV_YEAR">{t('models.scopePREV_YEAR')}</option>
          </select>
          <Button size="icon" aria-label={t('common.delete')} onClick={() => setCols(cols.filter((_, j) => j !== i))}><Trash2 size={14} /></Button>
        </div>)))}</div>
    </Card>}
    {step === 1 && <div className="mb-4 flex justify-end gap-2">
      <Button variant="outline" onClick={() => { const err = validate(); if (err) setMsg({ kind: 'error', text: err }); else save.mutate() }}>{t('common.save')}</Button>
      <Button onClick={() => { const err = validate(); if (err) setMsg({ kind: 'error', text: err }); else save.mutate(undefined, { onSuccess: () => setStep(2) }) }}>{t('models.saveAndContinue')}<ChevronRight size={14} /></Button>
    </div>}

    {step === 2 && <Card className="mb-4">
      <h2 className="mb-2 font-semibold">{t('models.step.publish')}</h2>
      <p className="mb-3 text-sm text-muted-foreground">{t('models.publishHelp')}</p>
      {s && <p className="mb-3 text-sm">{t('models.version', { n: s.number })} · {t(`status.${s.status}`)} · {t('models.counts', { rows: s.rows.length, columns: s.columns.length })}</p>}
      {!s && <Notice kind="warning">{t('models.designFirst')}</Notice>}
      {published && s?.status === 'PUBLISHED' && <Notice kind="success">{t('models.alreadyPublished')}</Notice>}
      <div className="mt-3 flex justify-between">
        <Button variant="outline" onClick={() => setStep(1)}><ChevronLeft size={14} />{t('models.back')}</Button>
        {s?.status === 'DRAFT'
          ? <Button onClick={() => publish.mutate(undefined, { onSuccess: () => setStep(3) })}>{t('models.publish')}</Button>
          : <Button disabled={!published} onClick={() => setStep(3)}>{t('models.next')}<ChevronRight size={14} /></Button>}
      </div>
    </Card>}

    {step >= 3 && <div className="mb-4">
      {step === 3 && <Card>
        <h2 className="mb-2 font-semibold">{t('models.assignments')}</h2>
        <ul className="mb-3 text-sm">{(assignments.data ?? []).map((a) => (
          <li key={a.id} className="flex items-center justify-between border-b border-border py-1">{entityName(a.entityId)} · {t(`models.${a.mode}`)}
            <Button size="icon" aria-label={t('common.delete')} onClick={() => unassign.mutate(a.id)}><Trash2 size={14} /></Button></li>))}</ul>
        <div className="flex items-end gap-2">
          <SelectField className="flex-1" label={t('common.entity')} value={assign.entityId} onChange={(v) => setAssign({ ...assign, entityId: v })} placeholder={t('common.select')} options={(entities.data ?? []).map((e) => ({ value: String(e.id), label: `${'— '.repeat(e.level)}${e.name}` }))} />
          <SelectField label={t('models.mode')} value={assign.mode} onChange={(v) => setAssign({ ...assign, mode: v })} options={[{ value: 'SELF', label: t('models.SELF') }, { value: 'DESCENDANTS', label: t('models.DESCENDANTS') }]} />
          <Button disabled={!assign.entityId} onClick={() => doAssign.mutate()}>{t('models.assign')}</Button>
        </div>
      </Card>}
      {step === 4 && <Card>
        <h2 className="mb-2 font-semibold">{t('models.periods')}</h2>
        {!published && <Notice kind="warning">{t('models.publishFirst')}</Notice>}
        <ul className="mb-3 text-sm">{(periods.data ?? []).map((p) => (
          <li key={p.id} className="flex items-center justify-between border-b border-border py-1">{p.label} · {t(`status.${p.status}`)}
            {p.status === 'OPEN' && <Button size="sm" variant="outline" onClick={() => closePeriod.mutate(p.id)}>{t('models.closePeriod')}</Button>}</li>))}</ul>
        <div className="grid grid-cols-2 gap-2">
          <TextField label={t('models.label')} value={period.label} onChange={(v) => setPeriod({ ...period, label: v })} />
          <DateField label={t('models.due')} value={period.dueDate} onChange={(v) => setPeriod({ ...period, dueDate: v })} />
          {!event && <DateField label={t('models.start')} value={period.startDate} onChange={(v) => setPeriod({ ...period, startDate: v })} />}
          {!event && <DateField label={t('models.end')} value={period.endDate} onChange={(v) => setPeriod({ ...period, endDate: v })} />}
        </div>
        {event && <p className="mt-2 text-xs text-muted-foreground">{t('models.eventHint')}</p>}
        <Button className="mt-2" disabled={!period.label || (!event && (!period.startDate || !period.endDate))} onClick={() => openPeriod.mutate()}><Plus size={14} />{t('models.openPeriod')}</Button>
        {!event && <div className="mt-4 grid grid-cols-[1fr_1fr_auto] items-end gap-2 border-t border-border pt-3">
          <DateField label={t('models.start')} value={gen.from} onChange={(v) => setGen({ ...gen, from: v })} />
          <DateField label={t('models.end')} value={gen.to} onChange={(v) => setGen({ ...gen, to: v })} />
          <Button variant="outline" disabled={!gen.from || !gen.to} onClick={() => generate.mutate()}>{t('models.generate')}</Button>
          {genCount !== null && <span className="self-center text-sm text-muted-foreground">{t('models.generated', { count: genCount })}</span>}
        </div>}
      </Card>}
      <div className="mt-4 flex justify-between">
        <Button variant="outline" onClick={() => setStep(step - 1)}><ChevronLeft size={14} />{t('models.back')}</Button>
        {step === 3
          ? <Button onClick={() => setStep(4)}>{t('models.next')}<ChevronRight size={14} /></Button>
          : <Button asChild><Link to="/models"><Check size={14} />{t('models.finish')}</Link></Button>}
      </div>
    </div>}
  </>)
}
