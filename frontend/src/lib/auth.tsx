import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { api, tokenStore, type UserInfo } from './api'

interface AuthState {
  user: UserInfo | null
  loading: boolean
  login: (tenant: string, username: string, password: string) => Promise<void>
  logout: () => void
  updateUser: (u: UserInfo) => void
}

const Ctx = createContext<AuthState>(null!)
export const useAuth = () => useContext(Ctx)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(null)
  const [loading, setLoading] = useState(!!tokenStore.get())
  const { i18n } = useTranslation()

  const adopt = (u: UserInfo) => { setUser(u); void i18n.changeLanguage(u.locale) }

  useEffect(() => {
    if (!tokenStore.get()) return
    api.get<UserInfo>('/api/auth/me').then(adopt).catch(() => tokenStore.clear()).finally(() => setLoading(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const login = async (tenant: string, username: string, password: string) => {
    const res = await api.post<{ token: string; user: UserInfo }>('/api/auth/login', { tenant, username, password })
    tokenStore.set(res.token)
    adopt(res.user)
  }
  const logout = () => { tokenStore.clear(); setUser(null) }

  return <Ctx.Provider value={{ user, loading, login, logout, updateUser: adopt }}>{children}</Ctx.Provider>
}
