import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Form, FormFooter } from '@/components/form'
import { SelectField, TextField } from '@/components/fields'
import { Notice } from '@/components/ui/notice'
import { PageTitle } from '@/components/ui/card'
import { api, type UserInfo } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { errorMessage } from '@/lib/errors'

/** Own profile: display name, language and password. */
export default function ProfilePage() {
  const { t } = useTranslation()
  const { user, updateUser } = useAuth()
  const [form, setForm] = useState({ displayName: user?.displayName ?? '', locale: user?.locale ?? 'es', currentPassword: '', newPassword: '' })
  const [msg, setMsg] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const save = useMutation({
    mutationFn: () => api.put<UserInfo>('/api/auth/me', {
      displayName: form.displayName, locale: form.locale,
      currentPassword: form.newPassword ? form.currentPassword : null, newPassword: form.newPassword || null,
    }),
    onSuccess: (u) => { updateUser(u); setForm({ ...form, currentPassword: '', newPassword: '' }); setMsg({ kind: 'success', text: t('profile.saved') }) },
    onError: (e) => setMsg({ kind: 'error', text: errorMessage(e, t) }),
  })
  return (<>
    <div className="mx-auto w-full max-w-xl">
      <PageTitle>{t('profile.title')}</PageTitle>
      {msg && <Notice kind={msg.kind}>{msg.text}</Notice>}
      <div className="rounded-xl border border-border bg-card p-5 shadow-sm">
        <Form onSubmit={() => save.mutate()}>
          <TextField label={t('users.username')} value={user?.username ?? ''} onChange={() => {}} disabled />
          <TextField label={t('common.name')} value={form.displayName} onChange={(v) => setForm({ ...form, displayName: v })} required />
          <SelectField label={t('profile.language')} value={form.locale} onChange={(v) => setForm({ ...form, locale: v })} options={[{ value: 'es', label: 'Español' }, { value: 'en', label: 'English' }]} />
          <h2>{t('profile.password')}</h2>
          <TextField label={t('profile.current')} type="password" autoComplete="current-password" value={form.currentPassword} onChange={(v) => setForm({ ...form, currentPassword: v })} required={!!form.newPassword} />
          <TextField label={t('profile.new')} type="password" autoComplete="new-password" minLength={8} value={form.newPassword} onChange={(v) => setForm({ ...form, newPassword: v })} hint={t('users.passwordHint')} />
          <FormFooter onCancel={() => setForm({ displayName: user?.displayName ?? '', locale: user?.locale ?? 'es', currentPassword: '', newPassword: '' })} />
        </Form>
      </div>
    </div>
  </>)
}
