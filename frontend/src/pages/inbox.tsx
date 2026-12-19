import { useQuery } from '@tanstack/react-query'
import type { ColumnDef } from '@tanstack/react-table'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { DataTable } from '@/components/data-table/data-table'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { PageTitle } from '@/components/ui/card'
import { api, type InboxItem } from '@/lib/api'

export default function InboxPage() {
  const { t } = useTranslation()
  const { data = [], isLoading } = useQuery({ queryKey: ['inbox'], queryFn: () => api.get<InboxItem[]>('/api/stats/inbox') })
  const overdue = data.filter((r) => r.overdue).length
  const cols: ColumnDef<InboxItem>[] = [
    { header: t('common.model'), accessorFn: (r) => `${r.modelCode} · ${r.modelName}` },
    { header: t('common.period'), accessorKey: 'periodLabel' },
    { header: t('common.entity'), accessorKey: 'entityName' },
    { header: t('inbox.due'), accessorFn: (r) => r.endDate ?? '' },
    { header: t('common.status'), accessorFn: (r) => t(`status.${r.status ?? 'none'}`),
      cell: ({ row }) => (<span className={row.original.overdue ? 'font-medium text-destructive' : ''}>
        {t(`status.${row.original.status ?? 'none'}`)}{row.original.overdue ? ` · ${t('inbox.overdue')}` : ''}</span>) },
    { id: 'go', header: '', enableSorting: false, cell: ({ row }) => (
      <Button asChild size="sm"><Link to={`/entry/${row.original.periodId}/${row.original.entityId}`}>{t('inbox.fill')}</Link></Button>) },
  ]
  return (<>
    <PageTitle count={data.length}>{t('inbox.title')}</PageTitle>
    {overdue > 0 && <Notice kind="warning" className="mb-3">{t('inbox.overdueNotice', { count: overdue })}</Notice>}
    {isLoading ? <p>{t('common.loading')}</p> : <DataTable data={data} columns={cols} emptyLabel={t('inbox.empty')} />}
  </>)
}
