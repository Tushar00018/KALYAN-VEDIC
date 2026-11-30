import type { componentMapping } from 'src/routes'
import type { UserStatus, UserType } from 'src/types/api'

export type { UserStatus, UserType }

export interface Routes {
  path: string
  key: RouteKey
  isProtected: boolean
  isAllowed: boolean
  allowedRoles?: UserType[]
}

export type RouteKey = keyof typeof componentMapping
export type FieldType = 'text' | 'password' | 'email' | 'number' | 'select' | 'textarea' | 'search'
export type EndPoint =
  | 'login'
  | 'logout'
  | 'register'
  | 'resetPassword'
  | 'changePassword'
  | 'me'
  | 'user'
  | 'adminUserStatus'
  | 'services'
  | 'serviceDiscover'
  | 'serviceById'
  | 'serviceSearch'
  | 'serviceUpload'
  | 'loadElastic'
  | 'audit'
  | 'recentViewed'
  | 'availability'
  | 'availabilityCheck'
  | 'bookings'
  | 'myBookings'
  | 'adminBookings'
  | 'paymentsVerify'
  | 'paymentsRetry'
  | 'notifications'
  | 'notificationsUnreadCount'
  | 'notificationsReadAll'

export interface FormData {
  key: string
  value: string
  isRequired: boolean
  label: string
  error: string
  type: FieldType
  options?: string[]
  maxLength?: number
  showLabel?: boolean
  placeholder?: string
}
