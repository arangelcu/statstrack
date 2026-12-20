import { Bell, Building2, ChevronDown, Moon, Sun, BookOpen, ChevronRight, CircleHelp, History, Inbox, Languages, LogOut, Menu, Search, Sigma, UserRound, SlidersHorizontal, Users } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, NavLink, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { PageIconContext } from '@/components/ui/card'
import { Splash } from '@/components/splash'
import { TourPanel } from '@/components/tour-dialog'
import { api, type InboxItem } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { ACCENTS, ACCENT_SWATCH, applyAccent, applyTheme, currentAccent, currentTheme, type Accent, type Theme } from '@/lib/theme'
import { TOURS } from '@/lib/tours'
import { cn } from '@/lib/utils'

const START_YEAR = 2026
const initials = (name: string) => name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('')

/** App shell: dark-gray top bar, collapsible side menu and footer around the content. Colors come from theme tokens. */
export default function Layout() {
  const { t, i18n } = useTranslation()
  const { user, loading, logout } = useAuth()
  const nav = useNavigate()
  const loc = useLocation()
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem('menu') !== 'expanded')
  const [query, setQuery] = useState('')
  const [theme, setTheme] = useState<Theme>(currentTheme)
  const [accent, setAccent] = useState<Accent>(currentAccent)
  const { data: inbox = [] } = useQuery({ queryKey: ['inbox'], queryFn: () => api.get<InboxItem[]>('/api/stats/inbox'), refetchInterval: 120_000 })
  const overdueCount = inbox.filter((i) => i.overdue).length
  const [tourOpen, setTourOpen] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  if (loading) return <Splash />
  if (!user) return <Navigate to="/login" replace />
  const admin = user.role === 'ADMIN' || user.role === 'SUPERADMIN'
  const designer = admin || user.role === 'DESIGNER'
  const links = [
    { to: '/', icon: Inbox, label: t('nav.inbox'), show: true, end: true },
    { to: '/summary', icon: Sigma, label: t('nav.summary'), show: true },
    { to: '/entities', icon: Building2, label: t('nav.entities'), show: true },
    { to: '/nomenclators', icon: BookOpen, label: t('nav.nomenclators'), show: true },
    { to: '/models', icon: SlidersHorizontal, label: t('nav.models'), show: designer },
    { to: '/users', icon: Users, label: t('nav.users'), show: admin },
    { to: '/audit', icon: History, label: t('nav.audit'), show: admin },
  ].filter((l) => l.show)

  const toggle = () => { const next = !collapsed; setCollapsed(next); localStorage.setItem('menu', next ? 'collapsed' : 'expanded') }
  const matches = query.trim() ? links.filter((l) => l.label.toLowerCase().includes(query.trim().toLowerCase())) : []
  const year = new Date().getFullYear()
  const tour = TOURS[loc.pathname]
  const switchTheme = () => { const next: Theme = theme === 'dark' ? 'light' : 'dark'; applyTheme(next); setTheme(next) }
  const pageIcon = loc.pathname.startsWith('/entry') ? Inbox : loc.pathname.startsWith('/profile') ? UserRound : undefined
  const current = links.find((l) => (l.end ? loc.pathname === l.to : loc.pathname.startsWith(l.to)))

  return (
    <div className="flex min-h-screen flex-col">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:m-2 focus:rounded focus:bg-card focus:px-3 focus:py-2 focus:text-foreground">{t('nav.skip')}</a>
      <header className="flex h-12 items-center gap-3 bg-shell px-3 text-shell-foreground">
        <button aria-label={t('nav.toggle')} title={t('nav.toggle')} onClick={toggle} className="rounded p-1.5 hover:bg-shell-hover"><Menu size={18} /></button>
        <Link to="/" className="text-sm font-bold uppercase tracking-widest">{t('app.name')}</Link>
        <span className="ml-2 hidden rounded bg-white/10 px-2 py-0.5 text-xs sm:inline font-semibold uppercase tracking-wider text-white" title={t('nav.tenant')}>{user.tenant}</span>
        <div className="relative mx-auto hidden w-full max-w-md sm:block">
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
        {overdueCount > 0 && (
          <Link to="/" aria-label={t('nav.alerts')} title={`${t('nav.alerts')}: ${overdueCount}`} className="relative rounded p-1.5 hover:bg-shell-hover">
            <Bell size={16} />
            <span className="absolute -right-0.5 -top-0.5 min-w-4 rounded-full bg-destructive px-1 text-center text-[10px] leading-4 text-white">{overdueCount}</span>
          </Link>
        )}
        <button aria-label={t('nav.theme')} title={t('nav.theme')} onClick={switchTheme} className="rounded p-1.5 hover:bg-shell-hover">{theme === 'dark' ? <Sun size={16} /> : <Moon size={16} />}</button>
        <button aria-label={t('nav.language')} title={t('nav.language')} onClick={() => i18n.changeLanguage(i18n.language === 'es' ? 'en' : 'es')}
          className="flex items-center gap-1 rounded p-1.5 text-xs font-semibold hover:bg-shell-hover"><Languages size={16} />{i18n.language === 'es' ? 'EN' : 'ES'}</button>
        <div className="relative">
          <button aria-label={t('nav.userMenu')} aria-haspopup="menu" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}
            className="flex items-center gap-2 rounded p-1 hover:bg-shell-hover">
            <span className="grid h-8 w-8 place-items-center rounded-full bg-primary text-xs font-bold text-primary-foreground">{initials(user.displayName)}</span>
            <ChevronDown size={14} />
          </button>
          {menuOpen && (<>
            <div className="fixed inset-0 z-10" onClick={() => setMenuOpen(false)} />
            <div role="menu" className="absolute right-0 z-20 mt-1 w-60 overflow-hidden rounded-lg border border-border bg-card text-sm text-foreground shadow-lg">
              <div className="border-b border-border px-3 py-2"><p className="font-semibold">{user.displayName}</p><p className="text-xs text-muted-foreground">{user.username} · {user.role} · {user.tenant}</p></div>
              <div role="radiogroup" aria-label={t('nav.accent')} className="flex items-center gap-2 border-b border-border px-3 py-2">
                <span className="mr-1 text-xs font-semibold uppercase tracking-wider text-muted-foreground">{t('nav.accent')}</span>
                {ACCENTS.map((a) => (
                  <button key={a} role="radio" aria-checked={accent === a} aria-label={a} title={a} onClick={() => { applyAccent(a); setAccent(a) }}
                    style={{ backgroundColor: ACCENT_SWATCH[a] }}
                    className={cn('h-5 w-5 rounded-full border-2', accent === a ? 'border-foreground' : 'border-transparent')} />
                ))}
              </div>
              <Link role="menuitem" to="/profile" onClick={() => setMenuOpen(false)} className="flex items-center gap-2 px-3 py-2 font-semibold uppercase tracking-wider hover:bg-muted"><UserRound size={14} />{t('nav.profile')}</Link>
              <button role="menuitem" onClick={() => { setMenuOpen(false); logout() }} className="flex w-full items-center gap-2 px-3 py-2 text-left font-semibold uppercase tracking-wider text-destructive hover:bg-muted"><LogOut size={14} />{t('nav.logout')}</button>
            </div>
          </>)}
        </div>
      </header>

      <div className="flex flex-1">
        <aside className={cn('flex shrink-0 flex-col bg-shell py-2 text-shell-foreground transition-[width] duration-150', collapsed ? 'w-14 max-md:hidden' : 'w-56 max-md:fixed max-md:inset-y-12 max-md:left-0 max-md:z-30 max-md:shadow-xl')}>
          <nav className="flex flex-col gap-0.5">
            {links.map((l) => (
              <NavLink key={l.to} to={l.to} end={l.end} title={collapsed ? l.label : undefined}
                className={({ isActive }) => cn('relative flex h-10 items-center gap-3 px-4 text-sm font-medium hover:bg-shell-hover', collapsed && 'justify-center px-0',
                  isActive && 'bg-primary text-primary-foreground hover:bg-primary')}>
                {({ isActive }) => (<>
                  <l.icon size={18} />
                  {!collapsed && <><span className="flex-1 uppercase tracking-wider">{l.label}</span>{isActive && <ChevronRight size={14} />}</>}
                </>)}
              </NavLink>
            ))}
          </nav>
        </aside>

        <main id="main" className="min-w-0 flex-1 p-3 md:p-6">
          <nav aria-label="breadcrumb" className="mb-2 flex items-center gap-1 text-xs text-muted-foreground">
            <Link to="/" className="hover:text-foreground">{t('app.name')}</Link>
            {current && current.to !== '/' && <><ChevronRight size={12} /><span className="font-medium text-foreground">{current.label}</span></>}
            {!current && loc.pathname.startsWith('/entry') && <><ChevronRight size={12} /><Link to="/" className="hover:text-foreground">{t('nav.inbox')}</Link><ChevronRight size={12} /><span className="font-medium text-foreground">{t('entry.title')}</span></>}
          </nav>
          {tour && tourOpen && <TourPanel key={loc.pathname} tour={tour} onClose={() => setTourOpen(false)} />}
          <PageIconContext.Provider value={current?.icon ?? pageIcon ?? null}>
            <section className="rounded-2xl bg-card p-4 md:p-6"><Outlet /></section>
          </PageIconContext.Provider>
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
