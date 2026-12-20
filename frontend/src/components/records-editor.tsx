import { Plus, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import type { ColInfo, RecordRow } from '@/lib/api'

interface Props {
  columns: ColInfo[]
  records: RecordRow[]
  editable: boolean
  onChange: (records: RecordRow[]) => void
}

const inputType = { NUMBER: 'number', DATE: 'date', TEXT: 'text' } as const

/** Free-row table for RECORDS-shaped models: one typed input per column, rows can be added and removed. */
export function RecordsEditor({ columns, records, editable, onChange }: Props) {
  const { t } = useTranslation()
  const set = (i: number, code: string, v: string) =>
    onChange(records.map((r, j) => (j === i ? { ...r, values: { ...r.values, [code]: v } } : r)))
  return (
    <div className="overflow-x-auto rounded-lg border border-border bg-inset">
      <table className="w-full text-sm">
        <thead className="bg-muted text-left">
          <tr>{columns.map((c) => <th key={c.code} className="px-3 py-2 font-medium">{c.name}</th>)}{editable && <th className="w-10" />}</tr>
        </thead>
        <tbody>
          {records.map((r, i) => (
            <tr key={i} className="border-t border-border">
              {columns.map((c) => (
                <td key={c.code} className="px-3 py-1.5">
                  {editable
                    ? <Input type={inputType[c.dataType]} step="any" aria-label={`${c.name} #${i + 1}`} value={r.values[c.code] ?? ''} onChange={(e) => set(i, c.code, e.target.value)} />
                    : <span>{r.values[c.code] ?? ''}</span>}
                </td>))}
              {editable && <td><Button size="icon" variant="ghost" aria-label={t('common.delete')} onClick={() => onChange(records.filter((_, j) => j !== i))}><Trash2 size={14} /></Button></td>}
            </tr>))}
          {records.length === 0 && <tr><td colSpan={columns.length + 1} className="px-3 py-6 text-center text-muted-foreground">{t('records.empty')}</td></tr>}
        </tbody>
      </table>
      {editable && <div className="border-t border-border p-2"><Button size="sm" variant="outline" onClick={() => onChange([...records, { id: null, values: {} }])}><Plus size={14} />{t('records.add')}</Button></div>}
    </div>
  )
}
