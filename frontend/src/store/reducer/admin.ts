import { createSlice, PayloadAction } from "@reduxjs/toolkit";

export interface AdminState {
    userName: string,
    isAdmin: boolean
}

const initialState: AdminState = {
    userName: 'Virat Kohli',
    isAdmin: true
}

const admin = createSlice({
    name: 'admin',
    initialState,
    reducers: {
        updateAdminDetails: <K extends keyof AdminState>(
            state: AdminState,
            action: PayloadAction<{ key: K; value: AdminState[K] }>
        ) => {
            state[action.payload.key] = action.payload.value;
        }
    }
})

export const { updateAdminDetails } = admin.actions;
export const adminReducer = admin.reducer;