import { Building2, BookOpen, Inbox, LogOut, Sigma, SlidersHorizontal, Users, History } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { NavLink, Navigate, Outlet } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/lib/auth'
import { cn } from '@/lib/utils'

export default function Layout() {
  const { t, i18n } = useTranslation()
  const { user, loading, logout } = useAuth()
  if (loading) return <p className="p-6">{t('common.loading')}</p>
  if (!user) return <Navigate to="/login" replace />
  const admin = user.role === 'ADMIN' || user.role === 'SUPERADMIN'
  const links = [
    { to: '/', icon: Inbox, label: t('nav.inbox'), show: true, end: true },
    { to: '/summary', icon: Sigma, label: t('nav.summary'), show: true },
    { to: '/entities', icon: Building2, label: t('nav.entities'), show: true },
    { to: '/nomenclators', icon: BookOpen, label: t('nav.nomenclators'), show: true },
    { to: '/models', icon: SlidersHorizontal, label: t('nav.models'), show: admin },
    { to: '/users', icon: Users, label: t('nav.users'), show: admin },
    { to: '/audit', icon: History, label: t('nav.audit'), show: admin },
  ]
  return (
    <div className="grid min-h-screen grid-cols-[14rem_1fr]">
      <aside className="flex flex-col gap-1 border-r border-border bg-card p-3">
        <div className="mb-3 px-2 text-lg font-bold text-primary">{t('app.name')}</div>
        {links.filter((l) => l.show).map((l) => (
          <NavLink key={l.to} to={l.to} end={l.end}
            className={({ isActive }) => cn('flex items-center gap-2 rounded-md px-2 py-2 text-sm hover:bg-muted', isActive && 'bg-muted font-medium text-primary')}>
            <l.icon size={16} />{l.label}
          </NavLink>
        ))}
        <div className="mt-auto flex flex-col gap-2 border-t border-border pt-3 text-sm">
          <span className="px-2">{user.displayName}<br /><span className="text-xs text-muted-foreground">{user.tenant} · {user.role}</span></span>
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={() => i18n.changeLanguage(i18n.language === 'es' ? 'en' : 'es')}>{i18n.language === 'es' ? 'EN' : 'ES'}</Button>
            <Button variant="ghost" size="sm" onClick={logout}><LogOut size={14} />{t('nav.logout')}</Button>
          </div>
        </div>
      </aside>
      <main className="p-6"><Outlet /></main>
    </div>
  )
}
