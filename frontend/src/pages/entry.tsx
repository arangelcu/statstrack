import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useParams } from 'react-router-dom'
import { GridView } from '@/components/grid-view'
import { RecordsEditor } from '@/components/records-editor'
import { Button } from '@/components/ui/button'
import { Notice } from '@/components/ui/notice'
import { FileButton } from '@/components/file-button'
import { Card, PageTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { api, type Grid, type RecordRow } from '@/lib/api'
import { errorMessage } from '@/lib/errors'

export default function EntryPage() {
  const { t } = useTranslation()
  const { periodId, entityId } = useParams()
  const qc = useQueryClient()
  const key = ['entry', periodId, entityId]
  const { data: grid } = useQuery({ queryKey: key, queryFn: () => api.get<Grid>(`/api/stats/entry?periodId=${periodId}&entityId=${entityId}`) })
  const [edits, setEdits] = useState<Record<string, string>>({})
  const [recs, setRecs] = useState<RecordRow[] | null>(null)
  const [comment, setComment] = useState('')
  const [msg, setMsg] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)

  const done = (g: Grid, m = '') => { qc.setQueryData(key, g); setEdits({}); setRecs(null); setMsg(m ? { kind: 'success', text: m } : null) }
  const fail = (e: unknown) => setMsg({ kind: 'error', text: errorMessage(e, t) })

  const start = useMutation({ mutationFn: () => api.post<Grid>(`/api/stats/entry/start?periodId=${periodId}&entityId=${entityId}`), onSuccess: (g) => done(g), onError: fail })
  const save = useMutation({
    mutationFn: () => api.put<Grid>(`/api/stats/submissions/${grid!.submissionId}/values`, {
      cells: Object.entries(edits).map(([k, v]) => { const [rowId, columnId] = k.split(':').map(Number); return { rowId, columnId, value: v.trim() === '' ? null : Number(v) } }),
    }),
    onSuccess: (g) => done(g, t('entry.saved')), onError: fail,
  })
  const saveRecs = useMutation({
    mutationFn: () => api.put<Grid>(`/api/stats/submissions/${grid!.submissionId}/records`, { records: (recs ?? []).map((r) => ({ values: r.values })) }),
    onSuccess: (g) => done(g, t('entry.saved')), onError: fail,
  })
  const importXlsx = useMutation({
    mutationFn: (f: File) => api.upload<{ cells: number; ignored: string[]; grid: Grid }>(`/api/stats/submissions/${grid!.submissionId}/import`, f),
    onSuccess: (r) => done(r.grid, t('import.gridResult', { cells: r.cells, ignored: r.ignored.length }) + (r.ignored.length ? ` — ${r.ignored.slice(0, 5).join('; ')}` : '')), onError: fail,
  })
  const act = useMutation({
    mutationFn: async (a: 'submit' | 'approve' | 'return') => {
      if (Object.keys(edits).length > 0 && a === 'submit') await save.mutateAsync()
      if (recs && a === 'submit') await saveRecs.mutateAsync()
      return api.post<Grid>(`/api/stats/submissions/${grid!.submissionId}/${a}`, { comment })
    },
    onSuccess: (g) => done(g), onError: fail,
  })

  if (!grid) return <p>{t('common.loading')}</p>
  const isRecords = grid.shape === 'RECORDS'
  const dirty = Object.keys(edits).length > 0 || recs !== null
  return (<>
    <PageTitle actions={<>
      {!grid.submissionId && <Button onClick={() => start.mutate()}>{t('entry.start')}</Button>}
      {grid.editable && <FileButton label={t('import.grid')} onFile={(f) => importXlsx.mutate(f)} />}
      {grid.editable && <Button variant="outline" disabled={!dirty} onClick={() => (isRecords ? saveRecs.mutate() : save.mutate())}>{t('common.save')}</Button>}
      {grid.editable && <Button onClick={() => act.mutate('submit')}>{t('entry.submit')}</Button>}
    </>}>{t('entry.title')} {grid.status && <span className="ml-2 rounded bg-muted px-2 py-0.5 text-sm">{t(`status.${grid.status}`)}</span>}</PageTitle>
    {msg && <Notice kind={msg.kind}>{msg.text}</Notice>}
    {!grid.submissionId && <p className="mb-3 text-sm text-muted-foreground">{t('entry.notStarted')}</p>}
    {grid.comment && <Card className="mb-3 text-sm">{t('entry.comment')}: {grid.comment}</Card>}
    {isRecords
      ? (grid.submissionId && <RecordsEditor columns={grid.columns} records={recs ?? grid.records ?? []} editable={grid.editable} onChange={setRecs} />)
      : <GridView grid={grid} edits={edits} onEdit={(r, c, v) => setEdits((e) => ({ ...e, [`${r}:${c}`]: v }))} />}
    {grid.status === 'SUBMITTED' && (
      <div className="mt-4 flex items-center gap-2">
        <Input className="max-w-xs" placeholder={t('entry.comment')} value={comment} onChange={(e) => setComment(e.target.value)} />
        <Button onClick={() => act.mutate('approve')}>{t('entry.approve')}</Button>
        <Button variant="outline" onClick={() => act.mutate('return')}>{t('entry.return')}</Button>
      </div>)}
  </>)
}
