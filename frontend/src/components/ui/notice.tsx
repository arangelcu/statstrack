import { CircleAlert, CircleCheck, Info, TriangleAlert } from 'lucide-react'
import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

export type NoticeKind = 'success' | 'info' | 'warning' | 'error'

const STYLES: Record<NoticeKind, { box: string; Icon: typeof Info }> = {
  success: { box: 'border-success/40 bg-success-soft text-success', Icon: CircleCheck },
  info: { box: 'border-info/40 bg-info-soft text-info', Icon: Info },
  warning: { box: 'border-warning/40 bg-warning-soft text-warning', Icon: TriangleAlert },
  error: { box: 'border-destructive/40 bg-destructive-soft text-destructive', Icon: CircleAlert },
}

/** Inline notification: success in green, info, warning in amber and error in red, always with an icon. */
export function Notice({ kind, children, className }: { kind: NoticeKind; children: ReactNode; className?: string }) {
  const { box, Icon } = STYLES[kind]
  return (
    <div role={kind === 'error' ? 'alert' : 'status'} className={cn('mb-3 flex items-start gap-2 rounded-lg border px-3 py-2 text-sm', box, className)}>
      <Icon size={16} className="mt-0.5 shrink-0" /><span>{children}</span>
    </div>
  )
}
