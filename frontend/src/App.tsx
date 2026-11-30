import { Suspense, useEffect } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import '@styles/main.scss'
import ModeSwitch from '@components/switch'
import { ProtectedRoute } from '@components/ProtectedRoute'
import { CardsSkeleton } from '@components/feedback/FeedbackStates'
import MainLayout from './layouts/MainLayout'
import { componentMapping, openRoutes, protectedAppRoutes } from './routes'
import { updateToInitialState } from './store/reducer/common'
import type { RootState } from './store/store'
import type { Routes as AppRouteConfig } from './typing/common'
import { registerUnauthorizedHandler } from '@utils/ApiClient'

const App: React.FC = () => {
  const dispatch = useDispatch()
  const theme = useSelector((state: RootState) => state.commonDataReducer.theme)

  useEffect(() => {
    document.body.className = theme
  }, [theme])

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      dispatch(updateToInitialState())
    })
  }, [dispatch])

  const renderRoute = (route: AppRouteConfig) => {
    const Component = componentMapping[route.key]
    const pageElement = (
      <Suspense
        fallback={
          <div className="kv-container" style={{ padding: '40px 20px' }}>
            <CardsSkeleton count={3} />
          </div>
        }
      >
        <Component />
      </Suspense>
    )

    return (
      <Route
        key={`${route.key}-${route.path}`}
        path={route.path}
        element={
          route.isProtected ? (
            <ProtectedRoute allowedRoles={route.allowedRoles}>{pageElement}</ProtectedRoute>
          ) : (
            pageElement
          )
        }
      />
    )
  }

  return (
    <div className={theme}>
      <BrowserRouter>
        <Routes>
          <Route element={<MainLayout />}>
            {openRoutes.map(renderRoute)}
            {protectedAppRoutes.map(renderRoute)}
            <Route path="/blocked" element={renderRoute({ path: '/blocked', key: 'blocked', isProtected: false, isAllowed: true })} />
            <Route path="/deleted" element={renderRoute({ path: '/deleted', key: 'deleted', isProtected: false, isAllowed: true })} />
            <Route path="*" element={<Navigate to="/404" replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
      <ModeSwitch />
    </div>
  )
}

export default App
