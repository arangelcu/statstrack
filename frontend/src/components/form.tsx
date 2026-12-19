import { Save, X } from 'lucide-react'
import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'

const ValidContext = createContext(true)

/** A form that re-checks native validity on every change so its SAVE button stays disabled while it has errors. */
export function Form({ onSubmit, children, className }: { onSubmit: () => void; children: ReactNode; className?: string }) {
  const ref = useRef<HTMLFormElement>(null)
  const [valid, setValid] = useState(true)
  const check = () => setValid(ref.current?.checkValidity() ?? true)
  useEffect(check)
  return (
    <ValidContext.Provider value={valid}>
      <form ref={ref} noValidate className={className ?? 'flex flex-col gap-4'} onInput={check} onChange={check}
        onSubmit={(e) => { e.preventDefault(); if (ref.current?.checkValidity()) onSubmit() }}>
        {children}
      </form>
    </ValidContext.Provider>
  )
}

/** CANCEL and SAVE, bottom right, in a strip separated from the fields. */
export function FormFooter({ onCancel, disabled }: { onCancel: () => void; disabled?: boolean }) {
  const { t } = useTranslation()
  const valid = useContext(ValidContext)
  return (
    <div className="-mx-5 -mb-5 mt-2 flex justify-end gap-2 rounded-b-xl border-t border-border bg-muted px-5 py-3">
      <Button type="button" variant="outline" onClick={onCancel}><X size={14} />{t('common.cancel')}</Button>
      <Button type="submit" disabled={!valid || disabled}><Save size={14} />{t('common.save')}</Button>
    </div>
  )
}
