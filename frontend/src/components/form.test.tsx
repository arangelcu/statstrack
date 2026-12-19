import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { Form, FormFooter } from '@/components/form'
import { TextField } from '@/components/fields'

function Demo({ onSubmit }: { onSubmit: () => void }) {
  const [name, setName] = useState('')
  return <Form onSubmit={onSubmit}><TextField label="Name" value={name} onChange={setName} required /><FormFooter onCancel={() => {}} /></Form>
}

describe('Form', () => {
  it('keeps SAVE disabled until required fields are filled and shows the error only after leaving the field', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()
    render(<Demo onSubmit={onSubmit} />)
    const save = screen.getByRole('button', { name: /guardar|save/i })
    expect(save).toBeDisabled()
    expect(screen.queryByRole('alert')).toBeNull()
    const input = screen.getByLabelText(/Name/)
    await user.click(input)
    await user.tab()
    expect(screen.getByRole('alert')).toBeInTheDocument()
    await user.type(input, 'North')
    expect(save).toBeEnabled()
    await user.click(save)
    expect(onSubmit).toHaveBeenCalledOnce()
  })
})
