import { useSelector } from "react-redux";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { RootState } from "./store/store";
import { Suspense, useEffect } from "react";
import { authenticationRoutes, componentMapping, openRoutes } from "./routes";
import "@styles/main.scss";
import ModeSwitch from "@components/switch";
import Unauthorized from "@pages/unauthorized";
import { RouteKey } from "./typing/common";
import MainLayout from "./layouts/MainLayout";

const App: React.FC = () => {
  const appRoutes = useSelector((state: RootState) => state.commonDataReducer.routes);
  const theme = useSelector((state: RootState) => state.commonDataReducer.theme);
  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged);

  useEffect(() => {
    document.body.className = theme;
  }, [theme]);

  const getRoute = (routeKey: RouteKey, path: string, isAllowed: boolean, isProtected: boolean) => {
    const Component = componentMapping[routeKey];
    return (
      <Route
        key={routeKey}
        path={path}
        element={
          !isAllowed ? (
            <Unauthorized />
          )
            : isProtected ? (
              <Navigate to="/unauthorized" replace />
            ) 
            : (
              <Suspense fallback={<div>Loading...</div>}>
                {Component && <Component />}
              </Suspense>
            )
        }
      />
    );
  };

  return (
    <div className={theme}>
      <BrowserRouter>
        <Routes>
          <Route path='/' element={<Navigate to={'/login'} replace />} />
          {authenticationRoutes.map(({ key, path, isAllowed, isProtected }) => (
            getRoute(key, path, isAllowed, isProtected)
          ))}
          <Route element={isLoggedIn && <MainLayout />}>
            {openRoutes.map(({ key, path, isAllowed, isProtected }) => (
              getRoute(key, path, isAllowed, isProtected)
            ))}
            {appRoutes.map(({ key, path, isProtected, isAllowed }) => (
              getRoute(key, path, isAllowed, isProtected)
            ))}
            <Route path='*' element={<Navigate to={'/404'} replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
      <ModeSwitch />
    </div>
  )
}

export default App
