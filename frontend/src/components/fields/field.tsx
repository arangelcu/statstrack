import { useId, type ReactNode } from 'react'
import { Label } from '@radix-ui/react-label'
import { cn } from '@/lib/utils'

export interface FieldProps { label: string; error?: string; hint?: string; className?: string }

/** Shared layout for every form field: label, control, hint and error. */
export function Field({ label, error, hint, className, children }: FieldProps & { children: (id: string) => ReactNode }) {
  const id = useId()
  return (
    <div className={cn('flex flex-col gap-1', className)}>
      <Label htmlFor={id} className="text-sm font-medium">{label}</Label>
      {children(id)}
      {hint && !error && <p className="text-xs text-muted-foreground">{hint}</p>}
      {error && <p role="alert" className="text-xs text-destructive">{error}</p>}
    </div>
  )
}
