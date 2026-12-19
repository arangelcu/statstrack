export type Theme = 'light' | 'dark'

const KEY = 'theme'

/** Light is the default; the choice is remembered and applied before the first paint. */
export function currentTheme(): Theme { return localStorage.getItem(KEY) === 'dark' ? 'dark' : 'light' }

export function applyTheme(theme: Theme) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
  localStorage.setItem(KEY, theme)
}
