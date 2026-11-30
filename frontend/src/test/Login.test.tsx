import { describe, expect, it } from 'vitest'
import { configureStore } from '@reduxjs/toolkit'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Provider } from 'react-redux'
import { MemoryRouter } from 'react-router-dom'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import Login from '@pages/login'
import { commonDataReducer } from 'src/store/reducer/common'
import { bookingDraftReducer } from 'src/store/reducer/bookingDraft'

function renderLogin() {
  const store = configureStore({
    reducer: { commonDataReducer, bookingDraftReducer },
  })
  const queryClient = new QueryClient()
  return render(
    <QueryClientProvider client={queryClient}>
      <Provider store={store}>
        <MemoryRouter>
          <Login />
        </MemoryRouter>
      </Provider>
    </QueryClientProvider>
  )
}

describe('Login page', () => {
  it('renders empty credentials without hardcoded defaults and validates required fields', async () => {
    const user = userEvent.setup()
    renderLogin()

    const emailInput = screen.getByLabelText('Email Address') as HTMLInputElement
    const passwordInput = screen.getByLabelText('Password') as HTMLInputElement
    expect(emailInput.value).toBe('')
    expect(passwordInput.value).toBe('')
    expect(passwordInput.type).toBe('password')

    await user.click(screen.getByRole('button', { name: 'Sign In' }))

    expect(screen.getByText('Email Address is required')).toBeInTheDocument()
    expect(screen.getByText('Password is required')).toBeInTheDocument()
  })

  it('validates invalid email format before calling backend', async () => {
    const user = userEvent.setup()
    renderLogin()

    await user.type(screen.getByLabelText('Email Address'), 'invalid-email')
    await user.type(screen.getByLabelText('Password'), 'Password@123')
    await user.click(screen.getByRole('button', { name: 'Sign In' }))

    expect(screen.getByText('Please enter a valid email address')).toBeInTheDocument()
  })
})
