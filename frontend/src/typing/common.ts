import { componentMapping } from "src/routes";

export interface Routes {
    path: string,
    key: RouteKey,
    isProtected: boolean,
    isAllowed: boolean
}

export type RouteKey = keyof typeof componentMapping;
export type FieldType = 'text' | 'number' | 'select' | 'search';
export type EndPoint = 'login' | 'logout' | 'register' | 'resetPassword' | 'user' | 'services' | 'serviceSearch' | 'audit' | 'recentViewed';
export type UserType = 'PROVIDER' | 'USER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'BLOCKED' | 'DELETED';

export interface FormData {
    key: string;
    value: string;
    isRequired: boolean;
    label: string;
    error: string;
    type: FieldType;
    options?: string[];
    maxLength?: number;
    showLabel?: boolean;
}