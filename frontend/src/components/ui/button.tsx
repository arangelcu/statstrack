import { Slot } from '@radix-ui/react-slot'
import { cva, type VariantProps } from 'class-variance-authority'
import type { ButtonHTMLAttributes } from 'react'
import { cn } from '@/lib/utils'

/**
 * Buttons: uppercase label, icon always before the text, the accent color only on the single primary button.
 * `icon` is the small tertiary button (white, light border, color only on the icon) used for row actions.
 */
const variants = cva(
  'inline-flex items-center justify-center gap-2 rounded-lg text-xs font-semibold uppercase tracking-wider transition-colors duration-150 disabled:pointer-events-none disabled:opacity-50 active:scale-[0.98]',
  {
    variants: {
      variant: {
        default: 'bg-primary text-primary-foreground hover:brightness-90',
        outline: 'border border-border bg-card text-foreground hover:bg-muted',
        ghost: 'text-foreground hover:bg-muted',
        icon: 'border border-border bg-card text-primary hover:bg-muted',
        destructive: 'bg-destructive text-white hover:brightness-90',
      },
      size: { default: 'h-10 px-4', sm: 'h-8 px-3', icon: 'h-8 w-8 p-0' },
    },
    defaultVariants: { variant: 'default', size: 'default' },
  },
)

interface Props extends ButtonHTMLAttributes<HTMLButtonElement>, VariantProps<typeof variants> { asChild?: boolean }

export function Button({ className, variant, size, asChild, title, ...props }: Props) {
  const Comp = asChild ? Slot : 'button'
  const icon = size === 'icon'
  return <Comp className={cn(variants({ variant: icon && (!variant || variant === 'default') ? 'icon' : variant, size }), className)}
    title={title ?? (icon ? props['aria-label'] : undefined)} {...props} />
}
