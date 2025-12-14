import React from "react";
import { Routes } from "src/typing/common";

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
    }
]

export const adminRoutes: Routes[] = [
    {
        path: '/dashboard',
        key: 'dashboard',
        isProtected: false,
        isAllowed: true,
    }
]

export const providerRoutes: Routes[] = [
    {
        path: '/dashboard',
        key: 'dashboard',
        isProtected: false,
        isAllowed: true,
    }
]

export const userRoutes: Routes[] = [
    {
        path: '/dashboard',
        key: 'dashboard',
        isProtected: false,
        isAllowed: true,
    }
]

export const blockedRoutes: Routes[] = [
    {
        path: '/blocked',
        key: 'blocked',
        isProtected: false,
        isAllowed: true,
    }
]

export const deletedRoutes: Routes[] = [
    {
        path: '/deleted',
        key: 'deleted',
        isProtected: false,
        isAllowed: true,
    }
]

export const getLazyLoadedComponent = (path: string) => {
    return React.lazy(() => import(path));
}

export const componentMapping: Record<string, React.FC> = {
    login: getLazyLoadedComponent('../pages/login'),
    logout: getLazyLoadedComponent('../pages/logout'),
    registration: getLazyLoadedComponent('../pages/registration'),
    dashboard: getLazyLoadedComponent('../pages/dashboard'),
    unauthorized: getLazyLoadedComponent('../pages/unauthorized'),
    notFound: getLazyLoadedComponent('../pages/notFound'),
    blocked: getLazyLoadedComponent('../pages/blocked'),
    deleted: getLazyLoadedComponent('../pages/deleted'),
    resetPassword: getLazyLoadedComponent('../pages/resetPassword'),
}
