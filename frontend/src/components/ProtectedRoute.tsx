import React from 'react'
import { useSelector } from 'react-redux'
import { Navigate, useLocation } from 'react-router-dom'
import type { RootState } from 'src/store/store'
import type { UserType } from 'src/types/api'

interface ProtectedRouteProps {
  children: React.ReactNode
  allowedRoles?: UserType[]
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ children, allowedRoles }) => {
  const location = useLocation()
  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged)
  const userType = useSelector((state: RootState) => state.commonDataReducer.metaData.userType)
  const userStatus = useSelector((state: RootState) => state.commonDataReducer.metaData.userStatus)

  if (!isLoggedIn) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />
  }

  if (userStatus === 'BLOCKED') {
    return <Navigate to="/blocked" replace />
  }
  if (userStatus === 'DELETED') {
    return <Navigate to="/deleted" replace />
  }

  if (allowedRoles && allowedRoles.length > 0 && (!userType || !allowedRoles.includes(userType))) {
    return <Navigate to="/unauthorized" replace />
  }

  return <>{children}</>
}
