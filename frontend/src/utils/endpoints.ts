import { EndPoint } from 'src/typing/common'

export const apiEndPoints: Record<EndPoint, string> = {
  login: '/authService/session/login',
  user: '/authService/session/user',
  logout: '/authService/session/logout',
  register: '/authService/session/register',
  resetPassword: '/authService/session/reset-password',
  services: '/serviceMgmt/service',
  serviceSearch: '/serviceMgmt/service/search',
  audit: '/serviceMgmt/service/audit',
  recentViewed: '/serviceMgmt/service/recent-viewed',
}
