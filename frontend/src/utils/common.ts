import { BiSolidDashboard } from "react-icons/bi";
import type { IconType } from "react-icons";

export const errorMessages = {
    REQUIRED: 'This field is required',
};

export const constructInvalidMsg = (label: string) => {
    return `Invalid ${label}`;
};

export type SidebarItem = {
    key: string;
    path: string;
    label: string;
    icon: IconType;
};

export const sideBars: SidebarItem[] = [
    {
        key: 'dashboard',
        path: '/dashboard',
        label: 'Dashboard',
        icon: BiSolidDashboard,
    },
];
