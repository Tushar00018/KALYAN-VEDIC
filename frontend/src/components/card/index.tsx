import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { FiMapPin, FiPlus, FiStar, FiUsers } from 'react-icons/fi'
import { toast } from 'react-toastify'
import type { ServiceDto } from 'src/types/api'
import type { RootState } from 'src/store/store'
import { addAddonToDraft } from 'src/store/reducer/bookingDraft'
import { useAuditMutation } from 'src/queries/useAuditMutations'
import './card.scss'

interface ServiceCardProps {
  service: ServiceDto
}

const FALLBACK_IMAGE =
  'https://images.unsplash.com/photo-1519167758481-83f550bb49b3?auto=format&fit=crop&w=900&q=80'

const isVenueType = (type: string): boolean =>
  type === 'MINI_HALL' || type === 'MEDIUM_HALL' || type === 'LARGE_HALL'

const ServiceCard: React.FC<ServiceCardProps> = ({ service }) => {
  const [index, setIndex] = useState(0)
  const [fade, setFade] = useState(true)
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const userId = useSelector((state: RootState) => state.commonDataReducer.metaData.id)
  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged)
  const { mutate: recordAudit } = useAuditMutation()

  const images = service.resource?.images?.length ? service.resource.images : [FALLBACK_IMAGE]

  useEffect(() => {
    if (images.length <= 1) return

    const interval = setInterval(() => {
      setFade(false)
      setTimeout(() => {
        setIndex((prev) => (prev + 1) % images.length)
        setFade(true)
      }, 350)
    }, 5000)

    return () => clearInterval(interval)
  }, [images.length])

  const handleCardClick = () => {
    if (isLoggedIn && userId) {
      recordAudit({
        userId,
        type: 'SERVICE_VIEW',
        mappedData: { serviceId: service.id },
      })
    }
    navigate(`/service/${service.id}`, { state: service })
  }

  const handleAddAddon = (e: React.MouseEvent) => {
    e.stopPropagation()
    dispatch(
      addAddonToDraft({
        serviceId: service.id,
        serviceName: service.serviceName,
        serviceType: service.serviceType,
        unitPrice: service.price,
        quantity: 1,
        imageUrl: images[0],
      })
    )
    toast.success(`Added "${service.serviceName}" to your event builder`)
  }

  const priceLabel = isVenueType(service.serviceType) ? '/ hr' : '/ event'

  return (
    <article
      className="kv-card kv-service-card"
      onClick={handleCardClick}
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault()
          handleCardClick()
        }
      }}
      aria-label={`View ${service.serviceName}`}
    >
      <div className="kv-service-card__media">
        <img
          loading="lazy"
          src={images[index] || FALLBACK_IMAGE}
          alt={service.serviceName}
          className={`kv-service-card__img ${fade ? 'fade-in' : 'fade-out'}`}
        />
        <span className="kv-badge kv-badge--gold kv-service-card__type">
          {service.serviceType.replace(/_/g, ' ')}
        </span>
        {typeof service.averageRating === 'number' && service.averageRating > 0 && (
          <span className="kv-service-card__rating">
            <FiStar size={13} fill="currentColor" /> {service.averageRating.toFixed(1)}
          </span>
        )}
      </div>

      <div className="kv-service-card__body">
        <div className="kv-service-card__header">
          <h3 className="kv-service-card__title">{service.serviceName}</h3>
        </div>

        <p className="kv-service-card__location">
          <FiMapPin size={14} /> {service.city || service.address}
        </p>

        <p className="kv-service-card__desc">{service.description}</p>

        <div className="kv-service-card__meta">
          <span className="kv-service-card__capacity">
            <FiUsers size={14} /> {service.minCapacity}–{service.maxCapacity} guests
          </span>
          <span className="kv-service-card__price">
            ₹{service.price.toLocaleString('en-IN')} <span>{priceLabel}</span>
          </span>
        </div>

        <div className="kv-service-card__actions">
          <button
            type="button"
            className="kv-btn kv-btn--primary kv-service-card__cta"
            onClick={(e) => {
              e.stopPropagation()
              handleCardClick()
            }}
          >
            {isVenueType(service.serviceType) ? 'Check Availability' : 'View Details'}
          </button>

          {!isVenueType(service.serviceType) && (
            <button
              type="button"
              className="kv-btn kv-btn--outline"
              onClick={handleAddAddon}
              title="Add to Event Builder"
            >
              <FiPlus size={15} /> Add
            </button>
          )}
        </div>
      </div>
    </article>
  )
}

export default ServiceCard
