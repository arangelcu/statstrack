import { Loader2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useBusy } from '@/lib/feedback'

/** Translucent mask over the whole interface while a request that changes data is running. It appears only if the request takes noticeable time, so quick ones do not flash it. */
export function BusyMask() {
  const { t } = useTranslation()
  const busy = useBusy() > 0
  const [show, setShow] = useState(false)
  useEffect(() => {
    if (!busy) { setShow(false); return }
    const id = setTimeout(() => setShow(true), 200)
    return () => clearTimeout(id)
  }, [busy])
  if (!show) return null
  return (
    <div role="status" aria-live="polite" aria-busy="true" className="fixed inset-0 z-[55] grid cursor-progress place-items-center bg-background/60 backdrop-blur-[1px]">
      <div className="flex items-center gap-3 rounded-lg border border-border bg-card px-4 py-3 text-sm font-medium shadow-lg">
        <Loader2 size={18} className="animate-spin text-primary" />{t('common.working')}
      </div>
    </div>
  )
}
