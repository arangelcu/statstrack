import { useQuery } from '@tanstack/react-query'
import { Bell, Building2, Moon, Sun, BookOpen, ChevronRight, CircleHelp, History, Inbox, Languages, LogOut, Menu, Search, Sigma, SlidersHorizontal, Users } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, NavLink, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { TourPanel } from '@/components/tour-dialog'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { applyTheme, currentTheme, type Theme } from '@/lib/theme'
import { TOURS } from '@/lib/tours'
import { cn } from '@/lib/utils'

const START_YEAR = 2026

/** App shell: dark-gray top bar, collapsible side menu and footer around the content. Colors come from theme tokens. */
export default function Layout() {
  const { t, i18n } = useTranslation()
  const { user, loading, logout } = useAuth()
  const nav = useNavigate()
  const loc = useLocation()
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem('menu') === 'collapsed')
  const [query, setQuery] = useState('')
  const [theme, setTheme] = useState<Theme>(currentTheme)
  const [tourOpen, setTourOpen] = useState(false)
  const pending = useQuery({ queryKey: ['inbox-count'], enabled: !!user, refetchInterval: 60_000,
    queryFn: () => api.get<{ status: string | null }[]>('/api/stats/inbox') })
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
  ].filter((l) => l.show)

  const toggle = () => { const next = !collapsed; setCollapsed(next); localStorage.setItem('menu', next ? 'collapsed' : 'expanded') }
  const matches = query.trim() ? links.filter((l) => l.label.toLowerCase().includes(query.trim().toLowerCase())) : []
  const todo = pending.data?.filter((i) => i.status === null || i.status === 'DRAFT' || i.status === 'RETURNED').length ?? 0
  const year = new Date().getFullYear()
  const tour = TOURS[loc.pathname]
  const switchTheme = () => { const next: Theme = theme === 'dark' ? 'light' : 'dark'; applyTheme(next); setTheme(next) }
  const current = links.find((l) => (l.end ? loc.pathname === l.to : loc.pathname.startsWith(l.to)))

  return (
    <div className="flex min-h-screen flex-col">
      <header className="flex h-12 items-center gap-3 bg-shell px-3 text-shell-foreground">
        <button aria-label={t('nav.toggle')} title={t('nav.toggle')} onClick={toggle} className="rounded p-1.5 hover:bg-shell-hover"><Menu size={18} /></button>
        <Link to="/" className="text-sm font-bold uppercase tracking-widest">{t('app.name')}</Link>
        <span className="ml-2 rounded bg-white/10 px-2 py-0.5 text-xs font-semibold uppercase tracking-wider text-white" title={t('nav.tenant')}>{user.tenant}</span>
        <div className="relative mx-auto w-full max-w-md">
          <Search size={14} className="absolute left-2.5 top-2.5 text-shell-muted" />
          <input aria-label={t('nav.search')} placeholder={t('nav.search')} value={query} onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter' && matches[0]) { nav(matches[0].to); setQuery('') } if (e.key === 'Escape') setQuery('') }}
            className="h-8 w-full rounded-lg border border-white/10 bg-white/10 pl-8 pr-3 text-sm text-white placeholder:text-shell-muted focus:bg-white/15 focus:outline-none" />
          {matches.length > 0 && (
            <ul className="absolute z-20 mt-1 w-full overflow-hidden rounded-lg border border-border bg-card py-1 text-sm text-foreground shadow-lg">
              {matches.map((m) => <li key={m.to}><Link to={m.to} onClick={() => setQuery('')} className="flex items-center gap-2 px-3 py-2 hover:bg-muted"><m.icon size={14} />{m.label}</Link></li>)}
            </ul>
          )}
        </div>
        <Link to="/" aria-label={t('nav.pending', { count: todo })} title={t('nav.pending', { count: todo })} className="relative rounded p-1.5 hover:bg-shell-hover">
          <Bell size={18} />
          {todo > 0 && <span className="absolute -right-0.5 -top-0.5 grid h-4 min-w-4 place-items-center rounded-full bg-primary px-1 text-[10px] font-bold text-primary-foreground">{todo}</span>}
        </Link>
        <button aria-label={t('nav.theme')} title={t('nav.theme')} onClick={switchTheme} className="rounded p-1.5 hover:bg-shell-hover">{theme === 'dark' ? <Sun size={16} /> : <Moon size={16} />}</button>
        <button aria-label={t('nav.language')} title={t('nav.language')} onClick={() => i18n.changeLanguage(i18n.language === 'es' ? 'en' : 'es')}
          className="flex items-center gap-1 rounded p-1.5 text-xs font-semibold hover:bg-shell-hover"><Languages size={16} />{i18n.language === 'es' ? 'EN' : 'ES'}</button>
      </header>

      <div className="flex flex-1">
        <aside className={cn('flex shrink-0 flex-col bg-shell py-2 text-shell-foreground transition-[width] duration-150', collapsed ? 'w-14' : 'w-56')}>
          <nav className="flex flex-col gap-0.5">
            {links.map((l) => (
              <NavLink key={l.to} to={l.to} end={l.end} title={collapsed ? l.label : undefined}
                className={({ isActive }) => cn('relative flex h-10 items-center gap-3 px-4 text-sm font-medium hover:bg-shell-hover', collapsed && 'justify-center px-0',
                  isActive && 'bg-shell-hover text-primary-foreground')}>
                {({ isActive }) => (<>
                  {isActive && <span className="absolute inset-y-0 left-0 w-1 bg-primary" />}
                  <l.icon size={18} className={isActive ? 'text-[color-mix(in_oklab,var(--color-primary)_60%,white)]' : undefined} />
                  {!collapsed && <><span className="flex-1 uppercase tracking-wider">{l.label}</span>{isActive && <ChevronRight size={14} />}</>}
                </>)}
              </NavLink>
            ))}
          </nav>
          <div className={cn('mt-auto flex flex-col gap-1 border-t border-white/10 px-3 pt-3 text-xs', collapsed && 'items-center px-0')}>
            {!collapsed && <span className="px-1 text-shell-muted"><span className="block font-semibold text-shell-foreground">{user.displayName}</span>{user.role}</span>}
            <button onClick={logout} title={t('nav.logout')} aria-label={t('nav.logout')} className="flex h-9 items-center gap-2 rounded px-2 font-semibold uppercase tracking-wider hover:bg-shell-hover">
              <LogOut size={16} />{!collapsed && t('nav.logout')}
            </button>
          </div>
        </aside>

        <main className="min-w-0 flex-1 p-6">
          <nav aria-label="breadcrumb" className="mb-2 flex items-center gap-1 text-xs text-muted-foreground">
            <Link to="/" className="hover:text-foreground">{t('app.name')}</Link>
            {current && current.to !== '/' && <><ChevronRight size={12} /><span className="font-medium text-foreground">{current.label}</span></>}
            {!current && loc.pathname.startsWith('/entry') && <><ChevronRight size={12} /><Link to="/" className="hover:text-foreground">{t('nav.inbox')}</Link><ChevronRight size={12} /><span className="font-medium text-foreground">{t('entry.title')}</span></>}
          </nav>
          {tour && tourOpen && <TourPanel key={loc.pathname} tour={tour} onClose={() => setTourOpen(false)} />}
          <Outlet />
        </main>
      </div>

      <footer className="flex h-10 items-center justify-between bg-shell px-4 text-xs text-shell-muted">
        <span>© {START_YEAR === year ? year : `${START_YEAR}–${year}`} {t('app.name')}</span>
        <button disabled={!tour} onClick={() => setTourOpen(true)} title={tour ? t('nav.help') : t('nav.noTour')}
          className="flex items-center gap-1 font-semibold uppercase tracking-wider enabled:hover:text-shell-foreground disabled:opacity-60"><CircleHelp size={14} />{t('nav.help')}</button>
      </footer>
    </div>
  )
}
