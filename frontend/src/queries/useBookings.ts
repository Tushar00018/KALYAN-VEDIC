import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { bookingService } from 'src/services/bookingService'
import type {
  AvailabilityResponseDto,
  BookingResponseDto,
  BookingStatus,
  CancelBookingPayload,
  CreateBookingPayload,
  PagedResponseDto,
  VerifyPaymentPayload,
} from 'src/types/api'

export const useAvailability = (
  hallId: string | undefined,
  date: string | undefined,
  startTime?: string,
  endTime?: string
) => {
  return useQuery<AvailabilityResponseDto>({
    queryKey: ['hall-availability', hallId, date, startTime, endTime],
    queryFn: ({ signal }) =>
      bookingService.getAvailability(hallId!, date!, startTime, endTime, signal),
    enabled: Boolean(hallId && date),
    staleTime: 15 * 1000,
  })
}

export const useCreateBooking = () => {
  const queryClient = useQueryClient()
  return useMutation<
    BookingResponseDto,
    Error,
    { payload: CreateBookingPayload; idempotencyKey: string }
  >({
    mutationFn: ({ payload, idempotencyKey }) =>
      bookingService.createBooking(payload, idempotencyKey),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['hall-availability', created.hallId] })
      queryClient.invalidateQueries({ queryKey: ['my-bookings'] })
      queryClient.setQueryData(['booking-detail', created.id], created)
    },
  })
}

export const useVerifyPayment = () => {
  const queryClient = useQueryClient()
  return useMutation<BookingResponseDto, Error, VerifyPaymentPayload>({
    mutationFn: (payload) => bookingService.verifyPayment(payload),
    onSuccess: (updated) => {
      queryClient.setQueryData(['booking-detail', updated.id], updated)
      queryClient.invalidateQueries({ queryKey: ['my-bookings'] })
      queryClient.invalidateQueries({ queryKey: ['hall-availability', updated.hallId] })
      queryClient.invalidateQueries({ queryKey: ['notifications'] })
      queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })
}

export const useRetryPayment = () => {
  const queryClient = useQueryClient()
  return useMutation<
    BookingResponseDto,
    Error,
    { bookingId: string; idempotencyKey: string }
  >({
    mutationFn: ({ bookingId, idempotencyKey }) =>
      bookingService.retryPayment(bookingId, idempotencyKey),
    onSuccess: (updated) => {
      queryClient.setQueryData(['booking-detail', updated.id], updated)
      queryClient.invalidateQueries({ queryKey: ['my-bookings'] })
    },
  })
}

export const useMyBookings = (
  params: { status?: BookingStatus; page?: number; size?: number },
  enabled = true
) => {
  return useQuery<PagedResponseDto<BookingResponseDto>>({
    queryKey: ['my-bookings', params],
    queryFn: ({ signal }) => bookingService.getMyBookings(params, signal),
    enabled,
  })
}

export const useBookingById = (bookingId: string | undefined, enabled = true) => {
  return useQuery<BookingResponseDto>({
    queryKey: ['booking-detail', bookingId],
    queryFn: ({ signal }) => bookingService.getBookingById(bookingId!, signal),
    enabled: Boolean(bookingId) && enabled,
  })
}

export const useCancelBooking = () => {
  const queryClient = useQueryClient()
  return useMutation<
    BookingResponseDto,
    Error,
    { bookingId: string; payload: CancelBookingPayload }
  >({
    mutationFn: ({ bookingId, payload }) => bookingService.cancelBooking(bookingId, payload),
    onSuccess: (updated) => {
      queryClient.setQueryData(['booking-detail', updated.id], updated)
      queryClient.invalidateQueries({ queryKey: ['my-bookings'] })
      queryClient.invalidateQueries({ queryKey: ['hall-availability', updated.hallId] })
      queryClient.invalidateQueries({ queryKey: ['notifications'] })
      queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })
}

export const useAdminBookings = (page = 0, size = 20, enabled = true) => {
  return useQuery<PagedResponseDto<BookingResponseDto>>({
    queryKey: ['admin-bookings', page, size],
    queryFn: ({ signal }) => bookingService.getAllBookings(page, size, signal),
    enabled,
  })
}
