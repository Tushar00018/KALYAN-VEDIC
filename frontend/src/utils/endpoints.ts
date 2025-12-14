import { EndPoint } from "src/typing/common";

export const apiEndPoints: Record<EndPoint, string> = {
    login: '/auth/login',
    logout: '/auth/logout',
    register: '/auth/register',
}