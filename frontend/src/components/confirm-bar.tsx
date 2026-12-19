import { Check, Trash2, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'

interface Props { message: string; onCancel: () => void; onConfirm: () => void; destructive?: boolean }

/** Inline confirmation shown above the list (no modal): the destructive action is red, CANCEL is the neutral one. */
export function ConfirmBar({ message, onCancel, onConfirm, destructive }: Props) {
  const { t } = useTranslation()
  return (
    <div role="alertdialog" aria-label={message} className="mb-3 flex items-center justify-between gap-3 rounded-lg border border-destructive/40 bg-destructive-soft px-3 py-2 text-sm">
      <span>{message}</span>
      <span className="flex gap-2">
        <Button size="sm" variant="outline" onClick={onCancel}><X size={14} />{t('common.cancel')}</Button>
        <Button size="sm" variant={destructive ? 'destructive' : 'default'} onClick={onConfirm}>
          {destructive ? <Trash2 size={14} /> : <Check size={14} />}{destructive ? t('common.delete') : t('common.confirmAction')}
        </Button>
      </span>
    </div>
  )
}
