import { AdminState, updateAdminDetails } from "../reducer/admin"

export const updateAdminData = <K extends keyof AdminState>(key: K, value: AdminState[K]) => {
    return updateAdminDetails({
        key,
        value
    });
}