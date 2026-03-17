import { useEffect, useState } from 'react'
import './Services.scss'
import { useLocation } from 'react-router-dom'
import { Service } from 'src/typing/responses'
import { useBreadCrumb } from 'src/hooks/useBreadCrumb'

const ServiceView: React.FC = () => {
  const { state } = useLocation()
  const serviceData: Service = state
  const images = serviceData.resource.images.slice(0, 5)
  const [activeImage, setActiveImage] = useState(images[0])
  const { truncateLastBread } = useBreadCrumb();

  useEffect(() => {
    return () => truncateLastBread();
  }, []);

  return (
    <div className="service-view">
      <div className="service-view__container">
        <div className="service-view__images">
          <div className="service-view__thumbnail-list">
            {images.map((img, index) => (
              <img
                key={index}
                src={img}
                alt="service thumbnail"
                className={activeImage === img ? 'active' : ''}
                onMouseEnter={() => setActiveImage(img)}
              />
            ))}
          </div>

          <div className="service-view__main-image">
            <img src={activeImage} alt="service" />
          </div>
        </div>

        <div className="service-view__details">
          <h1 className="service-view__title">{serviceData.serviceName}</h1>
          <p className="service-view__type">{serviceData.serviceType}</p>
          <div className="service-view__price">₹{serviceData.price.toLocaleString()}</div>
          <div className="service-view__capacity">
            Capacity: {serviceData.minCapacity} – {serviceData.maxCapacity} people
          </div>
          <div className="service-view__description">{serviceData.description}</div>
          <div className="service-view__address">📍 {serviceData.address}</div>
        </div>
      </div>
    </div>
  )
}

export default ServiceView
