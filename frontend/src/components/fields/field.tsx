import { useId, useState, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { CircleAlert } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface FieldProps { label: string; error?: string; hint?: string; className?: string; required?: boolean }

/**
 * Shared layout for every form field: the label sits inside the control and floats to the top border when the
 * control is focused or filled. Required fields carry an asterisk; the "required" message only appears after the
 * user leaves an empty field, as soft helper text under it (never as a summary at the top of the form).
 */
export function Field({ label, error, hint, className, required, empty, floatAlways, children }:
  FieldProps & { empty?: boolean; floatAlways?: boolean; children: (id: string) => ReactNode }) {
  const { t } = useTranslation()
  const id = useId()
  const [touched, setTouched] = useState(false)
  const message = error ?? (touched && required && empty ? t('form.required') : undefined)
  return (
    <div className={cn('flex flex-col gap-1', className)} onBlur={() => setTouched(true)}>
      <div className="relative">
        {children(id)}
        <label htmlFor={id} className={cn(
          'pointer-events-none absolute left-2 bg-card px-1 text-muted-foreground transition-all duration-150',
          floatAlways
            ? '-top-2 text-[11px]'
            : 'top-2.5 text-sm peer-focus:-top-2 peer-focus:text-[11px] peer-focus:text-primary peer-[:not(:placeholder-shown)]:-top-2 peer-[:not(:placeholder-shown)]:text-[11px]',
        )}>{label}{required && <span aria-hidden="true"> *</span>}</label>
      </div>
      {hint && !message && <p className="px-1 text-xs text-muted-foreground">{hint}</p>}
      {message && <p role="alert" className="flex items-center gap-1 px-1 text-xs text-destructive"><CircleAlert size={12} />{message}</p>}
    </div>
  )
}
