import { createSlice, PayloadAction } from "@reduxjs/toolkit";
import { Routes, UserStatus, UserType } from "src/typing/common";

export interface CommonData {
    routes: Routes[],
    theme: 'dark' | 'light',
    isLogged: boolean,
    userType: UserType | null,
    userStatus: UserStatus | null,
}

const initialState: CommonData = {
    routes: [],
    theme: 'dark',
    isLogged: false,
    userType: null,
    userStatus: null,
}

const commonData = createSlice({
    name: 'commonData',
    initialState,
    reducers: {
        updateRoutes: (state, action) => {
            state.routes = action.payload.value;
        },
        updateCommonData: <K extends keyof CommonData>(
            state: CommonData,
            action: PayloadAction<{ key: K, value: CommonData[K] }>
        ) => {
            state[action.payload.key] = action.payload.value;
        },
        updateToInitialState: () => initialState,
    }
})

export const { updateRoutes, updateCommonData, updateToInitialState } = commonData.actions;
export const commonDataReducer = commonData.reducer; 