import type { TFunction } from 'i18next'
import { ApiError } from './api'

/** Maps a backend error key to a translated message. */
export function errorMessage(e: unknown, t: TFunction): string {
  if (e instanceof ApiError) {
    const key = `errors.${e.key}`
    const msg = t(key)
    return msg === key ? t(`errors.${e.status}`, { defaultValue: t('errors.generic') }) : msg
  }
  return t('errors.generic')
}
