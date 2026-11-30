import React from 'react'
import { useLocation } from 'react-router-dom'
import ServiceCard from '@components/card'
import { CardsSkeleton, EmptyState } from '@components/feedback/FeedbackStates'
import { useDiscoverServices } from 'src/queries/useGetServices'
import './Services.scss'

const Services: React.FC = () => {
  const location = useLocation()
  const stateValue = (location.state as { value?: string } | null)?.value || ''
  const { data, isLoading } = useDiscoverServices({
    search: stateValue || undefined,
    page: 0,
    size: 18,
  })

  return (
    <div className="kv-container" style={{ padding: '36px 20px' }}>
      <h1 style={{ marginBottom: 8 }}>
        {stateValue ? `Results for "${stateValue}"` : 'All Venues & Event Services'}
      </h1>
      <p style={{ color: 'var(--text-muted)', marginBottom: 24 }}>
        {data ? `${data.totalElements} listings found` : 'Searching catalog...'}
      </p>

      {isLoading ? (
        <CardsSkeleton count={6} />
      ) : data && data.content.length > 0 ? (
        <div className="kv-grid-cards">
          {data.content.map((service) => (
            <ServiceCard key={service.id} service={service} />
          ))}
        </div>
      ) : (
        <EmptyState
          title="No matching services found"
          description="Try a different keyword or browse the full convention hall directory."
        />
      )}
    </div>
  )
}

export default Services
