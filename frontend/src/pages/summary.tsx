import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { MonthField, SelectField } from '@/components/fields'
import { GridView } from '@/components/grid-view'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { PageTitle } from '@/components/ui/card'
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
        ? <ul className="max-w-sm divide-y divide-border rounded-lg border border-border bg-card text-sm">
            <li className="flex justify-between px-3 py-2"><span>{t('records.count')}</span><b className="tabular-nums">{grid.data.recordTotals?.__count ?? 0}</b></li>
            {grid.data.columns.filter((c) => c.dataType === 'NUMBER').map((c) => (
              <li key={c.code} className="flex justify-between px-3 py-2"><span>{c.name}</span><b className="tabular-nums">{new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(grid.data!.recordTotals?.[c.code] ?? 0)}</b></li>))}
          </ul>
        : <GridView grid={grid.data} />}</>}
  </>)
}
