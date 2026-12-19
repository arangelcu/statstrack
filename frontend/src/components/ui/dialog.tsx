import * as D from '@radix-ui/react-dialog'
import { X } from 'lucide-react'
import type { ReactNode } from 'react'

interface Props { open: boolean; onOpenChange: (o: boolean) => void; title: string; children: ReactNode }

/** Modal dialog built on Radix; the app's single dialog primitive. */
export function Dialog({ open, onOpenChange, title, children }: Props) {
  return (
    <D.Root open={open} onOpenChange={onOpenChange}>
      <D.Portal>
        <D.Overlay className="fixed inset-0 bg-black/45" />
        <D.Content className="fixed left-1/2 top-1/2 max-h-[90vh] w-[min(34rem,92vw)] -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-xl bg-card p-5 shadow-xl">
          <div className="mb-4 flex items-center justify-between">
            <D.Title className="text-sm font-semibold uppercase tracking-wider">{title}</D.Title>
            <D.Close aria-label="close" title="close" className="rounded p-1 text-muted-foreground hover:bg-muted"><X size={16} /></D.Close>
          </div>
          <D.Description className="sr-only">{title}</D.Description>
          {children}
        </D.Content>
      </D.Portal>
    </D.Root>
  )
}
