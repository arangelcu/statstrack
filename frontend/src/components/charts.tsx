import { useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import type { ColInfo, Grid } from '@/lib/api'

const fmt = new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 })
/** Categorical series colors, in a fixed order; they come from theme variables so dark mode can retune them. */
const SERIES = ['var(--color-chart-1)', 'var(--color-chart-2)', 'var(--color-chart-3)', 'var(--color-chart-4)', 'var(--color-chart-5)', 'var(--color-chart-6)']

/** Columns that carry numbers worth charting (every numeric column of a grid). */
export const chartable = (cols: ColInfo[]) => cols.filter((c) => c.dataType === 'NUMBER')

/** A nice round maximum for the value axis. */
function niceMax(v: number): number {
  if (v <= 0) return 1
  const pow = 10 ** Math.floor(Math.log10(v))
  const n = v / pow
  return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * pow
}

interface BarProps { grid: Grid; columns: ColInfo[] }

/** Grouped bars: one group per top-level indicator, one bar per selected column. Plain SVG, no chart library. */
export function BarChart({ grid, columns }: BarProps) {
  const { t } = useTranslation()
  const rows = grid.rows.filter((r) => r.level === 0)
  const W = 640, H = 240, L = 48, B = 36, T = 12, R = 8
  const max = niceMax(Math.max(0, ...rows.flatMap((r) => columns.map((c) => grid.values[r.code]?.[c.code] ?? 0))))
  const groupW = (W - L - R) / Math.max(rows.length, 1)
  const barW = Math.min(36, (groupW - 12) / Math.max(columns.length, 1))
  const y = (v: number) => T + (H - T - B) * (1 - v / max)
  if (rows.length === 0 || columns.length === 0) return <p className="text-sm text-muted-foreground">{t('charts.empty')}</p>
  return (
    <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={t('charts.bars')} className="w-full max-w-3xl">
      {[0, 0.25, 0.5, 0.75, 1].map((f) => (
        <g key={f}><line x1={L} x2={W - R} y1={y(max * f)} y2={y(max * f)} stroke="var(--color-border)" />
          <text x={L - 6} y={y(max * f) + 4} textAnchor="end" fontSize="10" fill="var(--color-muted-foreground)">{fmt.format(max * f)}</text></g>
      ))}
      {rows.map((r, i) => {
        const gx = L + i * groupW + (groupW - barW * columns.length) / 2
        return (
          <g key={r.id}>
            {columns.map((c, j) => {
              const v = grid.values[r.code]?.[c.code] ?? 0
              return <rect key={c.id} x={gx + j * barW} y={y(v)} width={barW - 2} height={Math.max(0, y(0) - y(v))} rx={3} fill={SERIES[j % SERIES.length]}>
                <title>{`${r.name} · ${c.name}: ${fmt.format(v)}`}</title></rect>
            })}
            <text x={L + i * groupW + groupW / 2} y={H - 14} textAnchor="middle" fontSize="11" fill="var(--color-foreground)">{r.name.length > 14 ? r.name.slice(0, 13) + '…' : r.name}</text>
          </g>
        )
      })}
    </svg>
  )
}

export interface TrendPoint { label: string; value: number | null }

/** Line chart of one indicator/column across periods. */
export function LineChart({ points, name }: { points: TrendPoint[]; name: string }) {
  const { t } = useTranslation()
  const W = 640, H = 220, L = 48, B = 32, T = 12, R = 28
  const vals = points.map((p) => p.value ?? 0)
  const max = niceMax(Math.max(0, ...vals))
  const x = (i: number) => L + (points.length <= 1 ? (W - L - R) / 2 : (i * (W - L - R)) / (points.length - 1))
  const y = (v: number) => T + (H - T - B) * (1 - v / max)
  const known = points.map((p, i) => ({ ...p, i })).filter((p) => p.value !== null)
  if (known.length === 0) return <p className="text-sm text-muted-foreground">{t('charts.empty')}</p>
  return (
    <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={`${t('charts.trend')}: ${name}`} className="w-full max-w-3xl">
      {[0, 0.5, 1].map((f) => (
        <g key={f}><line x1={L} x2={W - R} y1={y(max * f)} y2={y(max * f)} stroke="var(--color-border)" />
          <text x={L - 6} y={y(max * f) + 4} textAnchor="end" fontSize="10" fill="var(--color-muted-foreground)">{fmt.format(max * f)}</text></g>
      ))}
      <polyline fill="none" stroke={SERIES[0]} strokeWidth="2.5" strokeLinejoin="round" points={known.map((p) => `${x(p.i)},${y(p.value!)}`).join(' ')} />
      {known.map((p) => <circle key={p.i} cx={x(p.i)} cy={y(p.value!)} r="3.5" fill={SERIES[0]}><title>{`${p.label}: ${fmt.format(p.value!)}`}</title></circle>)}
      {points.map((p, i) => <text key={i} x={x(i)} y={H - 12} textAnchor="middle" fontSize="10" fill="var(--color-muted-foreground)">{p.label}</text>)}
    </svg>
  )
}

/** Legend + toggles for the series shown in the bar chart. */
export function SeriesPicker({ columns, selected, onChange }: { columns: ColInfo[]; selected: string[]; onChange: (codes: string[]) => void }) {
  return (
    <div className="mb-2 flex flex-wrap gap-3 text-sm">
      {columns.map((c, i) => {
        const on = selected.includes(c.code)
        const order = columns.filter((x) => selected.includes(x.code)).findIndex((x) => x.code === c.code)
        return (
          <label key={c.code} className="flex items-center gap-1.5">
            <input type="checkbox" checked={on} onChange={() => onChange(on ? selected.filter((s) => s !== c.code) : [...selected, c.code])} />
            <span className="h-3 w-3 rounded-sm" style={{ background: on ? SERIES[order % SERIES.length] : 'var(--color-border)' }} />{c.name}
          </label>
        )
      })}
    </div>
  )
}

export function useSeries(columns: ColInfo[]) {
  const options = useMemo(() => chartable(columns), [columns])
  const [picked, setPicked] = useState<string[] | null>(null)
  const selected = picked ?? options.filter((c) => !c.formula).slice(0, 2).map((c) => c.code)
  return { options, selected, setSelected: setPicked, columns: options.filter((c) => selected.includes(c.code)) }
}
