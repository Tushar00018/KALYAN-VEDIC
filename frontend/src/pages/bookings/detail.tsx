import React, { useState } from 'react'
import { useDispatch } from 'react-redux'
import { useNavigate, useParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import { FiArrowLeft, FiCalendar, FiCheckCircle, FiClock, FiCreditCard, FiXCircle } from 'react-icons/fi'
import {
  BookingStatusBadge,
  ConfirmDialog,
  DetailSkeleton,
  ErrorState,
} from '@components/feedback/FeedbackStates'
import { useBookingById, useCancelBooking } from 'src/queries/useBookings'
import { setActiveBookingId } from 'src/store/reducer/bookingDraft'
import { getErrorMessage } from '@utils/ApiClient'
import './bookings.scss'

const BookingDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const { data: booking, isLoading, isError, error, refetch } = useBookingById(id)
  const { mutateAsync: cancelBooking, isPending: isCancelling } = useCancelBooking()

  const [showCancelModal, setShowCancelModal] = useState(false)
  const [cancelReason, setCancelReason] = useState('')

  if (isLoading) return <DetailSkeleton />
  if (isError || !booking) {
    return (
      <div className="kv-container" style={{ padding: '48px 20px' }}>
        <ErrorState message={getErrorMessage(error, 'Booking not found')} onRetry={() => refetch()} />
      </div>
    )
  }

  const canCancel =
    booking.status === 'CONFIRMED' ||
    booking.status === 'PENDING_PAYMENT' ||
    booking.status === 'PAYMENT_FAILED'

  const canResumePayment =
    booking.status === 'PENDING_PAYMENT' || booking.status === 'PAYMENT_FAILED'

  const handleConfirmCancel = async () => {
    if (!cancelReason.trim()) {
      toast.error('Please provide a reason for cancellation.')
      return
    }
    try {
      await cancelBooking({
        bookingId: booking.id,
        payload: { reason: cancelReason.trim() },
      })
      toast.success('Booking cancelled and slot released.')
      setShowCancelModal(false)
      setCancelReason('')
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to cancel booking'))
    }
  }

  const handleResumePayment = () => {
    dispatch(setActiveBookingId(booking.id))
    navigate('/checkout')
  }

  return (
    <div className="kv-container kv-bookings-page">
      <button type="button" className="kv-btn kv-btn--ghost" onClick={() => navigate('/bookings')}>
        <FiArrowLeft size={16} /> Back to My Bookings
      </button>

      <div className="kv-card kv-booking-detail-card">
        <div className="kv-booking-detail-card__head">
          <div>
            <span className="kv-booking-item__ref">{booking.bookingReference}</span>
            <h1>{booking.hallName}</h1>
            {booking.hallAddress && <p className="kv-muted-text">{booking.hallAddress}</p>}
          </div>
          <BookingStatusBadge status={booking.status} />
        </div>

        {booking.status === 'CONFIRMED' && (
          <div className="kv-confirmed-banner">
            <FiCheckCircle size={20} />
            <div>
              <strong>Reservation Confirmed</strong>
              <p>Your convention hall slot is locked and confirmed. Present reference {booking.bookingReference} at check-in.</p>
            </div>
          </div>
        )}

        <div className="kv-booking-detail-grid">
          <div className="kv-detail-kv">
            <small><FiCalendar size={13} /> Event Date</small>
            <strong>{booking.eventDate}</strong>
          </div>
          <div className="kv-detail-kv">
            <small><FiClock size={13} /> Time Window</small>
            <strong>{booking.startTime.slice(0, 5)} – {booking.endTime.slice(0, 5)}</strong>
          </div>
          <div className="kv-detail-kv">
            <small>Ceremony Type</small>
            <strong>{booking.eventType.replace(/_/g, ' ')}</strong>
          </div>
          <div className="kv-detail-kv">
            <small>Expected Guests</small>
            <strong>{booking.guestCount}</strong>
          </div>
        </div>

        {booking.addons.length > 0 && (
          <div className="kv-booking-section">
            <h3>Included Event Services</h3>
            <div className="kv-addon-list">
              {booking.addons.map((addon) => (
                <div key={addon.id} className="kv-addon-row">
                  <span>{addon.serviceName} × {addon.quantity}</span>
                  <strong>₹{addon.totalPrice.toLocaleString('en-IN')}</strong>
                </div>
              ))}
            </div>
          </div>
        )}

        <div className="kv-booking-section kv-price-summary-box">
          <h3>Payment & Billing Summary</h3>
          <div className="kv-summary-rows">
            <div><span>Hall Reservation</span><strong>₹{booking.baseHallAmount.toLocaleString('en-IN')}</strong></div>
            <div><span>Add-On Services</span><strong>₹{booking.addonsAmount.toLocaleString('en-IN')}</strong></div>
            <div><span>GST (18%)</span><strong>₹{booking.taxAmount.toLocaleString('en-IN')}</strong></div>
            <div className="kv-summary-rows__total">
              <span>Total Amount</span>
              <strong>₹{booking.totalAmount.toLocaleString('en-IN')}</strong>
            </div>
          </div>

          {booking.payment && (
            <p className="kv-muted-text" style={{ marginTop: 8 }}>
              Gateway: {booking.payment.gatewayProvider} • Order: {booking.payment.gatewayOrderId} • Status:{' '}
              {booking.payment.status}
            </p>
          )}
        </div>

        {booking.refunds.length > 0 && (
          <div className="kv-booking-section">
            <h3>Refund History</h3>
            {booking.refunds.map((rf) => (
              <div key={rf.id} className="kv-confirmed-banner">
                <FiCheckCircle size={18} />
                <div>
                  <strong>Refund {rf.status}: ₹{rf.amount.toLocaleString('en-IN')}</strong>
                  <p>Ref: {rf.gatewayRefundId} • {rf.reason}</p>
                </div>
              </div>
            ))}
          </div>
        )}

        <div className="kv-booking-detail-actions">
          {canResumePayment && (
            <button type="button" className="kv-btn kv-btn--primary" onClick={handleResumePayment}>
              <FiCreditCard size={16} /> Complete Payment
            </button>
          )}
          {canCancel && (
            <button
              type="button"
              className="kv-btn kv-btn--danger"
              onClick={() => setShowCancelModal(true)}
            >
              <FiXCircle size={16} /> Cancel Booking
            </button>
          )}
        </div>
      </div>

      <ConfirmDialog
        open={showCancelModal}
        title="Cancel Reservation?"
        description="Cancelling immediately releases the convention hall slot. Confirmed bookings receive 100% refund (>=72h prior) or 50% refund (24–72h prior)."
        confirmLabel="Confirm Cancellation"
        danger
        isLoading={isCancelling}
        onConfirm={handleConfirmCancel}
        onCancel={() => setShowCancelModal(false)}
      >
        <label style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          <span style={{ fontSize: '0.84rem', fontWeight: 600 }}>Reason for cancellation *</span>
          <textarea
            rows={3}
            placeholder="Date changed, venue change, etc."
            value={cancelReason}
            onChange={(e) => setCancelReason(e.target.value)}
            style={{
              padding: 10,
              borderRadius: 10,
              border: '1px solid var(--border)',
              background: 'var(--bg-color)',
              color: 'var(--text-color)',
            }}
          />
        </label>
      </ConfirmDialog>
    </div>
  )
}

export default BookingDetailPage
