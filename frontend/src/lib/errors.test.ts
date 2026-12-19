import { describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import { ApiError } from '@/lib/api'
import { errorMessage } from '@/lib/errors'

describe('errorMessage', () => {
  it('translates backend error keys and falls back to a generic message', () => {
    const t = i18n.getFixedT('en')
    expect(errorMessage(new ApiError(409, 'code.duplicate'), t)).toBe('That code already exists')
    expect(errorMessage(new ApiError(500, 'something.unknown'), t)).toBe(t('errors.generic'))
  })
})
