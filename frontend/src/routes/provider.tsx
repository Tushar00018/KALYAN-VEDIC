export const providerRoutes: Routes[] = [
    {
        path: '/',
        key: 'login',
        isProtected: false,
        isAllowed: true,
    },
    {
        path: '/',
        key: 'login',
        isProtected: false,
        isAllowed: true,
    }
]

export const componentMapping: Record<string, React.FC> = {
    login: getLazyLoadedComponent('@pages/login'),
}