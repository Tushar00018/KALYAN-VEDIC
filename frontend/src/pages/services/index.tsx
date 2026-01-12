import { useLocation } from 'react-router-dom'
import './Services.scss'
import { useGetServices } from 'src/queries/useGetServices'
import Loading from '@components/loading/Index'
import { Service } from 'src/typing/responses'
import ServiceCard from '@components/card'

const Services: React.FC = () => {
  const { state: { value } } = useLocation()
  const { data, isPending } = useGetServices(value)

  if (isPending) {
    return <Loading isForCards />
  }

  return (
    <div className='search-service-container' >
      <span>
        <b>Showing Results for :</b> {value}
      </span>
      <div className='service-cards' >
        {(data as Service[])?.map((service) => {
          return <ServiceCard key={service.id} service={service} />
        })}
      </div>
    </div>
  )
}

export default Services
