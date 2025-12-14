import { createSlice, PayloadAction } from "@reduxjs/toolkit";

export interface UserStore {
    userName: string,
    userType: string
}

const initialState: UserStore = {
    userName: '',
    userType: ''
}

const user = createSlice({
    name: 'user',
    initialState,
    reducers: {
        updateUserDetails: <K extends keyof UserStore>(
            state: UserStore,
            action: PayloadAction<{ key: K, value: UserStore[K] }>) => {
            state[action.payload.key] = action.payload.value;
        }
    }
})

export const { updateUserDetails } = user.actions;
export const userReducer = user.reducer;