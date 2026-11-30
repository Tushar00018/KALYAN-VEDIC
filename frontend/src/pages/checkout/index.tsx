import React, { useEffect, useState } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import {
  FiAlertCircle,
  FiCalendar,
  FiCheckCircle,
  FiClock,
  FiCreditCard,
  FiMinus,
  FiPlus,
  FiShield,
  FiTrash2,
} from 'react-icons/fi'
import { EmptyState } from '@components/feedback/FeedbackStates'
import {
  useCreateBooking,
  useBookingById,
  useRetryPayment,
  useVerifyPayment,
} from 'src/queries/useBookings'
import {
  clearBookingDraft,
  removeAddonFromDraft,
  setActiveBookingId,
  updateAddonQuantity,
} from 'src/store/reducer/bookingDraft'
import type { RootState } from 'src/store/store'
import { ApiError, getErrorMessage } from '@utils/ApiClient'
import './checkout.scss'

const CheckoutPage: React.FC = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()

  const draft = useSelector((state: RootState) => state.bookingDraftReducer)
  const metaData = useSelector((state: RootState) => state.commonDataReducer.metaData)

  const [contactName, setContactName] = useState(metaData.userName || '')
  const [contactEmail, setContactEmail] = useState(metaData.email || '')
  const [contactPhone, setContactPhone] = useState(metaData.mobile || '')
  const [notes, setNotes] = useState('')
  const [slotConflictMsg, setSlotConflictMsg] = useState<string | null>(null)
  const [nowMs, setNowMs] = useState<number>(() => Date.now())

  const { data: activeBooking } = useBookingById(
    draft.activeBookingId || undefined,
    Boolean(draft.activeBookingId)
  )
  const { mutateAsync: createBooking, isPending: isCreating } = useCreateBooking()
  const { mutateAsync: verifyPayment, isPending: isVerifying } = useVerifyPayment()
  const { mutateAsync: retryPayment, isPending: isRetrying } = useRetryPayment()

  useEffect(() => {
    if (!activeBooking?.expiresAt) {
      return
    }
    const initTimer = setTimeout(() => setNowMs(Date.now()), 0)
    const timer = setInterval(() => setNowMs(Date.now()), 1000)
    return () => {
      clearTimeout(initTimer)
      clearInterval(timer)
    }
  }, [activeBooking?.expiresAt])

  const remainingSeconds = activeBooking?.expiresAt
    ? Math.max(0, Math.floor((new Date(activeBooking.expiresAt).getTime() - nowMs) / 1000))
    : null

  if (!draft.hall && !activeBooking) {
    return (
      <div className="kv-container" style={{ padding: '48px 20px' }}>
        <EmptyState
          title="Your Event Builder is Empty"
          description="Select a convention hall and time slot first to create a reservation hold."
          actionLabel="Browse Convention Halls"
          onAction={() => navigate('/venues?category=VENUE')}
        />
      </div>
    )
  }

  const hall = draft.hall
  const startHr = draft.startTime ? Number(draft.startTime.split(':')[0]) : 10
  const endHr = draft.endTime ? Number(draft.endTime.split(':')[0]) : 14
  const hours = Math.max(1, endHr - startHr)
  const hallFee = activeBooking ? activeBooking.baseHallAmount : (hall?.price || 0) * hours
  const addonsFee = activeBooking
    ? activeBooking.addonsAmount
    : draft.addons.reduce((sum, item) => sum + item.unitPrice * item.quantity, 0)
  const taxFee = activeBooking ? activeBooking.taxAmount : Math.round((hallFee + addonsFee) * 0.18)
  const totalFee = activeBooking ? activeBooking.totalAmount : hallFee + addonsFee + taxFee

  const handleLockSlot = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!hall || isCreating) return

    if (!contactName.trim() || !contactEmail.trim() || !/^[0-9]{10,15}$/.test(contactPhone.trim())) {
      toast.error('Please enter valid contact name, email, and 10-digit phone number.')
      return
    }

    setSlotConflictMsg(null)
    try {
      const booking = await createBooking({
        idempotencyKey: draft.idempotencyKey,
        payload: {
          hallId: hall.id,
          hallName: hall.serviceName,
          hallAddress: hall.address,
          hallHourlyRate: hall.price,
          eventType: draft.eventType,
          eventDate: draft.eventDate,
          startTime: `${draft.startTime}:00`.slice(0, 8),
          endTime: `${draft.endTime}:00`.slice(0, 8),
          guestCount: draft.guestCount,
          contactName: contactName.trim(),
          contactPhone: contactPhone.trim(),
          contactEmail: contactEmail.trim(),
          notes: notes.trim() || undefined,
          addons: draft.addons.map((a) => ({
            serviceId: a.serviceId,
            serviceName: a.serviceName,
            serviceType: a.serviceType,
            quantity: a.quantity,
            unitPrice: a.unitPrice,
          })),
        },
      })
      dispatch(setActiveBookingId(booking.id))
      toast.success('Slot locked for 15 minutes! Complete payment below to confirm.')
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setSlotConflictMsg(err.message)
      }
      toast.error(getErrorMessage(err, 'Could not reserve slot'))
    }
  }

  const handleCompletePayment = async (simulateFailure = false) => {
    if (!activeBooking?.payment || isVerifying) return

    const payment = activeBooking.payment
    const paymentId = `pay_${payment.gatewayProvider.toLowerCase()}_${Date.now()}`

    try {
      const updated = await verifyPayment({
        bookingId: activeBooking.id,
        gatewayOrderId: payment.gatewayOrderId,
        gatewayPaymentId: paymentId,
        gatewaySignature: simulateFailure ? 'SANDBOX_FAIL' : 'SANDBOX_VERIFIED',
        simulateFailure,
        failureReason: simulateFailure ? 'Simulated card decline for testing retry flow' : undefined,
      })

      if (updated.status === 'CONFIRMED') {
        toast.success(`Booking ${updated.bookingReference} confirmed!`)
        dispatch(clearBookingDraft())
        navigate(`/bookings/${updated.id}`, { replace: true })
      } else if (updated.status === 'PAYMENT_FAILED') {
        toast.error(updated.payment?.failureReason || 'Payment declined. You can retry before expiration.')
      }
    } catch (err) {
      toast.error(getErrorMessage(err, 'Payment verification failed'))
    }
  }

  const handleRetryOrder = async () => {
    if (!activeBooking || isRetrying) return
    try {
      await retryPayment({
        bookingId: activeBooking.id,
        idempotencyKey: `${draft.idempotencyKey}-retry-${Date.now()}`,
      })
      toast.info('Created a fresh payment order. Please try completing payment.')
    } catch (err) {
      toast.error(getErrorMessage(err, 'Unable to initiate retry order'))
    }
  }

  const formatTimer = (secs: number): string => {
    const m = Math.floor(secs / 60)
    const s = secs % 60
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
  }

  return (
    <div className="kv-container kv-checkout-page">
      <div className="kv-checkout-page__header">
        <span className="kv-badge kv-badge--gold">Protected Reservation Checkout</span>
        <h1>Review & Confirm Your Event</h1>
      </div>

      {slotConflictMsg && (
        <div className="kv-card kv-conflict-alert" role="alert">
          <FiAlertCircle size={20} />
          <div>
            <strong>Slot Taken During Checkout</strong>
            <p>{slotConflictMsg}</p>
          </div>
          <button
            type="button"
            className="kv-btn kv-btn--outline"
            onClick={() => navigate(`/service/${hall?.id}`)}
          >
            Choose Another Time
          </button>
        </div>
      )}

      <div className="kv-checkout-grid">
        <div className="kv-checkout-main">
          {hall && (
            <section className="kv-card kv-checkout-section">
              <h2>1. Venue & Hourly Slot</h2>
              <div className="kv-checkout-hall">
                <div>
                  <h3>{hall.serviceName}</h3>
                  <p>{hall.address}</p>
                  <div className="kv-checkout-hall__tags">
                    <span className="kv-badge kv-badge--neutral">
                      <FiCalendar size={13} /> {draft.eventDate}
                    </span>
                    <span className="kv-badge kv-badge--neutral">
                      <FiClock size={13} /> {draft.startTime} – {draft.endTime} ({hours} hrs)
                    </span>
                    <span className="kv-badge kv-badge--gold">
                      {draft.eventType.replace(/_/g, ' ')} • {draft.guestCount} guests
                    </span>
                  </div>
                </div>
              </div>
            </section>
          )}

          {!activeBooking && (
            <section className="kv-card kv-checkout-section">
              <h2>2. Bundled Event Services ({draft.addons.length})</h2>
              {draft.addons.length === 0 ? (
                <p className="kv-muted-text">
                  No add-on services selected. You can add catering, decor, or music anytime before locking your slot.
                </p>
              ) : (
                <div className="kv-addon-list">
                  {draft.addons.map((addon) => (
                    <div key={addon.serviceId} className="kv-addon-row">
                      <div>
                        <strong>{addon.serviceName}</strong>
                        <span>
                          {addon.serviceType.replace(/_/g, ' ')} • ₹{addon.unitPrice.toLocaleString('en-IN')}
                        </span>
                      </div>
                      <div className="kv-addon-row__controls">
                        <button
                          type="button"
                          className="kv-qty-btn"
                          onClick={() =>
                            dispatch(
                              updateAddonQuantity({
                                serviceId: addon.serviceId,
                                quantity: addon.quantity - 1,
                              })
                            )
                          }
                          aria-label={`Decrease quantity for ${addon.serviceName}`}
                        >
                          <FiMinus size={14} />
                        </button>
                        <span>{addon.quantity}</span>
                        <button
                          type="button"
                          className="kv-qty-btn"
                          onClick={() =>
                            dispatch(
                              updateAddonQuantity({
                                serviceId: addon.serviceId,
                                quantity: addon.quantity + 1,
                              })
                            )
                          }
                          aria-label={`Increase quantity for ${addon.serviceName}`}
                        >
                          <FiPlus size={14} />
                        </button>
                        <button
                          type="button"
                          className="kv-qty-btn kv-qty-btn--remove"
                          onClick={() => dispatch(removeAddonFromDraft(addon.serviceId))}
                          aria-label={`Remove ${addon.serviceName}`}
                        >
                          <FiTrash2 size={14} />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>
          )}

          {!activeBooking ? (
            <form onSubmit={handleLockSlot} className="kv-card kv-checkout-section">
              <h2>3. Organizer Contact Details</h2>
              <div className="kv-checkout-form-grid">
                <label>
                  <span>Full Name *</span>
                  <input
                    type="text"
                    required
                    value={contactName}
                    onChange={(e) => setContactName(e.target.value)}
                  />
                </label>
                <label>
                  <span>Phone Number *</span>
                  <input
                    type="tel"
                    required
                    value={contactPhone}
                    onChange={(e) => setContactPhone(e.target.value)}
                  />
                </label>
                <label>
                  <span>Email Address *</span>
                  <input
                    type="email"
                    required
                    value={contactEmail}
                    onChange={(e) => setContactEmail(e.target.value)}
                  />
                </label>
                <label>
                  <span>Ceremony Notes (Optional)</span>
                  <input
                    type="text"
                    placeholder="Stage preferences, pooja timings..."
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                  />
                </label>
              </div>
              <button type="submit" className="kv-btn kv-btn--primary" disabled={isCreating}>
                {isCreating ? 'Locking Slot & Creating Payment Order...' : 'Lock Slot & Proceed to Payment'}
              </button>
            </form>
          ) : (
            <section className="kv-card kv-checkout-section kv-payment-box">
              <div className="kv-payment-box__head">
                <div>
                  <span className="kv-badge kv-badge--emerald">
                    <FiCheckCircle size={13} /> Slot Held • {activeBooking.bookingReference}
                  </span>
                  <h2>Complete Payment</h2>
                </div>
                {remainingSeconds !== null && (
                  <div className={`kv-hold-timer ${remainingSeconds < 120 ? 'urgent' : ''}`}>
                    <FiClock size={16} />
                    <span>Hold expires in {formatTimer(remainingSeconds)}</span>
                  </div>
                )}
              </div>

              <div className="kv-payment-box__meta">
                <div>
                  <small>Gateway Provider</small>
                  <strong>{activeBooking.payment?.gatewayProvider || 'SANDBOX'}</strong>
                </div>
                <div>
                  <small>Order ID</small>
                  <strong>{activeBooking.payment?.gatewayOrderId}</strong>
                </div>
                <div>
                  <small>Booking Status</small>
                  <strong>{activeBooking.status.replace(/_/g, ' ')}</strong>
                </div>
              </div>

              {activeBooking.status === 'PAYMENT_FAILED' && (
                <div className="kv-payment-failed-banner">
                  <p>{activeBooking.payment?.failureReason || 'Payment failed.'}</p>
                  <button
                    type="button"
                    className="kv-btn kv-btn--outline"
                    onClick={handleRetryOrder}
                    disabled={isRetrying}
                  >
                    {isRetrying ? 'Creating New Order...' : 'Generate New Payment Order'}
                  </button>
                </div>
              )}

              {activeBooking.status === 'PENDING_PAYMENT' && (
                <div className="kv-payment-actions">
                  <button
                    type="button"
                    className="kv-btn kv-btn--primary"
                    disabled={isVerifying || remainingSeconds === 0}
                    onClick={() => handleCompletePayment(false)}
                  >
                    <FiCreditCard size={17} />
                    {isVerifying
                      ? 'Confirming Booking...'
                      : `Pay ₹${activeBooking.totalAmount.toLocaleString('en-IN')} & Confirm`}
                  </button>
                  <button
                    type="button"
                    className="kv-btn kv-btn--danger"
                    disabled={isVerifying || remainingSeconds === 0}
                    onClick={() => handleCompletePayment(true)}
                  >
                    Simulate Payment Failure
                  </button>
                </div>
              )}
            </section>
          )}
        </div>

        <aside className="kv-checkout-summary">
          <div className="kv-card kv-summary-card">
            <h3>Price Breakdown</h3>
            <div className="kv-summary-rows">
              <div>
                <span>Convention Hall ({hours} hrs)</span>
                <strong>₹{hallFee.toLocaleString('en-IN')}</strong>
              </div>
              <div>
                <span>Event Add-On Services</span>
                <strong>₹{addonsFee.toLocaleString('en-IN')}</strong>
              </div>
              <div>
                <span>Taxes & GST (18%)</span>
                <strong>₹{taxFee.toLocaleString('en-IN')}</strong>
              </div>
              <div className="kv-summary-rows__total">
                <span>Total Payable</span>
                <strong>₹{totalFee.toLocaleString('en-IN')}</strong>
              </div>
            </div>

            <div className="kv-summary-trust">
              <FiShield size={16} />
              <span>
                100% refund if cancelled 72+ hrs prior; 50% refund 24–72 hrs prior. Idempotent
                checkout prevents duplicate charges.
              </span>
            </div>
          </div>
        </aside>
      </div>
    </div>
  )
}

export default CheckoutPage
