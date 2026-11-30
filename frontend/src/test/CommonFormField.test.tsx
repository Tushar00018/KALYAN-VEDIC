import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import CommonFormField from '@components/commonformfield'
import type { FormData } from 'src/typing/common'

describe('CommonFormField', () => {
  it('renders password field masked and toggles visibility accessibly', async () => {
    const user = userEvent.setup()
    const handleChange = vi.fn()
    const formData: Record<'password', FormData> = {
      password: {
        key: 'password',
        value: 'Secret123',
        label: 'Password',
        isRequired: true,
        error: '',
        type: 'password',
      },
    }

    render(<CommonFormField formData={formData} handleChange={handleChange} />)

    const input = screen.getByLabelText('Password') as HTMLInputElement
    expect(input.type).toBe('password')

    await user.click(screen.getByRole('button', { name: /show password/i }))
    expect(input.type).toBe('text')
  })

  it('displays field validation errors with alert role', () => {
    const formData: Record<'email', FormData> = {
      email: {
        key: 'email',
        value: 'bad',
        label: 'Email',
        isRequired: true,
        error: 'Please enter a valid email address',
        type: 'email',
      },
    }

    render(<CommonFormField formData={formData} handleChange={vi.fn()} />)
    expect(screen.getByRole('alert')).toHaveTextContent('Please enter a valid email address')
  })
})
