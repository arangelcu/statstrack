export type Theme = 'light' | 'dark'

const KEY = 'theme'

/** Light is the default; the choice is remembered and applied before the first paint. */
export function currentTheme(): Theme { return localStorage.getItem(KEY) === 'dark' ? 'dark' : 'light' }

export function applyTheme(theme: Theme) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
  localStorage.setItem(KEY, theme)
}

export const ACCENTS = ['blue', 'teal', 'green', 'violet', 'orange', 'rose'] as const
export type Accent = (typeof ACCENTS)[number]
/** Preview colors of each accent (light mode value) for the picker swatches. */
export const ACCENT_SWATCH: Record<Accent, string> = { blue: '#2a5bd7', teal: '#0f766e', green: '#2f7d32', violet: '#6d3fd1', orange: '#c2570c', rose: '#c2255c' }

const ACCENT_KEY = 'accent'
export function currentAccent(): Accent {
  const v = localStorage.getItem(ACCENT_KEY) as Accent | null
  return v && (ACCENTS as readonly string[]).includes(v) ? v : 'blue'
}
export function applyAccent(accent: Accent) {
  document.documentElement.dataset.accent = accent
  localStorage.setItem(ACCENT_KEY, accent)
}
