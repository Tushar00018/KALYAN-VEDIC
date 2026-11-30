import { createSlice, PayloadAction } from '@reduxjs/toolkit'
import { Routes, UserStatus, UserType } from 'src/typing/common'

export interface UserMetaData {
  id: string
  email: string
  mobile: string
  userName: string
  userType: UserType | null
  userStatus: UserStatus | null
  profile: string
}

export interface CommonData {
  routes: Routes[]
  theme: 'dark' | 'light'
  isLogged: boolean
  metaData: UserMetaData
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
    profile: '',
  },
}

const commonData = createSlice({
  name: 'commonData',
  initialState,
  reducers: {
    updateRoutes: (state, action: PayloadAction<{ value: Routes[] }>) => {
      state.routes = action.payload.value
    },
    updateCommonData: <K extends keyof CommonData>(
      state: CommonData,
      action: PayloadAction<{ key: K; value: CommonData[K] }>
    ) => {
      state[action.payload.key] = action.payload.value
    },
    updateToInitialState: (state) => ({
      ...initialState,
      theme: state.theme,
    }),
  },
})

export const { updateRoutes, updateCommonData, updateToInitialState } = commonData.actions
export const commonDataReducer = commonData.reducer
