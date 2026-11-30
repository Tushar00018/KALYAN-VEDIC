import { createSlice, PayloadAction } from '@reduxjs/toolkit'
import type { EventType, ServiceDto } from 'src/types/api'

export interface DraftAddonItem {
  serviceId: string
  serviceName: string
  serviceType: string
  unitPrice: number
  quantity: number
  imageUrl?: string
}

export interface BookingDraftState {
  hall: ServiceDto | null
  eventDate: string
  startTime: string
  endTime: string
  eventType: EventType
  guestCount: number
  addons: DraftAddonItem[]
  idempotencyKey: string
  activeBookingId: string | null
}

const createIdempotencyKey = (): string => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `kv-idem-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

const initialState: BookingDraftState = {
  hall: null,
  eventDate: '',
  startTime: '10:00',
  endTime: '14:00',
  eventType: 'ENGAGEMENT',
  guestCount: 100,
  addons: [],
  idempotencyKey: createIdempotencyKey(),
  activeBookingId: null,
}

const bookingDraftSlice = createSlice({
  name: 'bookingDraft',
  initialState,
  reducers: {
    setHallSelection: (
      state,
      action: PayloadAction<{
        hall: ServiceDto
        eventDate: string
        startTime: string
        endTime: string
        guestCount?: number
        eventType?: EventType
      }>
    ) => {
      state.hall = action.payload.hall
      state.eventDate = action.payload.eventDate
      state.startTime = action.payload.startTime
      state.endTime = action.payload.endTime
      if (action.payload.guestCount !== undefined) {
        state.guestCount = action.payload.guestCount
      }
      if (action.payload.eventType) {
        state.eventType = action.payload.eventType
      }
      state.idempotencyKey = createIdempotencyKey()
      state.activeBookingId = null
    },
    setDraftSchedule: (
      state,
      action: PayloadAction<{
        eventDate?: string
        startTime?: string
        endTime?: string
        eventType?: EventType
        guestCount?: number
      }>
    ) => {
      if (action.payload.eventDate !== undefined) state.eventDate = action.payload.eventDate
      if (action.payload.startTime !== undefined) state.startTime = action.payload.startTime
      if (action.payload.endTime !== undefined) state.endTime = action.payload.endTime
      if (action.payload.eventType !== undefined) state.eventType = action.payload.eventType
      if (action.payload.guestCount !== undefined) state.guestCount = action.payload.guestCount
      state.idempotencyKey = createIdempotencyKey()
      state.activeBookingId = null
    },
    addAddonToDraft: (state, action: PayloadAction<DraftAddonItem>) => {
      const existing = state.addons.find((item) => item.serviceId === action.payload.serviceId)
      if (existing) {
        existing.quantity = Math.min(100, existing.quantity + action.payload.quantity)
      } else {
        state.addons.push(action.payload)
      }
      state.idempotencyKey = createIdempotencyKey()
    },
    updateAddonQuantity: (
      state,
      action: PayloadAction<{ serviceId: string; quantity: number }>
    ) => {
      if (action.payload.quantity <= 0) {
        state.addons = state.addons.filter((i) => i.serviceId !== action.payload.serviceId)
      } else {
        const target = state.addons.find((i) => i.serviceId === action.payload.serviceId)
        if (target) {
          target.quantity = Math.min(100, action.payload.quantity)
        }
      }
      state.idempotencyKey = createIdempotencyKey()
    },
    removeAddonFromDraft: (state, action: PayloadAction<string>) => {
      state.addons = state.addons.filter((item) => item.serviceId !== action.payload)
      state.idempotencyKey = createIdempotencyKey()
    },
    setActiveBookingId: (state, action: PayloadAction<string | null>) => {
      state.activeBookingId = action.payload
    },
    regenerateIdempotencyKey: (state) => {
      state.idempotencyKey = createIdempotencyKey()
    },
    clearBookingDraft: () => ({
      ...initialState,
      idempotencyKey: createIdempotencyKey(),
    }),
  },
})

export const {
  setHallSelection,
  setDraftSchedule,
  addAddonToDraft,
  updateAddonQuantity,
  removeAddonFromDraft,
  setActiveBookingId,
  regenerateIdempotencyKey,
  clearBookingDraft,
} = bookingDraftSlice.actions

export const bookingDraftReducer = bookingDraftSlice.reducer
