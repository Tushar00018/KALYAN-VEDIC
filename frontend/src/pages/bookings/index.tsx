import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { FiCalendar, FiClock, FiEye } from 'react-icons/fi'
import {
  BookingStatusBadge,
  CardsSkeleton,
  EmptyState,
  ErrorState,
} from '@components/feedback/FeedbackStates'
import { useMyBookings } from 'src/queries/useBookings'
import type { BookingStatus } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import './bookings.scss'

const STATUS_TABS: Array<{ label: string; value?: BookingStatus }> = [
  { label: 'All Bookings' },
  { label: 'Confirmed', value: 'CONFIRMED' },
  { label: 'Pending Payment', value: 'PENDING_PAYMENT' },
  { label: 'Cancelled', value: 'CANCELLED' },
  { label: 'Refunded', value: 'REFUNDED' },
]

const BookingsHistoryPage: React.FC = () => {
  const navigate = useNavigate()
  const [statusFilter, setStatusFilter] = useState<BookingStatus | undefined>(undefined)
  const [page, setPage] = useState(0)

  const { data, isLoading, isError, error, refetch } = useMyBookings({
    status: statusFilter,
    page,
    size: 10,
  })

  return (
    <div className="kv-container kv-bookings-page">
      <div className="kv-bookings-page__header">
        <div>
          <span className="kv-badge kv-badge--gold">Reservations</span>
          <h1>My Bookings</h1>
          <p>Track confirmations, complete pending payments, or manage cancellations & refunds.</p>
        </div>
        <Link to="/venues?category=VENUE" className="kv-btn kv-btn--primary">
          Book Another Hall
        </Link>
      </div>

      <div className="kv-status-tabs" role="tablist">
        {STATUS_TABS.map((tab) => (
          <button
            type="button"
            key={tab.label}
            role="tab"
            aria-selected={statusFilter === tab.value}
            className={`kv-chip ${statusFilter === tab.value ? 'active' : ''}`}
            onClick={() => {
              setStatusFilter(tab.value)
              setPage(0)
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {isLoading ? (
        <CardsSkeleton count={4} />
      ) : isError ? (
        <ErrorState message={getErrorMessage(error)} onRetry={() => refetch()} />
      ) : data && data.content.length > 0 ? (
        <div className="kv-booking-list">
          {data.content.map((booking) => (
            <article key={booking.id} className="kv-card kv-booking-item">
              <div className="kv-booking-item__main">
                <div className="kv-booking-item__top">
                  <span className="kv-booking-item__ref">{booking.bookingReference}</span>
                  <BookingStatusBadge status={booking.status} />
                </div>
                <h3>{booking.hallName}</h3>
                <div className="kv-booking-item__meta">
                  <span>
                    <FiCalendar size={14} /> {booking.eventDate}
                  </span>
                  <span>
                    <FiClock size={14} /> {booking.startTime.slice(0, 5)} – {booking.endTime.slice(0, 5)}
                  </span>
                  <span>{booking.eventType.replace(/_/g, ' ')} • {booking.guestCount} guests</span>
                </div>
              </div>

              <div className="kv-booking-item__right">
                <div className="kv-booking-item__price">
                  <small>Total Amount</small>
                  <strong>₹{booking.totalAmount.toLocaleString('en-IN')}</strong>
                </div>
                <button
                  type="button"
                  className="kv-btn kv-btn--outline"
                  onClick={() => navigate(`/bookings/${booking.id}`)}
                >
                  <FiEye size={15} /> View Details
                </button>
              </div>
            </article>
          ))}

          {data.totalPages > 1 && (
            <div className="kv-pagination">
              <button
                type="button"
                className="kv-btn kv-btn--outline"
                disabled={data.first}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
              >
                Previous
              </button>
              <span>
                Page {data.page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                className="kv-btn kv-btn--outline"
                disabled={data.last}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          )}
        </div>
      ) : (
        <EmptyState
          title="No bookings found"
          description="You haven't made any venue reservations in this category yet."
          actionLabel="Explore Convention Halls"
          onAction={() => navigate('/venues?category=VENUE')}
        />
      )}
    </div>
  )
}

export default BookingsHistoryPage
