import { lazy } from 'react'
import type { Routes } from 'src/typing/common'

export const openRoutes: Routes[] = [
  { path: '/', key: 'landing', isProtected: false, isAllowed: true },
  { path: '/venues', key: 'venues', isProtected: false, isAllowed: true },
  { path: '/services', key: 'services', isProtected: false, isAllowed: true },
  { path: '/service/:id', key: 'servicesView', isProtected: false, isAllowed: true },
  { path: '/venues/:id', key: 'servicesView', isProtected: false, isAllowed: true },
  { path: '/faq', key: 'faq', isProtected: false, isAllowed: true },
  { path: '/contact', key: 'contact', isProtected: false, isAllowed: true },
  { path: '/login', key: 'login', isProtected: false, isAllowed: true },
  { path: '/registration', key: 'registration', isProtected: false, isAllowed: true },
  { path: '/logout', key: 'logout', isProtected: false, isAllowed: true },
  { path: '/unauthorized', key: 'unauthorized', isProtected: false, isAllowed: true },
  { path: '/404', key: 'notFound', isProtected: false, isAllowed: true },
  { path: '/reset-password', key: 'resetPassword', isProtected: false, isAllowed: true },
  { path: '/unavaliable', key: 'serviceUnavaliable', isProtected: false, isAllowed: true },
]

export const protectedAppRoutes: Routes[] = [
  { path: '/dashboard', key: 'dashboard', isProtected: true, isAllowed: true },
  { path: '/checkout', key: 'checkout', isProtected: true, isAllowed: true },
  { path: '/bookings', key: 'bookings', isProtected: true, isAllowed: true },
  { path: '/bookings/:id', key: 'bookingDetail', isProtected: true, isAllowed: true },
  { path: '/profile', key: 'profile', isProtected: true, isAllowed: true },
  { path: '/notifications', key: 'notifications', isProtected: true, isAllowed: true },
  {
    path: '/provider/dashboard',
    key: 'providerDashboard',
    isProtected: true,
    isAllowed: true,
    allowedRoles: ['PROVIDER', 'ADMIN'],
  },
  {
    path: '/admin/dashboard',
    key: 'adminDashboard',
    isProtected: true,
    isAllowed: true,
    allowedRoles: ['ADMIN'],
  },
]

export const adminRoutes: Routes[] = protectedAppRoutes.filter(
  (r) => !r.allowedRoles || r.allowedRoles.includes('ADMIN')
)

export const providerRoutes: Routes[] = protectedAppRoutes.filter(
  (r) => !r.allowedRoles || r.allowedRoles.includes('PROVIDER')
)

export const userRoutes: Routes[] = protectedAppRoutes.filter(
  (r) => !r.allowedRoles || r.allowedRoles.includes('USER')
)

export const blockedRoutes: Routes[] = [
  { path: '/blocked', key: 'blocked', isProtected: false, isAllowed: true },
]

export const deletedRoutes: Routes[] = [
  { path: '/deleted', key: 'deleted', isProtected: false, isAllowed: true },
]

export const componentMapping = {
  landing: lazy(() => import('../pages/landing/index')),
  venues: lazy(() => import('../pages/venues/index')),
  login: lazy(() => import('../pages/login/index')),
  logout: lazy(() => import('../pages/logout/index')),
  registration: lazy(() => import('../pages/registration/index')),
  dashboard: lazy(() => import('../pages/dashboard/index')),
  providerDashboard: lazy(() => import('../pages/provider/index')),
  adminDashboard: lazy(() => import('../pages/admin/index')),
  checkout: lazy(() => import('../pages/checkout/index')),
  bookings: lazy(() => import('../pages/bookings/index')),
  bookingDetail: lazy(() => import('../pages/bookings/detail')),
  profile: lazy(() => import('../pages/profile/index')),
  notifications: lazy(() => import('../pages/notifications/index')),
  faq: lazy(() => import('../pages/info/FaqPage')),
  contact: lazy(() => import('../pages/info/ContactPage')),
  unauthorized: lazy(() => import('../pages/unauthorized/index')),
  notFound: lazy(() => import('../pages/notFound/index')),
  blocked: lazy(() => import('../pages/blocked/index')),
  deleted: lazy(() => import('../pages/deleted/index')),
  resetPassword: lazy(() => import('../pages/resetPassword/index')),
  services: lazy(() => import('../pages/services/index')),
  serviceUnavaliable: lazy(() => import('../pages/unavailable/index')),
  servicesView: lazy(() => import('../pages/services/view')),
}
