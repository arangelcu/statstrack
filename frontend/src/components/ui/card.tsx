import type { LucideIcon } from 'lucide-react'
import { createContext, useContext, type HTMLAttributes, type ReactNode } from 'react'
import { cn } from '@/lib/utils'

export const Card = ({ className, ...p }: HTMLAttributes<HTMLDivElement>) =>
  <div className={cn('rounded-xl border border-border bg-inset p-4', className)} {...p} />

/** Icon of the current section, provided by the layout so every page heading carries it. */
export const PageIconContext = createContext<LucideIcon | null>(null)

/** Page heading: uppercase title with an optional record counter; pass `raw` when the title is data (keeps its capitalization). */
export const PageTitle = ({ children, actions, count, raw }: { children: ReactNode; actions?: ReactNode; count?: number; raw?: boolean }) => {
  const Icon = useContext(PageIconContext)
  return (
  <div className="mb-4 flex items-center justify-between gap-2">
    <h1 className={cn('flex items-center gap-3 text-lg font-semibold', raw && 'normal-case')}>
      {Icon && <span className="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-primary text-primary-foreground"><Icon size={20} /></span>}
      {children}
      {count !== undefined && <span className="rounded-full bg-muted px-2 py-0.5 text-xs font-medium normal-case text-muted-foreground" aria-label="count">{count}</span>}
    </h1>
    <div className="flex gap-2">{actions}</div>
  </div>
  )
}
