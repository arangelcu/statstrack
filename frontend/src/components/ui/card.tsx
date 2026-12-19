import type { HTMLAttributes, ReactNode } from 'react'
import { cn } from '@/lib/utils'

export const Card = ({ className, ...p }: HTMLAttributes<HTMLDivElement>) =>
  <div className={cn('rounded-xl border border-border bg-card p-4 shadow-sm', className)} {...p} />

/** Page heading: uppercase title with an optional record counter; pass `raw` when the title is data (keeps its capitalization). */
export const PageTitle = ({ children, actions, count, raw }: { children: ReactNode; actions?: ReactNode; count?: number; raw?: boolean }) => (
  <div className="mb-4 flex items-center justify-between gap-2">
    <h1 className={cn('flex items-center gap-2 text-lg font-semibold', raw && 'normal-case')}>
      {children}
      {count !== undefined && <span className="rounded-full bg-muted px-2 py-0.5 text-xs font-medium normal-case text-muted-foreground" aria-label="count">{count}</span>}
    </h1>
    <div className="flex gap-2">{actions}</div>
  </div>
)
