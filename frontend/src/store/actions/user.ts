import { updateUserDetails, UserStore } from "../reducer/user"

export const updateUserData = <K extends keyof UserStore>(key: K, value: UserStore[K]) => {
    return updateUserDetails({
        key,
        value
    })
};