export interface Routes {
    path: string,
    key: string,
    isProtected: boolean,
    isAllowed: boolean
}

export type FieldType = 'text' | 'number' | 'select';
export type EndPoint = 'login' | 'logout' | 'register';
export type UserType = 'PROVIDER' | 'USER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'BLOCKED' | 'DELETED';

export interface FormData {
    key: string;
    value: string;
    isRequired: boolean;
    label: string;
    error: string;
    type: FieldType
    options?: string[],
    maxLength?: number
}