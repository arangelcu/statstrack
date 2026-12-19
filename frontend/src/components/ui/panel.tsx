import { ArrowLeft } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'

interface Props { open: boolean; onOpenChange: (o: boolean) => void; title: string; notice?: ReactNode; children: ReactNode }

/**
 * Inline form panel: instead of a modal, the page hides its list and shows this panel in the same place.
 * The back button returns to the list; forms inside use FormFooter for CANCEL and SAVE.
 */
export function Panel({ open, onOpenChange, title, notice, children }: Props) {
  const { t } = useTranslation()
  if (!open) return null
  return (
    <section className="mx-auto w-full max-w-2xl">
      <div className="mb-4 flex items-center gap-3">
        <Button size="icon" aria-label={t('common.back')} onClick={() => onOpenChange(false)}><ArrowLeft size={14} /></Button>
        <h1 className="text-lg font-semibold">{title}</h1>
      </div>
      {notice}
      <div className="rounded-xl border border-border bg-card p-5 shadow-sm">{children}</div>
    </section>
  )
}
