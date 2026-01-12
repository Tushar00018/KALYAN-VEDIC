import { useEffect, useState } from 'react'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardActions from '@mui/material/CardActions'
import CardContent from '@mui/material/CardContent'
import Typography from '@mui/material/Typography'
import './card.scss'
import { Service } from 'src/typing/responses'
import { useAuditMutation } from 'src/queries/useAuditMutations'
import { useSelector } from 'react-redux'
import { RootState } from 'src/store/store'
import { useNavigate } from 'react-router-dom'

interface ServiceCard {
  service: Service
}

const ServiceCard: React.FC<ServiceCard> = ({ service }) => {
  const [index, setIndex] = useState(0)
  const [fade, setFade] = useState(true)
  const navigate = useNavigate()
  const userId = useSelector((state: RootState) => state.commonDataReducer.metaData.id)
  const {
    serviceName,
    description,
    resource: { images },
  } = service
  const { mutate } = useAuditMutation()

  useEffect(() => {
    if (!images || images.length <= 1) return

    const interval = setInterval(() => {
      setFade(false)
      setTimeout(() => {
        setIndex((prev) => (prev + 1) % images.length)
        setFade(true)
      }, 400)
    }, 5000)

    return () => clearInterval(interval)
  }, [images])

  const handleServiceCardClick = () => {
    const payload: Audit = {
      userId: userId,
      type: 'SERVICE_VIEW',
      mappedData: {
        serviceId: service.id,
      },
    }
    mutate(payload)
    navigate(`/service/${service.id}`, { state: service })
  }

  return (
    <Card sx={{ cursor: 'pointer' }} className="service-card" onClick={handleServiceCardClick}>
      <div className="fade-wrapper">
        <img
          loading="lazy"
          src={images?.[index]}
          alt={serviceName}
          className={`fade-image ${fade ? 'fade-in' : 'fade-out'}`}
        />
      </div>
      <CardContent>
        <Typography gutterBottom variant="h5">
          {serviceName}
        </Typography>
        <Typography variant="body2" sx={{ color: 'text.secondary' }}>
          {description}
        </Typography>
      </CardContent>

      <CardActions>
        <Button size="small">Learn More</Button>
      </CardActions>
    </Card>
  )
}

export default ServiceCard
