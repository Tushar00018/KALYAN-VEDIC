import { createSlice, PayloadAction } from "@reduxjs/toolkit";

export interface ProviderStore {
    userName: string,
    isProvider: boolean
}

const initialState: ProviderStore = {
    userName: 'AB Devillers',
    isProvider: true
}

const provider = createSlice({
    name: 'provider',
    initialState,
    reducers: {
        updateProviderDetails: <K extends keyof ProviderStore>(
            state: ProviderStore,
            action: PayloadAction<{ key: K, value: ProviderStore[K] }>
        ) => {
            state[action.payload.key] = action.payload.value;
        }
    }
})

export const { updateProviderDetails } = provider.actions;
export const providerReducer = provider.reducer;