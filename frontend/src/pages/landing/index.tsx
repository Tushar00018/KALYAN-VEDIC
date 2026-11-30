import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  FiArrowRight,
  FiCalendar,
  FiCheckCircle,
  FiClock,
  FiMapPin,
  FiSearch,
  FiShield,
  FiUsers,
} from 'react-icons/fi'
import ServiceCard from '@components/card'
import { CardsSkeleton, EmptyState } from '@components/feedback/FeedbackStates'
import { useDiscoverServices } from 'src/queries/useGetServices'
import './landing.scss'

const CEREMONY_CATEGORIES = [
  {
    title: 'Convention Halls',
    subtitle: 'Grand AC Mandapams, Mini & Medium Halls',
    category: 'VENUE',
    image:
      'https://images.unsplash.com/photo-1519167758481-83f550bb49b3?auto=format&fit=crop&w=800&q=80',
  },
  {
    title: 'Catering & Feasts',
    subtitle: 'Traditional Banana-Leaf & Banquet Menus',
    category: 'FOOD',
    image:
      'https://images.unsplash.com/photo-1555244162-803834f70033?auto=format&fit=crop&w=800&q=80',
  },
  {
    title: 'Floral & Mandap Decor',
    subtitle: 'Sacred Naming, Engagement & Stage Styling',
    category: 'DECOR',
    image:
      'https://images.unsplash.com/photo-1519225421980-715cb0215aed?auto=format&fit=crop&w=800&q=80',
  },
  {
    title: 'Music & Photography',
    subtitle: 'Nadaswaram, Live Bands & Candid Films',
    category: 'MEDIA',
    image:
      'https://images.unsplash.com/photo-1511285560929-80b456fea0bc?auto=format&fit=crop&w=800&q=80',
  },
]

const BOOKING_STEPS = [
  {
    icon: FiSearch,
    title: '1. Discover & Filter',
    desc: 'Browse convention halls by city, guest capacity, facilities, and transparent hourly rates.',
  },
  {
    icon: FiClock,
    title: '2. Live Hourly Slot Check',
    desc: 'Pick your exact event date and custom start–end hours verified directly against PostgreSQL locks.',
  },
  {
    icon: FiCheckCircle,
    title: '3. Bundle Event Services',
    desc: 'Pair catering, floral decor, music, and photography into a single unified reservation.',
  },
  {
    icon: FiShield,
    title: '4. Protected Checkout',
    desc: '15-minute exclusive hold, idempotent payment confirmation, and policy-backed instant refunds.',
  },
]

const LandingPage: React.FC = () => {
  const navigate = useNavigate()
  const [cityQuery, setCityQuery] = useState('')
  const [guests, setGuests] = useState('')
  const [category, setCategory] = useState('VENUE')

  const { data: featuredPage, isLoading } = useDiscoverServices({
    category: 'VENUE',
    page: 0,
    size: 6,
    sortBy: 'averageRating',
    sortDir: 'desc',
  })

  const handleHeroSearch = (e: React.FormEvent) => {
    e.preventDefault()
    const params = new URLSearchParams()
    if (category) params.set('category', category)
    if (cityQuery.trim()) params.set('city', cityQuery.trim())
    if (guests.trim()) params.set('minCapacity', guests.trim())
    navigate(`/venues?${params.toString()}`)
  }

  return (
    <div className="kv-landing">
      <section className="kv-hero">
        <div className="kv-container kv-hero__inner">
          <div className="kv-hero__copy">
            <span className="kv-badge kv-badge--gold">Trusted Convention & Ceremony Platform</span>
            <h1>Celebrate Sacred Milestones in Timeless Venues</h1>
            <p>
              From intimate naming ceremonies and vibrant engagements to 1,000-guest conventions —
              reserve verified halls by the hour with integrated catering, decor, and instant slot protection.
            </p>

            <form onSubmit={handleHeroSearch} className="kv-card kv-hero__search">
              <label className="kv-hero__field">
                <span>
                  <FiMapPin size={15} /> City or Venue
                </span>
                <input
                  type="text"
                  placeholder="Bengaluru, Mysuru, Hyderabad..."
                  value={cityQuery}
                  onChange={(e) => setCityQuery(e.target.value)}
                />
              </label>

              <label className="kv-hero__field">
                <span>
                  <FiUsers size={15} /> Guests
                </span>
                <input
                  type="number"
                  min={10}
                  placeholder="e.g. 250"
                  value={guests}
                  onChange={(e) => setGuests(e.target.value)}
                />
              </label>

              <label className="kv-hero__field">
                <span>
                  <FiCalendar size={15} /> Category
                </span>
                <select value={category} onChange={(e) => setCategory(e.target.value)}>
                  <option value="VENUE">Convention Halls</option>
                  <option value="FOOD">Catering</option>
                  <option value="DECOR">Decoration</option>
                  <option value="ENTERTAINMENT">Music & DJ</option>
                  <option value="MEDIA">Photography</option>
                </select>
              </label>

              <button type="submit" className="kv-btn kv-btn--primary kv-hero__submit">
                <FiSearch size={17} /> Search Venues
              </button>
            </form>
          </div>
        </div>
      </section>

      <section className="kv-container kv-section">
        <div className="kv-section__head">
          <div>
            <span className="kv-badge kv-badge--emerald">Curated Categories</span>
            <h2>Everything Your Ceremony Needs</h2>
          </div>
          <Link to="/venues" className="kv-btn kv-btn--outline">
            Explore Full Catalog <FiArrowRight size={15} />
          </Link>
        </div>

        <div className="kv-category-grid">
          {CEREMONY_CATEGORIES.map((item) => (
            <button
              type="button"
              key={item.category}
              className="kv-card kv-category-card"
              onClick={() => navigate(`/venues?category=${item.category}`)}
            >
              <img src={item.image} alt={item.title} loading="lazy" />
              <div className="kv-category-card__overlay">
                <h3>{item.title}</h3>
                <p>{item.subtitle}</p>
              </div>
            </button>
          ))}
        </div>
      </section>

      <section className="kv-container kv-section">
        <div className="kv-section__head">
          <div>
            <span className="kv-badge kv-badge--gold">Top Rated</span>
            <h2>Featured Convention Halls</h2>
          </div>
          <Link to="/venues?category=VENUE" className="kv-btn kv-btn--outline">
            View All Halls <FiArrowRight size={15} />
          </Link>
        </div>

        {isLoading ? (
          <CardsSkeleton count={3} />
        ) : featuredPage?.content?.length ? (
          <div className="kv-grid-cards">
            {featuredPage.content.map((hall) => (
              <ServiceCard key={hall.id} service={hall} />
            ))}
          </div>
        ) : (
          <EmptyState
            title="Venues are being onboarded"
            description="No active convention halls found yet. Browse all services or partner as a provider to list your hall."
            actionLabel="Browse All Services"
            onAction={() => navigate('/venues')}
          />
        )}
      </section>

      <section className="kv-section kv-steps-band">
        <div className="kv-container">
          <div className="kv-section__head">
            <div>
              <span className="kv-badge kv-badge--gold">Zero Double-Booking Guarantee</span>
              <h2>How Kalyan Vedic Works</h2>
            </div>
          </div>
          <div className="kv-steps-grid">
            {BOOKING_STEPS.map(({ icon: Icon, title, desc }) => (
              <div key={title} className="kv-card kv-step-card">
                <div className="kv-step-card__icon">
                  <Icon size={22} />
                </div>
                <h3>{title}</h3>
                <p>{desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>
    </div>
  )
}

export default LandingPage
