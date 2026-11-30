import { describe, expect, it } from 'vitest'
import { configureStore } from '@reduxjs/toolkit'
import { Provider } from 'react-redux'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { render, screen } from '@testing-library/react'
import { ProtectedRoute } from '@components/ProtectedRoute'
import { commonDataReducer } from 'src/store/reducer/common'
import { bookingDraftReducer } from 'src/store/reducer/bookingDraft'
import type { UserStatus, UserType } from 'src/types/api'

function renderWithAuth(isLogged: boolean, userType: UserType | null, userStatus: UserStatus | null) {
  const store = configureStore({
    reducer: {
      commonDataReducer,
      bookingDraftReducer,
    },
    preloadedState: {
      commonDataReducer: {
        routes: [],
        theme: 'light' as const,
        isLogged,
        metaData: {
          id: 'u-1',
          email: 'test@example.com',
          mobile: '9876543210',
          userName: 'Test User',
          userType,
          userStatus,
          profile: '',
        },
      },
    },
  })

  return render(
    <Provider store={store}>
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <Routes>
          <Route path="/login" element={<div>Login Page</div>} />
          <Route path="/unauthorized" element={<div>Unauthorized Page</div>} />
          <Route
            path="/admin/dashboard"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <div>Admin Secret Console</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </Provider>
  )
}

describe('ProtectedRoute', () => {
  it('redirects unauthenticated users to /login', () => {
    renderWithAuth(false, null, null)
    expect(screen.getByText('Login Page')).toBeInTheDocument()
  })

  it('redirects USER role to /unauthorized on ADMIN route', () => {
    renderWithAuth(true, 'USER', 'ACTIVE')
    expect(screen.getByText('Unauthorized Page')).toBeInTheDocument()
  })

  it('renders protected content for matching ADMIN role', () => {
    renderWithAuth(true, 'ADMIN', 'ACTIVE')
    expect(screen.getByText('Admin Secret Console')).toBeInTheDocument()
  })
})
