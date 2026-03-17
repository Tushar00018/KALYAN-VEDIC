import { createSlice, PayloadAction } from "@reduxjs/toolkit";
import { Routes, UserStatus, UserType } from "src/typing/common";

export interface BreadCrumb {
    key: string;
    title: string;
    path: string;
    state: any;
}

export interface CommonData {
    routes: Routes[],
    theme: 'dark' | 'light';
    isLogged: boolean;
    metaData: {
        id: string;
        email: string;
        mobile: string;
        userName: string;
        userType: UserType | null;
        userStatus: UserStatus | null;
        profile: string;
    },
    breadCrumb: BreadCrumb[];
}

const initialState: CommonData = {
    routes: [],
    theme: 'light',
    isLogged: false,
    metaData: {
        id: '',
        email: '',
        mobile: '',
        userName: '',
        userType: null,
        userStatus: null,
        profile: ''
    },
    breadCrumb: [],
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
        addBreadCrumb: (state, action) => {
            if (!Array.isArray(state.breadCrumb)) {
                state.breadCrumb = [];
            }
            if (Object.keys(action.payload).length > 0) {
                state.breadCrumb.push(action.payload);
            }
        },
        clearBreadCrum: (state) => {
            state.breadCrumb = [];
        },
        updateToInitialState: () => initialState,
    }
})

export const { updateRoutes, updateCommonData, addBreadCrumb, clearBreadCrum, updateToInitialState } = commonData.actions;
export const commonDataReducer = commonData.reducer; 