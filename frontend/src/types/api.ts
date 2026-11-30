export type UserType = 'PROVIDER' | 'USER' | 'ADMIN'
export type UserStatus = 'ACTIVE' | 'BLOCKED' | 'DELETED'

export type ServiceStatus = 'ACTIVE' | 'MAINTENANCE' | 'BLOCKED' | 'DELETED' | 'PAUSED'
export type ServiceCategory = 'VENUE' | 'FOOD' | 'ENTERTAINMENT' | 'MEDIA' | 'DECOR'
export type ServiceType =
  | 'MINI_HALL'
  | 'MEDIUM_HALL'
  | 'LARGE_HALL'
  | 'CATERING'
  | 'MUSIC'
  | 'PHOTOSHOOT'
  | 'DECORATION'

export type EventType =
  | 'NAMING_CEREMONY'
  | 'ENGAGEMENT'
  | 'WEDDING'
  | 'RECEPTION'
  | 'BIRTHDAY'
  | 'CORPORATE_EVENT'
  | 'CULTURAL_PROGRAM'
  | 'OTHER'

export type BookingStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'PAYMENT_FAILED'
  | 'EXPIRED'
  | 'CANCELLED'
  | 'REFUND_INITIATED'
  | 'REFUNDED'

export type PaymentStatus = 'CREATED' | 'AUTHORIZED' | 'CAPTURED' | 'FAILED'
export type PaymentProvider = 'SANDBOX' | 'RAZORPAY'

export interface ErrorResponseDto {
  code: string
  message: string
  path?: string
  timestamp?: string
  failedValidations?: Record<string, string>
}

export interface ApiResponseDto<T> {
  success: boolean
  message?: string
  data: T
  error?: ErrorResponseDto
  correlationId?: string
}

export interface PagedResponseDto<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface UserDto {
  id: string
  firstName: string
  lastName: string
  email: string
  mobile: string
  type: UserType
  status: UserStatus
  profile?: string
  address?: string
  isMobileVerified?: boolean
  isEmailVerified?: boolean
  createdAt?: string
}

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  firstName: string
  lastName: string
  email: string
  mobile: string
  password: string
  type: 'USER' | 'PROVIDER'
  address?: string
}

export interface UpdateProfilePayload {
  firstName?: string
  lastName?: string
  mobile?: string
  address?: string
  profile?: string
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export interface ResetPasswordPayload {
  email?: string
  mobile?: string
  oldPassword: string
  newPassword: string
}

export interface ServiceResourceDto {
  id: string
  images: string[]
}

export interface ReviewDto {
  id: string
  serviceId?: string
  userId?: string
  userName?: string
  rating: number
  message: string
  createdAt?: string
}

export interface ReviewPayload {
  rating: number
  message: string
}

export interface ServiceDto {
  id: string
  ownerId?: string
  serviceName: string
  description: string
  status: ServiceStatus
  serviceType: ServiceType
  category?: ServiceCategory
  minCapacity: number
  maxCapacity: number
  resource?: ServiceResourceDto
  price: number
  priceUnit?: string
  address: string
  city?: string
  latitude?: number
  longitude?: number
  facilities?: string[]
  averageRating?: number
  reviewCount?: number
  review?: ReviewDto[]
  data?: Record<string, unknown>
  createdAt?: string
}

export interface CreateServicePayload {
  serviceName: string
  serviceType: ServiceType
  status: ServiceStatus
  minCapacity: number
  maxCapacity: number
  description: string
  resource: string
  price: number
  priceUnit?: string
  address: string
  city?: string
  latitude: number
  longitude: number
  facilities?: string[]
  data?: Record<string, unknown>
}

export interface ServiceDiscoveryParams {
  category?: ServiceCategory | ''
  serviceType?: ServiceType | ''
  city?: string
  search?: string
  minCapacity?: number
  maxCapacity?: number
  minPrice?: number
  maxPrice?: number
  facility?: string
  ownerId?: string
  sortBy?: 'createdAt' | 'price' | 'averageRating' | 'maxCapacity'
  sortDir?: 'asc' | 'desc'
  page?: number
  size?: number
}

export interface TimeWindowDto {
  startTime: string
  endTime: string
  status: string
}

export interface AvailabilityResponseDto {
  hallId: string
  eventDate: string
  available: boolean
  message: string
  bookedWindows: TimeWindowDto[]
}

export interface BookingAddonPayload {
  serviceId: string
  serviceName: string
  serviceType?: string
  quantity: number
  unitPrice: number
}

export interface CreateBookingPayload {
  hallId: string
  hallName: string
  hallAddress?: string
  hallHourlyRate: number
  eventType: EventType
  eventDate: string
  startTime: string
  endTime: string
  guestCount: number
  contactName: string
  contactPhone: string
  contactEmail: string
  notes?: string
  addons?: BookingAddonPayload[]
}

export interface BookingAddonDto {
  id: string
  serviceId: string
  serviceName: string
  serviceType?: string
  quantity: number
  unitPrice: number
  totalPrice: number
}

export interface PaymentInfoDto {
  paymentId: string
  gatewayProvider: PaymentProvider
  gatewayOrderId: string
  gatewayPaymentId?: string
  checkoutKeyId?: string
  amount: number
  currency: string
  status: PaymentStatus
  failureReason?: string
}

export interface RefundInfoDto {
  id: string
  gatewayRefundId?: string
  amount: number
  reason?: string
  status: string
  createdAt: string
}

export interface BookingResponseDto {
  id: string
  bookingReference: string
  userId: string
  hallId: string
  hallName: string
  hallAddress?: string
  eventType: EventType
  eventDate: string
  startTime: string
  endTime: string
  guestCount: number
  status: BookingStatus
  baseHallAmount: number
  addonsAmount: number
  taxAmount: number
  totalAmount: number
  currency: string
  expiresAt: string
  contactName: string
  contactPhone: string
  contactEmail: string
  notes?: string
  cancellationReason?: string
  cancelledAt?: string
  createdAt: string
  addons: BookingAddonDto[]
  payment?: PaymentInfoDto
  refunds: RefundInfoDto[]
}

export interface VerifyPaymentPayload {
  bookingId: string
  gatewayOrderId: string
  gatewayPaymentId: string
  gatewaySignature: string
  simulateFailure?: boolean
  failureReason?: string
}

export interface CancelBookingPayload {
  reason: string
}

export interface NotificationDto {
  id: string
  eventId: string
  userId: string
  title: string
  message: string
  type: string
  referenceId?: string
  bookingReference?: string
  read: boolean
  createdAt: string
}
