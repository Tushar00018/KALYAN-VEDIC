import { EndPoint } from "src/typing/common";

export const apiEndPoints: Record<EndPoint, string> = {
    login: '/authService/auth/login',
    user: '/authService/auth/user',
    logout: '/authService/auth/logout',
    register: '/authService/auth/register',
    resetPassword: '/authService/auth/reset-password',
}