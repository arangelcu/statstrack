import type { InputHTMLAttributes } from 'react'
import { cn } from '@/lib/utils'

/** Text control used inside a floating-label Field: the empty placeholder lets CSS detect "has a value". */
export function Input({ className, ...props }: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input placeholder=" "
      className={cn('peer h-10 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none transition-colors focus:border-primary focus-visible:ring-2 focus-visible:ring-primary/40 disabled:bg-muted aria-[invalid=true]:border-destructive', className)}
      {...props}
    />
  )
}
