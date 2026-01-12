import React, { lazy } from 'react'
import { Routes } from 'src/typing/common'

export const openRoutes: Routes[] = [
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
  },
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
    key: 'dashboard',
    isProtected: false,
    isAllowed: true,
  },
]

export const providerRoutes: Routes[] = [
  {
    path: '/provider/dashboard',
    key: 'dashboard',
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

export const getLazyLoadedComponent = (path: string) => {
  return React.lazy(() => import(path))
}

export const componentMapping = {
  login: lazy(() => import('../pages/login/index')),
  logout: lazy(() => import('../pages/logout/index')),
  registration: lazy(() => import('../pages/registration/index')),
  dashboard: lazy(() => import('../pages/dashboard/index')),
  unauthorized: lazy(() => import('../pages/unauthorized/index')),
  notFound: lazy(() => import('../pages/notFound/index')),
  blocked: lazy(() => import('../pages/blocked/index')),
  deleted: lazy(() => import('../pages/deleted/index')),
  resetPassword: lazy(() => import('../pages/resetPassword/index')),
  services: lazy(() => import('../pages/services/index')),
  serviceUnavaliable: lazy(() => import('../pages/unavailable/index')),
  servicesView: lazy(() => import('../pages/services/view')),
}
