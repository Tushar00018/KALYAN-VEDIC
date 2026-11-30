import { describe, expect, it, vi } from 'vitest'
import { configureStore } from '@reduxjs/toolkit'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Provider } from 'react-redux'
import { MemoryRouter } from 'react-router-dom'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import CheckoutPage from '@pages/checkout'
import { commonDataReducer } from 'src/store/reducer/common'
import { bookingDraftReducer } from 'src/store/reducer/bookingDraft'
import { bookingService } from 'src/services/bookingService'
import { ApiError } from '@utils/ApiClient'

vi.mock('src/services/bookingService', () => ({
  bookingService: {
    createBooking: vi.fn(),
    verifyPayment: vi.fn(),
    retryPayment: vi.fn(),
    getBookingById: vi.fn(),
  },
}))

function renderCheckoutWithDraft() {
  const store = configureStore({
    reducer: { commonDataReducer, bookingDraftReducer },
    preloadedState: {
      commonDataReducer: {
        routes: [],
        theme: 'light' as const,
        isLogged: true,
        metaData: {
          id: 'u-1',
          email: 'aarav@example.com',
          mobile: '9876543210',
          userName: 'Aarav Sharma',
          userType: 'USER' as const,
          userStatus: 'ACTIVE' as const,
          profile: '',
        },
      },
      bookingDraftReducer: {
        hall: {
          id: 'hall-1',
          serviceName: 'Vedic Grand Mandapam',
          description: 'Luxury hall',
          status: 'ACTIVE' as const,
          serviceType: 'LARGE_HALL' as const,
          minCapacity: 100,
          maxCapacity: 800,
          price: 5000,
          address: 'Jayanagar, Bengaluru',
        },
        eventDate: '2026-12-20',
        startTime: '10:00',
        endTime: '14:00',
        eventType: 'ENGAGEMENT' as const,
        guestCount: 250,
        addons: [
          {
            serviceId: 'addon-1',
            serviceName: 'Floral Decor',
            serviceType: 'DECORATION',
            unitPrice: 10000,
            quantity: 1,
          },
        ],
        idempotencyKey: 'idem-test-123',
        activeBookingId: null,
      },
    },
  })

  const queryClient = new QueryClient()
  return render(
    <QueryClientProvider client={queryClient}>
      <Provider store={store}>
        <MemoryRouter>
          <CheckoutPage />
        </MemoryRouter>
      </Provider>
    </QueryClientProvider>
  )
}

describe('CheckoutPage', () => {
  it('computes hall + addon + 18% GST price breakdown and handles 409 slot conflict', async () => {
    const user = userEvent.setup()
    vi.mocked(bookingService.createBooking).mockRejectedValueOnce(
      new ApiError('This convention hall time slot is already reserved.', 409, 'SLOT_UNAVAILABLE')
    )

    renderCheckoutWithDraft()

    expect(screen.getByText('Vedic Grand Mandapam')).toBeInTheDocument()
    // 4 hrs * 5000 = 20000; addons = 10000; GST 18% = 5400; Total = 35400
    expect(screen.getByText('₹35,400')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /lock slot & proceed to payment/i }))

    expect(await screen.findByText('Slot Taken During Checkout')).toBeInTheDocument()
    expect(screen.getByText('This convention hall time slot is already reserved.')).toBeInTheDocument()
  })
})
