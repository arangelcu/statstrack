import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useParams } from 'react-router-dom'
import { GridView } from '@/components/grid-view'
import { Button } from '@/components/ui/button'
import { Card, PageTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { api, type Grid } from '@/lib/api'
import { errorMessage } from '@/lib/errors'

export default function EntryPage() {
  const { t } = useTranslation()
  const { periodId, entityId } = useParams()
  const qc = useQueryClient()
  const key = ['entry', periodId, entityId]
  const { data: grid } = useQuery({ queryKey: key, queryFn: () => api.get<Grid>(`/api/stats/entry?periodId=${periodId}&entityId=${entityId}`) })
  const [edits, setEdits] = useState<Record<string, string>>({})
  const [comment, setComment] = useState('')
  const [msg, setMsg] = useState('')

  const done = (g: Grid, m = '') => { qc.setQueryData(key, g); setEdits({}); setMsg(m) }
  const fail = (e: unknown) => setMsg(errorMessage(e, t))

  const start = useMutation({ mutationFn: () => api.post<Grid>(`/api/stats/entry/start?periodId=${periodId}&entityId=${entityId}`), onSuccess: (g) => done(g), onError: fail })
  const save = useMutation({
    mutationFn: () => api.put<Grid>(`/api/stats/submissions/${grid!.submissionId}/values`, {
      cells: Object.entries(edits).map(([k, v]) => { const [rowId, columnId] = k.split(':').map(Number); return { rowId, columnId, value: v.trim() === '' ? null : Number(v) } }),
    }),
    onSuccess: (g) => done(g, t('entry.saved')), onError: fail,
  })
  const act = useMutation({
    mutationFn: async (a: 'submit' | 'approve' | 'return') => {
      if (Object.keys(edits).length > 0 && a === 'submit') await save.mutateAsync()
      return api.post<Grid>(`/api/stats/submissions/${grid!.submissionId}/${a}`, { comment })
    },
    onSuccess: (g) => done(g), onError: fail,
  })

  if (!grid) return <p>{t('common.loading')}</p>
  const dirty = Object.keys(edits).length > 0
  return (<>
    <PageTitle actions={<>
      {!grid.submissionId && <Button onClick={() => start.mutate()}>{t('entry.start')}</Button>}
      {grid.editable && <Button variant="outline" disabled={!dirty} onClick={() => save.mutate()}>{t('common.save')}</Button>}
      {grid.editable && <Button onClick={() => act.mutate('submit')}>{t('entry.submit')}</Button>}
    </>}>{t('entry.title')} {grid.status && <span className="ml-2 rounded bg-muted px-2 py-0.5 text-sm">{t(`status.${grid.status}`)}</span>}</PageTitle>
    {msg && <p role="status" className="mb-2 text-sm text-primary">{msg}</p>}
    {!grid.submissionId && <p className="mb-3 text-sm text-muted-foreground">{t('entry.notStarted')}</p>}
    {grid.comment && <Card className="mb-3 text-sm">{t('entry.comment')}: {grid.comment}</Card>}
    <GridView grid={grid} edits={edits} onEdit={(r, c, v) => setEdits((e) => ({ ...e, [`${r}:${c}`]: v }))} />
    {grid.status === 'SUBMITTED' && (
      <div className="mt-4 flex items-center gap-2">
        <Input className="max-w-xs" placeholder={t('entry.comment')} value={comment} onChange={(e) => setComment(e.target.value)} />
        <Button onClick={() => act.mutate('approve')}>{t('entry.approve')}</Button>
        <Button variant="outline" onClick={() => act.mutate('return')}>{t('entry.return')}</Button>
      </div>)}
  </>)
}
