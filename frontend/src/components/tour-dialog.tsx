import { ChevronLeft, ChevronRight, X } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'

/** Step-by-step help for one screen, opened from the footer's Help button. */
export function TourDialog({ open, onOpenChange, tour }: { open: boolean; onOpenChange: (o: boolean) => void; tour: { key: string; steps: number } }) {
  const { t } = useTranslation()
  const [step, setStep] = useState(0)
  const last = step === tour.steps - 1
  return (
    <Dialog open={open} onOpenChange={(o) => { if (!o) setStep(0); onOpenChange(o) }} title={t(`tour.${tour.key}.title`)}>
      <p className="mb-1 text-xs text-muted-foreground">{t('tour.step', { n: step + 1, total: tour.steps })}</p>
      <h3 className="mb-1 text-sm font-semibold">{t(`tour.${tour.key}.s${step}.title`)}</h3>
      <p className="mb-4 text-sm text-muted-foreground">{t(`tour.${tour.key}.s${step}.body`)}</p>
      <div className="-mx-5 -mb-5 flex justify-between gap-2 rounded-b-xl border-t border-border bg-muted px-5 py-3">
        <Button variant="outline" disabled={step === 0} onClick={() => setStep(step - 1)}><ChevronLeft size={14} />{t('table.prev')}</Button>
        {last
          ? <Button onClick={() => { setStep(0); onOpenChange(false) }}><X size={14} />{t('tour.close')}</Button>
          : <Button onClick={() => setStep(step + 1)}>{t('table.next')}<ChevronRight size={14} /></Button>}
      </div>
    </Dialog>
  )
}
