import { configureStore } from "@reduxjs/toolkit";
import { userReducer } from './reducer/user';
import { adminReducer } from './reducer/admin';
import { providerReducer } from "./reducer/provider";

export const store = configureStore({
    reducer: {
        userReducer,
        adminReducer,
        providerReducer
    }
})

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;