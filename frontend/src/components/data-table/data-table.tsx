import { flexRender, getCoreRowModel, getSortedRowModel, useReactTable, type ColumnDef, type SortingState } from '@tanstack/react-table'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { cn } from '@/lib/utils'

interface Props<T> {
  data: T[]
  columns: ColumnDef<T, any>[]
  getRowId?: (row: T) => string
  emptyLabel?: string
  className?: string
}

/** Generic table over TanStack Table v8 with click-to-sort headers. Editable cells are plain column cell renderers. */
export function DataTable<T>({ data, columns, getRowId, emptyLabel, className }: Props<T>) {
  const { t } = useTranslation()
  const [sorting, setSorting] = useState<SortingState>([])
  const table = useReactTable({
    data, columns, state: { sorting }, onSortingChange: setSorting, getRowId,
    getCoreRowModel: getCoreRowModel(), getSortedRowModel: getSortedRowModel(),
  })
  return (
    <div className={cn('overflow-x-auto rounded-lg border border-border bg-card', className)}>
      <table className="w-full text-sm">
        <thead className="bg-muted text-left">
          {table.getHeaderGroups().map((g) => (
            <tr key={g.id}>
              {g.headers.map((h) => (
                <th key={h.id} className="px-3 py-2 font-medium" onClick={h.column.getToggleSortingHandler()}
                    style={{ cursor: h.column.getCanSort() ? 'pointer' : 'default' }}>
                  {flexRender(h.column.columnDef.header, h.getContext())}
                  {{ asc: ' ▲', desc: ' ▼' }[h.column.getIsSorted() as string] ?? ''}
                </th>
              ))}
            </tr>
          ))}
        </thead>
        <tbody>
          {table.getRowModel().rows.map((r) => (
            <tr key={r.id} className="border-t border-border">
              {r.getVisibleCells().map((c) => <td key={c.id} className="px-3 py-1.5">{flexRender(c.column.columnDef.cell, c.getContext())}</td>)}
            </tr>
          ))}
          {data.length === 0 && <tr><td colSpan={columns.length} className="px-3 py-6 text-center text-muted-foreground">{emptyLabel ?? t('common.empty')}</td></tr>}
        </tbody>
      </table>
    </div>
  )
}
