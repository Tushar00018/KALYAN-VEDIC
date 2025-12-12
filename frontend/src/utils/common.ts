const getLazyLoadedComponent = (path: string) => {
    return React.lazy(() => import(path));
}