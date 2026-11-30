import { configureStore, combineReducers } from '@reduxjs/toolkit'
import { persistReducer, persistStore } from 'redux-persist'
import storage from 'redux-persist/lib/storage'

import { userReducer } from './reducer/user'
import { commonDataReducer } from './reducer/common'
import { bookingDraftReducer } from './reducer/bookingDraft'

const persistConfig = {
  key: 'root',
  storage,
  whitelist: ['commonDataReducer', 'bookingDraftReducer'],
}

const rootReducer = combineReducers({
  userReducer,
  commonDataReducer,
  bookingDraftReducer,
})

const persistedReducer = persistReducer(persistConfig, rootReducer)

export const store = configureStore({
  reducer: persistedReducer,
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: false,
    }),
})

export const persistor = persistStore(store)

export type RootState = ReturnType<typeof store.getState>
export type AppDispatch = typeof store.dispatch
