import React, { useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useSelector } from 'react-redux'
import { FiFilter, FiRotateCcw } from 'react-icons/fi'
import ServiceCard from '@components/card'
import { CardsSkeleton, EmptyState, ErrorState } from '@components/feedback/FeedbackStates'
import { useDiscoverServices } from 'src/queries/useGetServices'
import { useGetRecentViewed } from 'src/queries/useGetRecentViewed'
import { useDebounce } from 'src/hooks/useDebounce'
import type { RootState } from 'src/store/store'
import type { ServiceCategory, ServiceDiscoveryParams, ServiceType } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import './venues.scss'

const FACILITY_CHIPS = ['AC', 'Parking', 'Stage', 'Generator Backup', 'Dining Hall', 'Bridal Suite']

const VenuesPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams()
  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged)
  const userId = useSelector((state: RootState) => state.commonDataReducer.metaData.id)

  const [search, setSearch] = useState(searchParams.get('search') || '')
  const [city, setCity] = useState(searchParams.get('city') || '')
  const [category, setCategory] = useState<ServiceCategory | ''>(
    (searchParams.get('category') as ServiceCategory) || ''
  )
  const [serviceType, setServiceType] = useState<ServiceType | ''>(
    (searchParams.get('serviceType') as ServiceType) || ''
  )
  const [minCapacity, setMinCapacity] = useState(searchParams.get('minCapacity') || '')
  const [maxPrice, setMaxPrice] = useState(searchParams.get('maxPrice') || '')
  const [facility, setFacility] = useState(searchParams.get('facility') || '')
  const [sortBy, setSortBy] = useState<'createdAt' | 'price' | 'averageRating' | 'maxCapacity'>(
    'createdAt'
  )
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc')
  const [page, setPage] = useState(0)

  const debouncedSearch = useDebounce(search, 300)
  const debouncedCity = useDebounce(city, 300)

  const discoveryParams: ServiceDiscoveryParams = useMemo(
    () => ({
      category: category || undefined,
      serviceType: serviceType || undefined,
      city: debouncedCity.trim() || undefined,
      search: debouncedSearch.trim() || undefined,
      minCapacity: minCapacity ? Number(minCapacity) : undefined,
      maxPrice: maxPrice ? Number(maxPrice) : undefined,
      facility: facility || undefined,
      sortBy,
      sortDir,
      page,
      size: 12,
    }),
    [category, serviceType, debouncedCity, debouncedSearch, minCapacity, maxPrice, facility, sortBy, sortDir, page]
  )

  const { data: pagedData, isLoading, isError, error, refetch } = useDiscoverServices(discoveryParams)
  const { data: recentViewed } = useGetRecentViewed(userId || undefined, isLoggedIn && Boolean(userId))

  const resetFilters = () => {
    setSearch('')
    setCity('')
    setCategory('')
    setServiceType('')
    setMinCapacity('')
    setMaxPrice('')
    setFacility('')
    setSortBy('createdAt')
    setSortDir('desc')
    setPage(0)
    setSearchParams({})
  }

  return (
    <div className="kv-container kv-venues-page">
      <div className="kv-venues-page__header">
        <div>
          <span className="kv-badge kv-badge--gold">Explore Kalyan Vedic</span>
          <h1>Convention Halls & Event Services</h1>
          <p>Filter by capacity, city, budget, and amenities — then lock your hourly slot live.</p>
        </div>
      </div>

      {isLoggedIn && recentViewed && recentViewed.length > 0 && (
        <section className="kv-recent-strip">
          <h2>Recently Viewed</h2>
          <div className="kv-recent-strip__row">
            {recentViewed.slice(0, 4).map((item) => (
              <ServiceCard key={`recent-${item.id}`} service={item} />
            ))}
          </div>
        </section>
      )}

      <div className="kv-venues-layout">
        <aside className="kv-card kv-filters-panel" aria-label="Filters">
          <div className="kv-filters-panel__head">
            <h3>
              <FiFilter size={16} /> Filters
            </h3>
            <button type="button" className="kv-btn kv-btn--ghost" onClick={resetFilters}>
              <FiRotateCcw size={14} /> Reset
            </button>
          </div>

          <label className="kv-filter-field">
            <span>Search Keyword</span>
            <input
              type="text"
              placeholder="Hall or service name..."
              value={search}
              onChange={(e) => {
                setSearch(e.target.value)
                setPage(0)
              }}
            />
          </label>

          <label className="kv-filter-field">
            <span>Category</span>
            <select
              value={category}
              onChange={(e) => {
                setCategory(e.target.value as ServiceCategory | '')
                setServiceType('')
                setPage(0)
              }}
            >
              <option value="">All Categories</option>
              <option value="VENUE">Convention Halls</option>
              <option value="FOOD">Catering</option>
              <option value="DECOR">Decoration</option>
              <option value="ENTERTAINMENT">Music & DJ</option>
              <option value="MEDIA">Photography</option>
            </select>
          </label>

          <label className="kv-filter-field">
            <span>Specific Type</span>
            <select
              value={serviceType}
              onChange={(e) => {
                setServiceType(e.target.value as ServiceType | '')
                setPage(0)
              }}
            >
              <option value="">Any Type</option>
              <option value="MINI_HALL">Mini Hall</option>
              <option value="MEDIUM_HALL">Medium Hall</option>
              <option value="LARGE_HALL">Large Hall</option>
              <option value="CATERING">Catering</option>
              <option value="DECORATION">Decoration</option>
              <option value="MUSIC">Music & DJ</option>
              <option value="PHOTOSHOOT">Photography</option>
            </select>
          </label>

          <label className="kv-filter-field">
            <span>City / Location</span>
            <input
              type="text"
              placeholder="e.g. Bengaluru"
              value={city}
              onChange={(e) => {
                setCity(e.target.value)
                setPage(0)
              }}
            />
          </label>

          <div className="kv-filter-row">
            <label className="kv-filter-field">
              <span>Min Guests</span>
              <input
                type="number"
                min={10}
                placeholder="100"
                value={minCapacity}
                onChange={(e) => {
                  setMinCapacity(e.target.value)
                  setPage(0)
                }}
              />
            </label>
            <label className="kv-filter-field">
              <span>Max ₹ / hr</span>
              <input
                type="number"
                min={0}
                placeholder="25000"
                value={maxPrice}
                onChange={(e) => {
                  setMaxPrice(e.target.value)
                  setPage(0)
                }}
              />
            </label>
          </div>

          <div className="kv-filter-field">
            <span>Facilities</span>
            <div className="kv-chip-list">
              {FACILITY_CHIPS.map((chip) => (
                <button
                  type="button"
                  key={chip}
                  className={`kv-chip ${facility === chip ? 'active' : ''}`}
                  onClick={() => {
                    setFacility((prev) => (prev === chip ? '' : chip))
                    setPage(0)
                  }}
                >
                  {chip}
                </button>
              ))}
            </div>
          </div>
        </aside>

        <section className="kv-venues-results">
          <div className="kv-venues-toolbar">
            <span className="kv-venues-toolbar__count">
              {pagedData ? `${pagedData.totalElements} listings found` : 'Loading listings...'}
            </span>
            <div className="kv-venues-toolbar__sort">
              <label htmlFor="sortBySelect">Sort by</label>
              <select
                id="sortBySelect"
                value={`${sortBy}:${sortDir}`}
                onChange={(e) => {
                  const [field, dir] = e.target.value.split(':') as [
                    'createdAt' | 'price' | 'averageRating' | 'maxCapacity',
                    'asc' | 'desc',
                  ]
                  setSortBy(field)
                  setSortDir(dir)
                  setPage(0)
                }}
              >
                <option value="createdAt:desc">Newest First</option>
                <option value="averageRating:desc">Top Rated</option>
                <option value="price:asc">Price: Low to High</option>
                <option value="price:desc">Price: High to Low</option>
                <option value="maxCapacity:desc">Capacity: Largest First</option>
              </select>
            </div>
          </div>

          {isLoading ? (
            <CardsSkeleton count={6} />
          ) : isError ? (
            <ErrorState message={getErrorMessage(error)} onRetry={() => refetch()} />
          ) : pagedData && pagedData.content.length > 0 ? (
            <>
              <div className="kv-grid-cards">
                {pagedData.content.map((service) => (
                  <ServiceCard key={service.id} service={service} />
                ))}
              </div>

              {pagedData.totalPages > 1 && (
                <div className="kv-pagination">
                  <button
                    type="button"
                    className="kv-btn kv-btn--outline"
                    disabled={pagedData.first}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                  >
                    Previous
                  </button>
                  <span>
                    Page {pagedData.page + 1} of {pagedData.totalPages}
                  </span>
                  <button
                    type="button"
                    className="kv-btn kv-btn--outline"
                    disabled={pagedData.last}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
            </>
          ) : (
            <EmptyState
              title="No matching halls or services"
              description="Try adjusting your guest capacity, city, or price ceiling to see more results."
              actionLabel="Clear All Filters"
              onAction={resetFilters}
            />
          )}
        </section>
      </div>
    </div>
  )
}

export default VenuesPage
