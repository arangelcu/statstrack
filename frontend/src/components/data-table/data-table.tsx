import {
  flexRender, getCoreRowModel, getPaginationRowModel, getSortedRowModel, useReactTable,
  type ColumnDef, type ColumnSizingState, type SortingState,
} from '@tanstack/react-table'
import { ArrowDown, ArrowUp, ChevronLeft, ChevronRight } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

interface Props<T> {
  data: T[]
  columns: ColumnDef<T, any>[]
  getRowId?: (row: T) => string
  /** Specific "nothing found" message; falls back to a generic one. */
  emptyLabel?: string
  className?: string
  /** Client-side pagination; turn off for grids that must show every row or tables paged by the server. */
  paginate?: boolean
}

const PAGE_SIZES = [10, 25, 50, 100]

/**
 * Generic table over TanStack Table v8: sortable headers, first column in the base text color, record count on
 * the left of the footer and pages plus page size on the right. Editable cells are plain column cell renderers.
 */
export function DataTable<T>({ data, columns, getRowId, emptyLabel, className, paginate = true }: Props<T>) {
  const { t } = useTranslation()
  const [sorting, setSorting] = useState<SortingState>([])
  const [sizing, setSizing] = useState<ColumnSizingState>({})
  const [pagination, setPagination] = useState({ pageIndex: 0, pageSize: 25 })
  const table = useReactTable({
    data, columns, getRowId,
    state: paginate ? { sorting, pagination, columnSizing: sizing } : { sorting, columnSizing: sizing },
    enableColumnResizing: true, columnResizeMode: 'onChange', onColumnSizingChange: setSizing, defaultColumn: { minSize: 60 },
    onSortingChange: setSorting, onPaginationChange: setPagination,
    getCoreRowModel: getCoreRowModel(), getSortedRowModel: getSortedRowModel(),
    ...(paginate ? { getPaginationRowModel: getPaginationRowModel() } : {}),
  })
  const pages = Math.max(1, table.getPageCount())
  return (
    <div className={cn('overflow-hidden rounded-xl border border-border bg-inset', className)}>
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="border-b-2 border-border text-left">
            {table.getHeaderGroups().map((g) => (
              <tr key={g.id}>
                {g.headers.map((h) => (
                  <th key={h.id} className="relative px-3 py-2.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground" onClick={h.column.getToggleSortingHandler()}
                      style={{ cursor: h.column.getCanSort() ? 'pointer' : 'default', ...(sizing[h.column.id] ? { width: h.getSize(), minWidth: h.getSize() } : {}) }}>
                    <span className="inline-flex items-center gap-1">
                      {flexRender(h.column.columnDef.header, h.getContext())}
                      {{ asc: <ArrowUp size={12} />, desc: <ArrowDown size={12} /> }[h.column.getIsSorted() as string] ?? null}
                    </span>
                    {h.column.getCanResize() && h.column.columnDef.header !== '' && (
                      <div role="separator" aria-orientation="vertical" onClick={(e) => e.stopPropagation()}
                        onMouseDown={h.getResizeHandler()} onTouchStart={h.getResizeHandler()}
                        className={cn('absolute right-0 top-1/4 h-1/2 w-1 cursor-col-resize select-none rounded bg-border hover:bg-primary', h.column.getIsResizing() && 'bg-primary')} />
                    )}
                  </th>
                ))}
              </tr>
            ))}
          </thead>
          <tbody>
            {table.getRowModel().rows.map((r) => (
              <tr key={r.id} className="border-t border-border hover:bg-muted/50">
                {r.getVisibleCells().map((c, i) => (
                  <td key={c.id} className={cn('px-3 py-1.5', i === 0 && 'font-medium text-foreground')}>{flexRender(c.column.columnDef.cell, c.getContext())}</td>
                ))}
              </tr>
            ))}
            {data.length === 0 && <tr><td colSpan={columns.length} className="px-3 py-8 text-center text-muted-foreground">{emptyLabel ?? t('table.noResults')}</td></tr>}
          </tbody>
        </table>
      </div>
      {paginate && (
        <div className="flex items-center justify-between gap-3 border-t border-border px-3 py-2 text-xs text-muted-foreground">
          <span>{t('table.records', { count: data.length })}</span>
          <div className="flex items-center gap-2">
            <label className="flex items-center gap-1">{t('table.perPage')}
              <select aria-label={t('table.perPage')} className="h-7 rounded-md border border-border bg-card px-1 text-foreground"
                value={pagination.pageSize} onChange={(e) => setPagination({ pageIndex: 0, pageSize: Number(e.target.value) })}>
                {PAGE_SIZES.map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
            </label>
            <span>{t('table.page', { page: pagination.pageIndex + 1, pages })}</span>
            <Button size="icon" aria-label={t('table.prev')} disabled={!table.getCanPreviousPage()} onClick={() => table.previousPage()}><ChevronLeft size={14} /></Button>
            <Button size="icon" aria-label={t('table.next')} disabled={!table.getCanNextPage()} onClick={() => table.nextPage()}><ChevronRight size={14} /></Button>
          </div>
        </div>
      )}
    </div>
  )
}
