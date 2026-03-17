import React, { lazy } from 'react'
import { Routes } from 'src/typing/common'

export const authenticationRoutes: Routes[] = [
  {
    path: '/login',
    key: 'login',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/registration',
    key: 'registration',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/logout',
    key: 'logout',
    isProtected: false,
    isAllowed: true,
  }
]

export const openRoutes: Routes[] = [
  {
    path: '/unauthorized',
    key: 'unauthorized',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/404',
    key: 'notFound',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/reset-password',
    key: 'resetPassword',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/unavaliable',
    key: 'serviceUnavaliable',
    isProtected: false,
    isAllowed: true,
  },
]

export const adminRoutes: Routes[] = [
  {
    path: '/admin/dashboard',
    key: 'adminDashboard',
    isProtected: false,
    isAllowed: true,
  },
]

export const providerRoutes: Routes[] = [
  {
    path: '/provider/dashboard',
    key: 'providerDashboard',
    isProtected: false,
    isAllowed: true,
  },
]

export const userRoutes: Routes[] = [
  {
    path: '/dashboard',
    key: 'dashboard',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/services',
    key: 'services',
    isProtected: false,
    isAllowed: true,
  },
  {
    path: '/service/:id',
    key: 'servicesView',
    isProtected: false,
    isAllowed: true,
  },
]

export const blockedRoutes: Routes[] = [
  {
    path: '/blocked',
    key: 'blocked',
    isProtected: false,
    isAllowed: true,
  },
]

export const deletedRoutes: Routes[] = [
  {
    path: '/deleted',
    key: 'deleted',
    isProtected: false,
    isAllowed: true,
  },
]

export const componentMapping = {
  login: lazy(() => import('../pages/login/index')),
  logout: lazy(() => import('../pages/logout/index')),
  registration: lazy(() => import('../pages/registration/index')),
  dashboard: lazy(() => import('../pages/dashboard/user/index')),
  providerDashboard: lazy(() => import('../pages/dashboard/provider/index')),
  adminDashboard: lazy(() => import('../pages/dashboard/admin/index')),
  unauthorized: lazy(() => import('../pages/unauthorized/index')),
  notFound: lazy(() => import('../pages/notFound/index')),
  blocked: lazy(() => import('../pages/blocked/index')),
  deleted: lazy(() => import('../pages/deleted/index')),
  resetPassword: lazy(() => import('../pages/resetPassword/index')),
  services: lazy(() => import('../pages/services/index')),
  serviceUnavaliable: lazy(() => import('../pages/unavailable/index')),
  servicesView: lazy(() => import('../pages/services/view')),
}
