import { useQueries, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { MonthField, SelectField } from '@/components/fields'
import { GridView } from '@/components/grid-view'
import { BarChart, LineChart, SeriesPicker, useSeries, type TrendPoint } from '@/components/charts'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { Card, PageTitle } from '@/components/ui/card'
import { api, type Entity, type Grid, type Period, type StatModel } from '@/lib/api'

export default function SummaryPage() {
  const { t } = useTranslation()
  const [modelId, setModelId] = useState('')
  const [periodId, setPeriodId] = useState('')
  const [entityId, setEntityId] = useState('')
  const [month, setMonth] = useState(new Date().toISOString().slice(0, 7))
  const models = useQuery({ queryKey: ['models'], queryFn: () => api.get<StatModel[]>('/api/models') })
  const periods = useQuery({ queryKey: ['periods', modelId], enabled: !!modelId, queryFn: () => api.get<Period[]>(`/api/models/${modelId}/periods`) })
  const entities = useQuery({ queryKey: ['entities'], queryFn: () => api.get<Entity[]>('/api/entities') })
  const model = models.data?.find((m) => String(m.id) === modelId)
  // Daily and weekly grid models are read per month: the days of the month roll up into one figure.
  const monthly = !!model && (model.periodicity === 'D' || model.periodicity === 'W') && model.shape === 'GRID'
  const ready = modelId && entityId && (monthly ? month : periodId)
  const grid = useQuery({
    queryKey: ['summary', monthly ? `m:${modelId}:${month}` : periodId, entityId], enabled: !!ready,
    queryFn: () => api.get<Grid>(monthly
      ? `/api/stats/monthly-summary?modelId=${modelId}&month=${month}&entityId=${entityId}`
      : `/api/stats/summary?periodId=${periodId}&entityId=${entityId}`),
  })

  return (<>
    <PageTitle actions={ready && !monthly ? <Button variant="outline" onClick={() => api.download(`/api/stats/export?periodId=${periodId}&entityId=${entityId}`, 'statstrack.xlsx')}>{t('common.export')}</Button> : null}>
      {t('summary.title')}
    </PageTitle>
    <div className="mb-4 grid max-w-3xl grid-cols-3 gap-3">
      <SelectField label={t('common.model')} value={modelId} onChange={(v) => { setModelId(v); setPeriodId('') }} placeholder={t('common.select')}
        options={(models.data ?? []).map((m) => ({ value: String(m.id), label: m.name }))} />
      {monthly
        ? <MonthField label={t('summary.month')} value={month} onChange={setMonth} required />
        : <SelectField label={t('common.period')} value={periodId} onChange={setPeriodId} placeholder={t('common.select')}
            options={(periods.data ?? []).map((p) => ({ value: String(p.id), label: p.label }))} />}
      <SelectField label={t('common.entity')} value={entityId} onChange={setEntityId} placeholder={t('common.select')}
        options={(entities.data ?? []).map((e) => ({ value: String(e.id), label: `${'— '.repeat(e.level)}${e.name}` }))} />
    </div>
    {monthly && ready && <Notice kind="info">{t('summary.monthlyHint')}</Notice>}
    {!ready && <p className="text-muted-foreground">{t('summary.choose')}</p>}
    {grid.data && <><p className="mb-2 text-sm text-muted-foreground">{t('summary.contributors', { count: grid.data.contributors })}</p>
      {grid.data.shape === 'RECORDS'
        ? <ul className="max-w-sm divide-y divide-border rounded-lg border border-border bg-inset text-sm">
            <li className="flex justify-between px-3 py-2"><span>{t('records.count')}</span><b className="tabular-nums">{grid.data.recordTotals?.__count ?? 0}</b></li>
            {grid.data.columns.filter((c) => c.dataType === 'NUMBER').map((c) => (
              <li key={c.code} className="flex justify-between px-3 py-2"><span>{c.name}</span><b className="tabular-nums">{new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(grid.data!.recordTotals?.[c.code] ?? 0)}</b></li>))}
          </ul>
        : <><GridView grid={grid.data} /><Charts key={`${modelId}-${entityId}`} grid={grid.data} periods={periods.data ?? []} entityId={entityId} monthly={monthly} /></>}</>}
  </>)
}

/** Charts under the summary grid: bars per indicator and the evolution of one indicator across periods. */
function Charts({ grid, periods, entityId, monthly }: { grid: Grid; periods: Period[]; entityId: string; monthly: boolean }) {
  const { t } = useTranslation()
  const series = useSeries(grid.columns)
  const [rowCode, setRowCode] = useState('')
  const [colCode, setColCode] = useState('')
  const row = grid.rows.find((r) => r.code === rowCode) ?? grid.rows[0]
  const col = series.options.find((c) => c.code === colCode) ?? series.options.find((c) => !c.formula) ?? series.options[0]
  const recent = [...periods].sort((a, b) => a.startDate.localeCompare(b.startDate)).slice(-12)
  const trend = useQueries({
    queries: monthly ? [] : recent.map((p) => ({
      queryKey: ['summary', String(p.id), entityId],
      queryFn: () => api.get<Grid>(`/api/stats/summary?periodId=${p.id}&entityId=${entityId}`),
    })),
  })
  const points: TrendPoint[] = recent.map((p, i) => ({ label: p.label, value: row && col ? trend[i]?.data?.values[row.code]?.[col.code] ?? null : null }))
  return (
    <Card className="mt-6">
      <h2 className="mb-3">{t('charts.title')}</h2>
      <SeriesPicker columns={series.options} selected={series.selected} onChange={series.setSelected} />
      <BarChart grid={grid} columns={series.columns} />
      {!monthly && recent.length > 1 && row && col && (<>
        <div className="mb-2 mt-6 grid max-w-md grid-cols-2 gap-3">
          <SelectField label={t('charts.indicator')} value={row.code} onChange={setRowCode} options={grid.rows.map((r) => ({ value: r.code, label: r.name }))} />
          <SelectField label={t('charts.series')} value={col.code} onChange={setColCode} options={series.options.map((c) => ({ value: c.code, label: c.name }))} />
        </div>
        <LineChart points={points} name={`${row.name} · ${col.name}`} />
      </>)}
    </Card>
  )
}
