import { ChevronLeft, ChevronRight, X } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'

/** Step-by-step help for one screen, shown inline above the content (not as a modal) from the footer's Help button. */
export function TourPanel({ onClose, tour }: { onClose: () => void; tour: { key: string; steps: number } }) {
  const { t } = useTranslation()
  const [step, setStep] = useState(0)
  const last = step === tour.steps - 1
  return (
    <section aria-label={t(`tour.${tour.key}.title`)} className="mb-4 rounded-xl border border-primary/40 bg-inset p-4 shadow-sm">
      <div className="mb-2 flex items-center justify-between">
        <h2>{t(`tour.${tour.key}.title`)} · {t('tour.step', { n: step + 1, total: tour.steps })}</h2>
        <Button size="icon" aria-label={t('tour.close')} onClick={onClose}><X size={14} /></Button>
      </div>
      <h3 className="mb-1 text-sm font-semibold">{t(`tour.${tour.key}.s${step}.title`)}</h3>
      <p className="mb-3 text-sm text-muted-foreground">{t(`tour.${tour.key}.s${step}.body`)}</p>
      <div className="flex justify-between">
        <Button size="sm" variant="outline" disabled={step === 0} onClick={() => setStep(step - 1)}><ChevronLeft size={14} />{t('table.prev')}</Button>
        {last ? <Button size="sm" onClick={onClose}>{t('tour.close')}</Button>
          : <Button size="sm" onClick={() => setStep(step + 1)}>{t('table.next')}<ChevronRight size={14} /></Button>}
      </div>
    </section>
  )
}
