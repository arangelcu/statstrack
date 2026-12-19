import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { DataTable } from './data-table'

interface Row { id: number; name: string }
const cols = [{ header: 'Name', accessorKey: 'name' as const }]
const rows = (n: number): Row[] => Array.from({ length: n }, (_, i) => ({ id: i, name: `Item ${i}` }))

describe('DataTable', () => {
  it('shows the record count on the left and paginates', async () => {
    const user = userEvent.setup()
    render(<DataTable data={rows(30)} columns={cols} getRowId={(r) => String(r.id)} />)
    expect(screen.getByText(/30 (registros|records)/)).toBeInTheDocument()
    expect(screen.getAllByRole('row')).toHaveLength(1 + 25)
    await user.click(screen.getByRole('button', { name: /siguiente|next/i }))
    expect(screen.getAllByRole('row')).toHaveLength(1 + 5)
  })

  it('shows a specific message when there is nothing to show', () => {
    render(<DataTable data={[]} columns={cols} emptyLabel="No incidents match these filters" />)
    expect(screen.getByText('No incidents match these filters')).toBeInTheDocument()
  })

  it('does not paginate when asked not to', () => {
    render(<DataTable data={rows(60)} columns={cols} paginate={false} />)
    expect(screen.getAllByRole('row')).toHaveLength(61)
    expect(screen.queryByText(/registros|records/)).toBeNull()
  })
})
