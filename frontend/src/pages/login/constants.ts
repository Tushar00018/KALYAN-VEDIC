import { adminRoutes, blockedRoutes, deletedRoutes, providerRoutes, userRoutes } from "src/routes";
import { FormData } from "src/typing/common";

export type LoginKey = 'email' | 'password';

export const data: Record<LoginKey, FormData> = {
    email: {
        key: "email",
        value: "ganesh@kalyanvedic.com",
        label: "Email",
        isRequired: true,
        error: "",
        type: "text"
    },
    password: {
        key: "password",
        value: "Ganesh@1234",
        label: "Password",
        isRequired: true,
        error: "",
        type: "text"
    }
};

export const routeMapping = {
    USER: userRoutes,
    ADMIN: adminRoutes,
    PROVIDER: providerRoutes
}

export const navigationRoute = {
    BLOCKED: '/blocked',
    DELETED: '/deleted',
    ACTIVE: {
        USER: '/dashboard',
        ADMIN: '/admin/dashboard',
        PROVIDER: '/provider/dashboard',
    }
}