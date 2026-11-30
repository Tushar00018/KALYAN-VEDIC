import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'
import type {
  ApiResponseDto,
  AvailabilityResponseDto,
  BookingResponseDto,
  BookingStatus,
  CancelBookingPayload,
  CreateBookingPayload,
  PagedResponseDto,
  VerifyPaymentPayload,
} from 'src/types/api'

export const bookingService = {
  async getAvailability(
    hallId: string,
    date: string,
    startTime?: string,
    endTime?: string,
    signal?: AbortSignal
  ): Promise<AvailabilityResponseDto> {
    const res = await axiosInstance.get<ApiResponseDto<AvailabilityResponseDto>>(
      `${apiEndPoints.availability}/${encodeURIComponent(hallId)}`,
      { params: { date, startTime, endTime }, signal }
    )
    return res.data.data
  },

  async checkSlotAvailability(
    hallId: string,
    eventDate: string,
    startTime: string,
    endTime: string
  ): Promise<AvailabilityResponseDto> {
    const res = await axiosInstance.post<ApiResponseDto<AvailabilityResponseDto>>(
      apiEndPoints.availabilityCheck,
      { hallId, eventDate, startTime, endTime }
    )
    return res.data.data
  },

  async createBooking(
    payload: CreateBookingPayload,
    idempotencyKey: string
  ): Promise<BookingResponseDto> {
    const res = await axiosInstance.post<ApiResponseDto<BookingResponseDto>>(
      apiEndPoints.bookings,
      payload,
      { headers: { 'Idempotency-Key': idempotencyKey } }
    )
    return res.data.data
  },

  async verifyPayment(payload: VerifyPaymentPayload): Promise<BookingResponseDto> {
    const res = await axiosInstance.post<ApiResponseDto<BookingResponseDto>>(
      apiEndPoints.paymentsVerify,
      payload
    )
    return res.data.data
  },

  async retryPayment(bookingId: string, idempotencyKey: string): Promise<BookingResponseDto> {
    const res = await axiosInstance.post<ApiResponseDto<BookingResponseDto>>(
      `${apiEndPoints.paymentsRetry}/${encodeURIComponent(bookingId)}/retry`,
      {},
      { headers: { 'Idempotency-Key': idempotencyKey } }
    )
    return res.data.data
  },

  async getMyBookings(
    params: { status?: BookingStatus; page?: number; size?: number },
    signal?: AbortSignal
  ): Promise<PagedResponseDto<BookingResponseDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<BookingResponseDto>>>(
      apiEndPoints.myBookings,
      { params, signal }
    )
    return res.data.data
  },

  async getBookingById(bookingId: string, signal?: AbortSignal): Promise<BookingResponseDto> {
    const res = await axiosInstance.get<ApiResponseDto<BookingResponseDto>>(
      `${apiEndPoints.bookings}/${encodeURIComponent(bookingId)}`,
      { signal }
    )
    return res.data.data
  },

  async cancelBooking(
    bookingId: string,
    payload: CancelBookingPayload
  ): Promise<BookingResponseDto> {
    const res = await axiosInstance.post<ApiResponseDto<BookingResponseDto>>(
      `${apiEndPoints.bookings}/${encodeURIComponent(bookingId)}/cancel`,
      payload
    )
    return res.data.data
  },

  async getHallBookings(
    hallId: string,
    page = 0,
    size = 10,
    signal?: AbortSignal
  ): Promise<PagedResponseDto<BookingResponseDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<BookingResponseDto>>>(
      `${apiEndPoints.bookings}/hall/${encodeURIComponent(hallId)}`,
      { params: { page, size }, signal }
    )
    return res.data.data
  },

  async getAllBookings(
    page = 0,
    size = 20,
    signal?: AbortSignal
  ): Promise<PagedResponseDto<BookingResponseDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<BookingResponseDto>>>(
      apiEndPoints.adminBookings,
      { params: { page, size }, signal }
    )
    return res.data.data
  },
}
