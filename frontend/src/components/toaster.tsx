import { AlertTriangle, CheckCircle2, Info, X, XCircle } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast, useToasts, type ToastKind } from '@/lib/feedback'
import { cn } from '@/lib/utils'

const STYLE: Record<ToastKind, { box: string; Icon: typeof Info }> = {
  success: { box: 'border-green-600/40 bg-green-50 text-green-900 dark:bg-green-950 dark:text-green-100', Icon: CheckCircle2 },
  info: { box: 'border-blue-600/40 bg-blue-50 text-blue-900 dark:bg-blue-950 dark:text-blue-100', Icon: Info },
  warning: { box: 'border-amber-600/40 bg-amber-50 text-amber-900 dark:bg-amber-950 dark:text-amber-100', Icon: AlertTriangle },
  error: { box: 'border-destructive/50 bg-destructive-soft text-destructive', Icon: XCircle },
}

/** Messages that confirm the result of a request. They stack at the top right and fade away on their own. */
export function Toaster() {
  const { t } = useTranslation()
  const items = useToasts()
  return (
    <div className="pointer-events-none fixed right-3 top-14 z-[60] flex w-[min(24rem,calc(100vw-1.5rem))] flex-col gap-2" aria-live="polite">
      {items.map((it) => {
        const { box, Icon } = STYLE[it.kind]
        return (
          <div key={it.id} role={it.kind === 'error' ? 'alert' : 'status'} data-toast={it.kind}
            className={cn('pointer-events-auto flex items-start gap-2 rounded-lg border px-3 py-2 text-sm shadow-lg', box)}>
            <Icon size={16} className="mt-0.5 shrink-0" />
            <span className="flex-1">{it.text}</span>
            <button aria-label={t('common.close')} onClick={() => toast.dismiss(it.id)} className="rounded p-0.5 opacity-70 hover:opacity-100"><X size={14} /></button>
          </div>
        )
      })}
    </div>
  )
}
