import i18n from '@/i18n'
import { startBusy, toast } from './feedback'

const TOKEN_KEY = 'statstrack.token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t: string) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

const BASE = import.meta.env.VITE_API_URL ?? ''

/** Error thrown for non-2xx responses; `key` is the backend message key (e.g. "code.duplicate"), translated in the UI. */
export class ApiError extends Error {
  constructor(public status: number, public key: string) { super(key) }
}

/** Which confirmation a successful write earns; the first matching rule wins. */
const SUCCESS_RULES: [RegExp, string][] = [
  [/\/auth\/login/, ''],
  [/\/submit$/, 'toast.submitted'], [/\/approve$/, 'toast.approved'], [/\/return$/, 'toast.returned'],
  [/\/publish$/, 'toast.published'], [/\/periods\/generate$/, 'toast.periodsGenerated'], [/\/close$/, 'toast.periodClosed'],
  [/\/entry\/start|\/start/, 'toast.started'], [/\/import/, 'toast.imported'], [/\/assignments/, 'toast.assigned'],
  [/\/periods$/, 'toast.periodOpened'],
]
export function successKey(method: string, url: string): string {
  for (const [re, key] of SUCCESS_RULES) if (re.test(url.split('?')[0])) return key
  return method === 'DELETE' ? 'toast.deleted' : method === 'PUT' ? 'toast.saved' : 'toast.created'
}

/** Runs a request with the busy mask (writes only) and the result toasts: success for writes, a message for network and server failures. */
async function tracked<T>(method: string, url: string, run: () => Promise<T>): Promise<T> {
  const write = method !== 'GET'
  // Signing in is covered by the splash screen, so it never raises the mask.
  const stop = write && !/\/auth\/login/.test(url) ? startBusy() : () => {}
  try {
    const out = await run()
    if (write) { const key = successKey(method, url); if (key) toast.success(i18n.t(key)) }
    return out
  } catch (e) {
    if (e instanceof ApiError ? e.status >= 500 : true) toast.error(i18n.t(e instanceof ApiError ? 'toast.server' : 'toast.network'))
    throw e
  } finally { stop() }
}

async function request<T>(method: string, url: string, body?: unknown): Promise<T> {
  return tracked(method, url, () => rawRequest<T>(method, url, body))
}

async function rawRequest<T>(method: string, url: string, body?: unknown): Promise<T> {
  const token = tokenStore.get()
  const res = await fetch(BASE + url, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (!res.ok) {
    let key = String(res.status)
    try { const j = await res.json(); key = j.message ?? j.detail ?? key } catch { /* no body */ }
    throw new ApiError(res.status, key)
  }
  if (res.status === 204) return undefined as T
  return res.json() as Promise<T>
}

export const api = {
  get: <T>(url: string) => request<T>('GET', url),
  post: <T>(url: string, body?: unknown) => request<T>('POST', url, body ?? {}),
  put: <T>(url: string, body?: unknown) => request<T>('PUT', url, body ?? {}),
  del: (url: string) => request<void>('DELETE', url),
  /** Uploads one file as multipart form data. */
  upload<T>(url: string, file: File): Promise<T> { return tracked('POST', url, () => api.rawUpload<T>(url, file)) },
  async rawUpload<T>(url: string, file: File): Promise<T> {
    const token = tokenStore.get()
    const form = new FormData()
    form.append('file', file)
    const res = await fetch(BASE + url, { method: 'POST', headers: token ? { Authorization: `Bearer ${token}` } : {}, body: form })
    if (!res.ok) {
      let key = String(res.status)
      try { const j = await res.json(); key = j.message ?? j.detail ?? key } catch { /* no body */ }
      throw new ApiError(res.status, key)
    }
    return res.json() as Promise<T>
  },
  /** Downloads a binary response (Excel export) through the browser. */
  async download(url: string, filename: string) {
    const token = tokenStore.get()
    const res = await fetch(BASE + url, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
    if (!res.ok) throw new ApiError(res.status, String(res.status))
    const blob = await res.blob()
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = filename
    a.click()
    URL.revokeObjectURL(a.href)
  },
}

export type Role = 'SUPERADMIN' | 'ADMIN' | 'DESIGNER' | 'REPORTER' | 'VIEWER'
export interface UserInfo { id: number; tenant: string; username: string; displayName: string; role: Role; locale: string }
export interface Entity { id: number; typeId: number; parentId: number | null; code: string; name: string; path: string; level: number; active: boolean }
export interface EntityType { id: number; code: string; name: string }
export interface Nomenclator { id: number; code: string; name: string; structure: 'LINEAR' | 'TREE' }
export interface NomenclatorItem { id: number; nomenclatorId: number; parentId: number | null; code: string; name: string; sortOrder: number; path: string; active: boolean }
export interface StatModel { id: number; code: string; name: string; periodicity: string; shape: 'GRID' | 'RECORDS' }
export interface Period { id: number; modelId: number; label: string; startDate: string; endDate: string; dueDate: string | null; status: 'OPEN' | 'CLOSED' }
export interface RowInfo { id: number; parentId: number | null; code: string; name: string; unit: string | null; level: number }
export interface ColInfo { id: number; code: string; name: string; formula: string | null; accumulateOf: string | null; dataType: 'NUMBER' | 'TEXT' | 'DATE' }
export type SubmissionStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'RETURNED'
export interface Grid {
  modelId: number; periodId: number; entityId: number; submissionId: number | null; status: SubmissionStatus | null
  comment: string | null; editable: boolean; rows: RowInfo[]; columns: ColInfo[]
  values: Record<string, Record<string, number>>; contributors: number
  shape: 'GRID' | 'RECORDS'; records: RecordRow[] | null; recordTotals: Record<string, number> | null
}
export interface RecordRow { id: number | null; values: Record<string, string> }
export interface InboxItem { modelId: number; modelCode: string; modelName: string; periodId: number; periodLabel: string; entityId: number; entityName: string; status: SubmissionStatus | null; endDate: string | null; overdue: boolean }
