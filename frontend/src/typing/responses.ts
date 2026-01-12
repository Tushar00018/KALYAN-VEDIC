type Status = 'ACTIVE' | 'MAINTENANCE' | 'BLOCKED' | 'DELETED' | 'PAUSED'
type ServiceType =
  | 'MINI_HALL'
  | 'MEDIUM_HALL'
  | 'LARGE_HALL'
  | 'CATERING'
  | 'MUSIC'
  | 'PHOTOSHOOT'
  | 'DECORATION'
interface Resources {
  id: string
  images: string[]
}

export interface Service {
  id: string
  serviceName: string
  description: string
  status: Status
  serviceType: ServiceType
  minCapacity: number
  maxCapacity: number
  resource: Resources
  price: number
  address: string
  data: Record<string, object>[]
}
