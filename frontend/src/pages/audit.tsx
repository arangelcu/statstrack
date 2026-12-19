import { useQuery } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DataTable } from '@/components/data-table/data-table'
import { Button } from '@/components/ui/button'
import { PageTitle } from '@/components/ui/card'
import { api } from '@/lib/api'

interface Entry { id: number; at: string; username: string | null; kind: 'REQUEST' | 'CELLS'; method: string | null; path: string | null; status: number | null; summary: string | null; detail: string | null }
interface Page { items: Entry[]; total: number; page: number; size: number }

const SIZE = 50

export default function AuditPage() {
  const { t, i18n } = useTranslation()
  const [page, setPage] = useState(0)
  const [username, setUsername] = useState('')
  const q = useQuery({
    queryKey: ['audit', page, username],
    queryFn: () => api.get<Page>(`/api/audit?page=${page}&size=${SIZE}${username ? `&username=${encodeURIComponent(username)}` : ''}`),
  })
  const fmt = new Intl.DateTimeFormat(i18n.language, { dateStyle: 'short', timeStyle: 'medium' })

  const cols: ColumnDef<Entry>[] = [
    { header: t('audit.when'), accessorFn: (e) => fmt.format(new Date(e.at)), enableSorting: false },
    { header: t('audit.who'), accessorFn: (e) => e.username ?? '—', enableSorting: false },
    { header: t('audit.what'), enableSorting: false, cell: ({ row }) => {
      const e = row.original
      return e.kind === 'CELLS'
        ? <div><span className="font-medium">{t('audit.cells')}</span> · {e.summary}<pre className="mt-1 whitespace-pre-wrap text-xs text-muted-foreground">{e.detail}</pre></div>
        : <span className="font-mono text-xs">{e.method} {e.path}</span>
    } },
  ]
  const total = q.data?.total ?? 0
  const pages = Math.max(1, Math.ceil(total / SIZE))
  return (<>
    <PageTitle>{t('audit.title')}</PageTitle>
    <div className="mb-3 flex items-center gap-2">
      <input aria-label={t('audit.who')} placeholder={t('audit.filterUser')} className="h-9 rounded-md border border-border bg-card px-2 text-sm"
        value={username} onChange={(e) => { setUsername(e.target.value); setPage(0) }} />
      <span className="ml-auto text-sm text-muted-foreground">{t('audit.page', { page: page + 1, pages, total })}</span>
      <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>{t('audit.prev')}</Button>
      <Button size="sm" variant="outline" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>{t('audit.next')}</Button>
    </div>
    <DataTable data={q.data?.items ?? []} columns={cols} getRowId={(e) => String(e.id)} paginate={false} />
  </>)
}
