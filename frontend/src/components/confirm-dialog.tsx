import { Check, Trash2, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'

interface Props { open: boolean; onOpenChange: (o: boolean) => void; title: string; onConfirm: () => void; destructive?: boolean }

/** Confirmation: the destructive action is red, CANCEL is the neutral secondary button. */
export function ConfirmDialog({ open, onOpenChange, title, onConfirm, destructive }: Props) {
  const { t } = useTranslation()
  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={title}>
      <p className="mb-4 text-sm text-muted-foreground">{t('common.confirm')}</p>
      <div className="-mx-5 -mb-5 flex justify-end gap-2 rounded-b-xl border-t border-border bg-muted px-5 py-3">
        <Button variant="outline" onClick={() => onOpenChange(false)}><X size={14} />{t('common.cancel')}</Button>
        <Button variant={destructive ? 'destructive' : 'default'} onClick={() => { onConfirm(); onOpenChange(false) }}>
          {destructive ? <Trash2 size={14} /> : <Check size={14} />}{destructive ? t('common.delete') : t('common.confirmAction')}
        </Button>
      </div>
    </Dialog>
  )
}
