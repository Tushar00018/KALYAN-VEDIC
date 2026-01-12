import ServiceCard from '@components/card'
import { useGetServices } from 'src/queries/useGetServices'
import { useGetRecentViewed } from 'src/queries/useGetRecentViewed'
import { Service } from 'src/typing/responses'
import Loading from '@components/loading/Index'
import './dashboard.scss'

const Dashboard: React.FC = () => {
  const { data: allServices, isLoading } = useGetServices()
  const { data: recentViewedServices } = useGetRecentViewed()

  if (isLoading) {
    return <Loading isForCards />
  }

  return (
    <div className="dashboard">
      {(recentViewedServices as Service[])?.length > 0 && (
        <section className="recent-services">
          <h3 className="section-title">Recently Viewed</h3>
          <div className="dashboard-cards horizontal-scroll">
            {(recentViewedServices as Service[]).map((service) => (
              <ServiceCard key={service.id} service={service} />
            ))}
          </div>
        </section>
      )}
      <section className="all-services">
        <h3 className="section-title">All Services</h3>
        <div className="dashboard-cards grid-view">
          {(allServices as Service[]).map((service) => (
            <ServiceCard key={service.id} service={service} />
          ))}
        </div>
      </section>
    </div>
  )
}

export default Dashboard;