import { Sigma } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'

/** Full-screen loading page: shown from the moment "Sign in" is pressed until the app is ready. */
export function Splash({ message }: { message?: string }) {
  const { t } = useTranslation()
  const [slow, setSlow] = useState(false)
  // A sleeping free-tier server can take a while to answer; explain it instead of leaving a blank wait.
  useEffect(() => { const id = setTimeout(() => setSlow(true), 4000); return () => clearTimeout(id) }, [])
  return (
    <div role="status" aria-live="polite" className="fixed inset-0 z-50 grid place-items-center bg-shell text-shell-foreground">
      <div className="flex flex-col items-center gap-5 px-6 text-center">
        <div className="flex items-center gap-3">
          <span className="grid h-12 w-12 place-items-center rounded-xl bg-primary text-primary-foreground"><Sigma size={26} /></span>
          <span className="text-2xl font-bold uppercase tracking-widest">{t('app.name')}</span>
        </div>
        <div className="h-1 w-48 overflow-hidden rounded bg-white/10"><div className="splash-bar h-full w-1/3 rounded bg-primary" /></div>
        <p className="text-sm text-shell-muted">{message ?? t('splash.loading')}</p>
        {slow && <p className="max-w-xs text-xs text-shell-muted">{t('splash.slow')}</p>}
      </div>
    </div>
  )
}
