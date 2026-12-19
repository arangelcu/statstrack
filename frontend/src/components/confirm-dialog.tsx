import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'

interface Props { open: boolean; onOpenChange: (o: boolean) => void; title: string; onConfirm: () => void; destructive?: boolean }

export function ConfirmDialog({ open, onOpenChange, title, onConfirm, destructive }: Props) {
  const { t } = useTranslation()
  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={title}>
      <p className="mb-4 text-sm text-muted-foreground">{t('common.confirm')}</p>
      <div className="flex justify-end gap-2">
        <Button variant="outline" onClick={() => onOpenChange(false)}>{t('common.cancel')}</Button>
        <Button variant={destructive ? 'destructive' : 'default'} onClick={() => { onConfirm(); onOpenChange(false) }}>{t('common.confirm')}</Button>
      </div>
    </Dialog>
  )
}
