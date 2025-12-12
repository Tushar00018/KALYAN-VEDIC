interface Routes {
    path: string,
    key: string,
    isProtected: boolean,
    isAllowed: boolean
}

type EndPoint = 'login' | 'logout';