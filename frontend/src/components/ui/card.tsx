import type { HTMLAttributes } from 'react'
import { cn } from '@/lib/utils'

export const Card = ({ className, ...p }: HTMLAttributes<HTMLDivElement>) =>
  <div className={cn('rounded-lg border border-border bg-card p-4 shadow-sm', className)} {...p} />

export const PageTitle = ({ children, actions }: { children: React.ReactNode; actions?: React.ReactNode }) => (
  <div className="mb-4 flex items-center justify-between gap-2">
    <h1 className="text-xl font-semibold">{children}</h1>
    <div className="flex gap-2">{actions}</div>
  </div>
)
