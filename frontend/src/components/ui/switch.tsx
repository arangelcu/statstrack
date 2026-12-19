import { cn } from '@/lib/utils'

interface Props { checked: boolean; onChange?: (v: boolean) => void; label: string; disabled?: boolean }

/** Status control shown as a switch followed by its text, so state never relies on color alone. */
export function Switch({ checked, onChange, label, disabled }: Props) {
  return (
    <button type="button" role="switch" aria-checked={checked} disabled={disabled || !onChange} onClick={() => onChange?.(!checked)}
      className="inline-flex items-center gap-2 text-sm disabled:cursor-default">
      <span className={cn('relative h-5 w-9 rounded-full transition-colors', checked ? 'bg-primary' : 'bg-border')}>
        <span className={cn('absolute top-0.5 h-4 w-4 rounded-full bg-white shadow transition-all', checked ? 'left-[1.1rem]' : 'left-0.5')} />
      </span>
      {label}
    </button>
  )
}
