import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { TextField } from '@/components/fields'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Splash } from '@/components/splash'
import { useAuth } from '@/lib/auth'

export default function Login() {
  const { t, i18n } = useTranslation()
  const { login } = useAuth()
  const nav = useNavigate()
  const [tenant, setTenant] = useState('demo')
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true); setError('')
    try { await login(tenant, username, password); nav('/') } catch { setError(t('login.error')); setBusy(false) }
  }
  return (
    <div className="grid min-h-screen place-items-center p-4">
      {busy && <Splash message={t('splash.signing')} />}
      <Card className="w-full max-w-sm">
        <div className="mb-4 flex items-start justify-between">
          <div>
            <h1 className="text-2xl font-bold text-primary">{t('app.name')}</h1>
            <p className="text-sm text-muted-foreground">{t('app.tagline')}</p>
          </div>
          <button className="text-xs underline" onClick={() => i18n.changeLanguage(i18n.language === 'es' ? 'en' : 'es')}>
            {i18n.language === 'es' ? 'EN' : 'ES'}
          </button>
        </div>
        <form onSubmit={submit} className="flex flex-col gap-3">
          <TextField label={t('login.tenant')} value={tenant} onChange={setTenant} />
          <TextField label={t('login.username')} value={username} onChange={setUsername} autoComplete="username" />
          <TextField label={t('login.password')} type="password" value={password} onChange={setPassword} error={error} autoComplete="current-password" />
          <Button type="submit" disabled={busy}>{t('login.submit')}</Button>
          <p className="text-xs text-muted-foreground">{t('login.demo')}</p>
        </form>
      </Card>
    </div>
  )
}
