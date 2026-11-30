import React, { useMemo, useState } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { toast } from 'react-toastify'
import {
  FiCalendar,
  FiCheckCircle,
  FiClock,
  FiMapPin,
  FiPlus,
  FiStar,
  FiUsers,
} from 'react-icons/fi'
import { DetailSkeleton, ErrorState } from '@components/feedback/FeedbackStates'
import {
  useAddReview,
  useDiscoverServices,
  useServiceById,
  useServiceReviews,
} from 'src/queries/useGetServices'
import { useAvailability } from 'src/queries/useBookings'
import { addAddonToDraft, setHallSelection } from 'src/store/reducer/bookingDraft'
import type { RootState } from 'src/store/store'
import type { EventType, ServiceDto } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import './Services.scss'

const FALLBACK_IMAGE =
  'https://images.unsplash.com/photo-1519167758481-83f550bb49b3?auto=format&fit=crop&w=1200&q=80'

const HOURS = Array.from({ length: 17 }, (_, i) => {
  const hour = i + 6
  return `${String(hour).padStart(2, '0')}:00`
})

const getTodayIso = (): string => {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return d.toISOString().slice(0, 10)
}

const isVenueType = (type?: string): boolean =>
  type === 'MINI_HALL' || type === 'MEDIUM_HALL' || type === 'LARGE_HALL'

const ServiceView: React.FC = () => {
  const { id } = useParams<{ id: string }>()
  const location = useLocation()
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const stateService = (location.state as ServiceDto | null) || null

  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged)
  const { data: fetchedService, isLoading, isError, error, refetch } = useServiceById(id)
  const serviceData = fetchedService || stateService

  const images = useMemo(() => {
    const imgs = serviceData?.resource?.images
    return imgs && imgs.length > 0 ? imgs.slice(0, 6) : [FALLBACK_IMAGE]
  }, [serviceData])

  const [activeImageIdx, setActiveImageIdx] = useState(0)
  const [eventDate, setEventDate] = useState(getTodayIso())
  const [startTime, setStartTime] = useState('10:00')
  const [endTime, setEndTime] = useState('14:00')
  const [eventType, setEventType] = useState<EventType>('ENGAGEMENT')
  const [guestCount, setGuestCount] = useState<number>(150)

  const [reviewRating, setReviewRating] = useState(5)
  const [reviewText, setReviewText] = useState('')

  const isVenue = isVenueType(serviceData?.serviceType)
  const { data: availability, isFetching: checkingAvailability } = useAvailability(
    isVenue ? serviceData?.id : undefined,
    isVenue ? eventDate : undefined,
    startTime,
    endTime
  )
  const { data: addonSuggestions } = useDiscoverServices(
    { page: 0, size: 8, sortBy: 'averageRating', sortDir: 'desc' },
    isVenue
  )
  const { data: reviewsPage } = useServiceReviews(serviceData?.id)
  const { mutate: submitReview, isPending: submittingReview } = useAddReview(serviceData?.id || '')

  if (isLoading && !serviceData) {
    return <DetailSkeleton />
  }

  if (isError && !serviceData) {
    return (
      <div className="kv-container" style={{ padding: '48px 20px' }}>
        <ErrorState message={getErrorMessage(error)} onRetry={() => refetch()} />
      </div>
    )
  }

  if (!serviceData) {
    return (
      <div className="kv-container" style={{ padding: '48px 20px' }}>
        <ErrorState message="Venue or service not found." />
      </div>
    )
  }

  const startHourNum = Number(startTime.split(':')[0])
  const endHourNum = Number(endTime.split(':')[0])
  const durationHours = Math.max(0, endHourNum - startHourNum)
  const estimatedHallFee = durationHours * serviceData.price

  const handleProceedToBooking = () => {
    if (durationHours < 1) {
      toast.error('Please select an end time at least 1 hour after start time.')
      return
    }
    if (availability && !availability.available) {
      toast.error(availability.message || 'Selected time slot is unavailable.')
      return
    }
    if (guestCount > serviceData.maxCapacity) {
      toast.error(`Guest count exceeds maximum hall capacity (${serviceData.maxCapacity}).`)
      return
    }

    dispatch(
      setHallSelection({
        hall: serviceData,
        eventDate,
        startTime,
        endTime,
        eventType,
        guestCount,
      })
    )

    if (!isLoggedIn) {
      toast.info('Please sign in to complete your reservation.')
      navigate('/login', { state: { from: '/checkout' } })
      return
    }
    navigate('/checkout')
  }

  const handleAddServiceToBuilder = (addon: ServiceDto) => {
    dispatch(
      addAddonToDraft({
        serviceId: addon.id,
        serviceName: addon.serviceName,
        serviceType: addon.serviceType,
        unitPrice: addon.price,
        quantity: 1,
        imageUrl: addon.resource?.images?.[0],
      })
    )
    toast.success(`Added "${addon.serviceName}" to your event builder`)
  }

  const handleSubmitReview = (e: React.FormEvent) => {
    e.preventDefault()
    if (!isLoggedIn) {
      toast.info('Please sign in to submit a review.')
      navigate('/login', { state: { from: `/service/${serviceData.id}` } })
      return
    }
    if (!reviewText.trim()) {
      toast.error('Please write a short review message.')
      return
    }
    submitReview(
      { rating: reviewRating, message: reviewText.trim() },
      {
        onSuccess: () => {
          toast.success('Thank you! Your review has been published.')
          setReviewText('')
        },
        onError: (err) => toast.error(getErrorMessage(err)),
      }
    )
  }

  const nonVenueAddons = (addonSuggestions?.content || []).filter(
    (s) => !isVenueType(s.serviceType)
  )

  return (
    <div className="kv-container kv-detail-page">
      <div className="kv-detail-grid">
        <div className="kv-detail-main">
          <div className="kv-card kv-gallery">
            <div className="kv-gallery__main">
              <img
                src={images[activeImageIdx] || FALLBACK_IMAGE}
                alt={serviceData.serviceName}
              />
            </div>
            {images.length > 1 && (
              <div className="kv-gallery__thumbs">
                {images.map((img, idx) => (
                  <button
                    type="button"
                    key={`${img}-${idx}`}
                    className={`kv-gallery__thumb ${idx === activeImageIdx ? 'active' : ''}`}
                    onClick={() => setActiveImageIdx(idx)}
                  >
                    <img src={img} alt={`${serviceData.serviceName} ${idx + 1}`} />
                  </button>
                ))}
              </div>
            )}
          </div>

          <section className="kv-card kv-detail-info">
            <div className="kv-detail-info__badges">
              <span className="kv-badge kv-badge--gold">
                {serviceData.serviceType.replace(/_/g, ' ')}
              </span>
              {typeof serviceData.averageRating === 'number' && serviceData.averageRating > 0 && (
                <span className="kv-badge kv-badge--emerald">
                  <FiStar size={13} /> {serviceData.averageRating.toFixed(1)} ({serviceData.reviewCount || 0} reviews)
                </span>
              )}
            </div>

            <h1>{serviceData.serviceName}</h1>

            <div className="kv-detail-info__meta">
              <span>
                <FiMapPin size={16} /> {serviceData.address}
              </span>
              <span>
                <FiUsers size={16} /> Capacity: {serviceData.minCapacity} – {serviceData.maxCapacity} guests
              </span>
            </div>

            <p className="kv-detail-info__desc">{serviceData.description}</p>

            {serviceData.facilities && serviceData.facilities.length > 0 && (
              <div className="kv-detail-info__facilities">
                <h3>Included Facilities & Amenities</h3>
                <div className="kv-chip-list">
                  {serviceData.facilities.map((fac) => (
                    <span key={fac} className="kv-badge kv-badge--neutral">
                      <FiCheckCircle size={13} /> {fac}
                    </span>
                  ))}
                </div>
              </div>
            )}
          </section>

          {isVenue && nonVenueAddons.length > 0 && (
            <section className="kv-card kv-detail-info">
              <h2>Enhance Your Event With Add-On Services</h2>
              <p className="kv-detail-info__sub">
                Bundle catering, floral mandap decor, photography, or music into your checkout.
              </p>
              <div className="kv-addons-mini-grid">
                {nonVenueAddons.slice(0, 4).map((addon) => (
                  <div key={addon.id} className="kv-addon-mini">
                    <div>
                      <strong>{addon.serviceName}</strong>
                      <span>
                        {addon.serviceType.replace(/_/g, ' ')} • ₹{addon.price.toLocaleString('en-IN')}
                      </span>
                    </div>
                    <button
                      type="button"
                      className="kv-btn kv-btn--outline"
                      onClick={() => handleAddServiceToBuilder(addon)}
                    >
                      <FiPlus size={14} /> Add
                    </button>
                  </div>
                ))}
              </div>
            </section>
          )}

          <section className="kv-card kv-detail-info">
            <h2>Guest Reviews & Ratings</h2>
            <form onSubmit={handleSubmitReview} className="kv-review-form">
              <div className="kv-review-form__row">
                <label>
                  Rating
                  <select
                    value={reviewRating}
                    onChange={(e) => setReviewRating(Number(e.target.value))}
                  >
                    <option value={5}>5 Stars — Exceptional</option>
                    <option value={4}>4 Stars — Very Good</option>
                    <option value={3}>3 Stars — Good</option>
                    <option value={2}>2 Stars — Fair</option>
                    <option value={1}>1 Star — Needs Improvement</option>
                  </select>
                </label>
              </div>
              <textarea
                rows={3}
                placeholder="Share your experience with this venue or service..."
                value={reviewText}
                onChange={(e) => setReviewText(e.target.value)}
              />
              <button type="submit" className="kv-btn kv-btn--outline" disabled={submittingReview}>
                {submittingReview ? 'Submitting...' : 'Submit Review'}
              </button>
            </form>

            <div className="kv-reviews-list">
              {reviewsPage?.content?.length ? (
                reviewsPage.content.map((rev) => (
                  <div key={rev.id} className="kv-review-item">
                    <div className="kv-review-item__head">
                      <strong>{rev.userName || 'Verified Guest'}</strong>
                      <span className="kv-badge kv-badge--gold">
                        <FiStar size={12} /> {rev.rating}/5
                      </span>
                    </div>
                    <p>{rev.message}</p>
                  </div>
                ))
              ) : (
                <p className="kv-detail-info__sub">No reviews yet. Be the first to share feedback!</p>
              )}
            </div>
          </section>
        </div>

        <aside className="kv-detail-sidebar">
          <div className="kv-card kv-booking-widget">
            <div className="kv-booking-widget__price">
              <strong>₹{serviceData.price.toLocaleString('en-IN')}</strong>
              <span>{isVenue ? 'per hour' : 'per event'}</span>
            </div>

            {isVenue ? (
              <>
                <div className="kv-booking-widget__fields">
                  <label>
                    <span>
                      <FiCalendar size={14} /> Event Date
                    </span>
                    <input
                      type="date"
                      min={getTodayIso()}
                      value={eventDate}
                      onChange={(e) => setEventDate(e.target.value)}
                    />
                  </label>

                  <div className="kv-booking-widget__time-row">
                    <label>
                      <span>
                        <FiClock size={14} /> Start Time
                      </span>
                      <select value={startTime} onChange={(e) => setStartTime(e.target.value)}>
                        {HOURS.slice(0, -1).map((h) => (
                          <option key={h} value={h}>
                            {h}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label>
                      <span>End Time</span>
                      <select value={endTime} onChange={(e) => setEndTime(e.target.value)}>
                        {HOURS.slice(1).map((h) => (
                          <option key={h} value={h}>
                            {h}
                          </option>
                        ))}
                      </select>
                    </label>
                  </div>

                  <label>
                    <span>Ceremony / Event Type</span>
                    <select
                      value={eventType}
                      onChange={(e) => setEventType(e.target.value as EventType)}
                    >
                      <option value="NAMING_CEREMONY">Naming Ceremony</option>
                      <option value="ENGAGEMENT">Engagement</option>
                      <option value="WEDDING">Wedding</option>
                      <option value="RECEPTION">Reception</option>
                      <option value="BIRTHDAY">Birthday Celebration</option>
                      <option value="CORPORATE_EVENT">Corporate Event</option>
                      <option value="CULTURAL_PROGRAM">Cultural Program</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </label>

                  <label>
                    <span>Expected Guests (Max {serviceData.maxCapacity})</span>
                    <input
                      type="number"
                      min={serviceData.minCapacity}
                      max={serviceData.maxCapacity}
                      value={guestCount}
                      onChange={(e) => setGuestCount(Number(e.target.value))}
                    />
                  </label>
                </div>

                <div
                  className={`kv-availability-banner ${
                    availability?.available === false ? 'unavailable' : 'available'
                  }`}
                >
                  {checkingAvailability
                    ? 'Checking live PostgreSQL slot availability...'
                    : durationHours < 1
                      ? 'End time must be at least 1 hour after start time.'
                      : availability?.message || 'Select date & time to check live availability'}
                </div>

                {availability && availability.bookedWindows.length > 0 && (
                  <div className="kv-booked-windows">
                    <small>Reserved windows on {eventDate}:</small>
                    <div className="kv-chip-list">
                      {availability.bookedWindows.map((w, idx) => (
                        <span key={idx} className="kv-badge kv-badge--danger">
                          {w.startTime.slice(0, 5)} – {w.endTime.slice(0, 5)}
                        </span>
                      ))}
                    </div>
                  </div>
                )}

                <div className="kv-booking-widget__summary">
                  <div>
                    <span>Hall Estimate ({durationHours} hrs)</span>
                    <strong>₹{estimatedHallFee.toLocaleString('en-IN')}</strong>
                  </div>
                  <small>GST (18%) & selected add-ons calculated at checkout.</small>
                </div>

                <button
                  type="button"
                  className="kv-btn kv-btn--primary kv-booking-widget__cta"
                  disabled={checkingAvailability || durationHours < 1 || availability?.available === false}
                  onClick={handleProceedToBooking}
                >
                  Reserve Slot & Proceed to Checkout
                </button>
              </>
            ) : (
              <div className="kv-booking-widget__addon-cta">
                <p>
                  Add this service to your Kalyan Vedic Event Builder and pair it with any
                  convention hall reservation.
                </p>
                <button
                  type="button"
                  className="kv-btn kv-btn--primary kv-booking-widget__cta"
                  onClick={() => handleAddServiceToBuilder(serviceData)}
                >
                  <FiPlus size={16} /> Add to Event Builder
                </button>
                <button
                  type="button"
                  className="kv-btn kv-btn--outline kv-booking-widget__cta"
                  onClick={() => navigate('/venues?category=VENUE')}
                >
                  Choose a Convention Hall
                </button>
              </div>
            )}
          </div>
        </aside>
      </div>
    </div>
  )
}

export default ServiceView
