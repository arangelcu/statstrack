import type { ColumnDef } from '@tanstack/react-table'
import { createContext, useContext, useMemo } from 'react'
import { DataTable } from '@/components/data-table/data-table'
import { Input } from '@/components/ui/input'
import type { ColInfo, Grid, RowInfo } from '@/lib/api'

const fmt = new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 })

interface EditState {
  grid: Grid
  edits: Record<string, string>                       // "rowId:colId" -> typed text
  onEdit?: (rowId: number, colId: number, v: string) => void
}
// Cells read the editing state from context so the column definitions stay referentially stable;
// otherwise every keystroke would rebuild the columns and remount (and unfocus) the inputs.
const EditContext = createContext<EditState>(null!)

function ValueCell({ row, col }: { row: RowInfo; col: ColInfo }) {
  const { grid, edits, onEdit } = useContext(EditContext)
  const stored = grid.values[row.code]?.[col.code]
  if (grid.editable && onEdit && !col.formula && !col.accumulateOf) {
    const key = `${row.id}:${col.id}`
    return <Input className="h-8 w-28 text-right" inputMode="decimal" value={edits[key] ?? (stored ?? '').toString()}
                  onChange={(e) => onEdit(row.id, col.id, e.target.value)} aria-label={`${row.name} ${col.name}`} />
  }
  return <span className="block text-right tabular-nums">{stored === undefined ? '' : fmt.format(stored)}</span>
}

interface Props {
  grid: Grid
  edits?: Record<string, string>
  onEdit?: (rowId: number, colId: number, v: string) => void
}

/** Indicators × categories table. Typed cells are inputs when the grid is editable; formula cells are always read-only. */
export function GridView({ grid, edits = {}, onEdit }: Props) {
  const columns = useMemo<ColumnDef<RowInfo>[]>(() => [
    { id: 'name', header: '', cell: ({ row }) => (
      <span style={{ paddingLeft: row.original.level * 16 }}>{row.original.name}
        {row.original.unit && <span className="ml-1 text-xs text-muted-foreground">({row.original.unit})</span>}</span>) },
    ...grid.columns.map<ColumnDef<RowInfo>>((c) => ({
      id: c.code, header: c.name, cell: ({ row }) => <ValueCell row={row.original} col={c} />,
    })),
  ], [grid.columns])
  return (
    <EditContext.Provider value={{ grid, edits, onEdit }}>
      <DataTable data={grid.rows} columns={columns} getRowId={(r) => String(r.id)} paginate={false} />
    </EditContext.Provider>
  )
}
