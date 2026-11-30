import axios, { AxiosError, AxiosRequestConfig } from 'axios'
import { ApiResponseDto } from 'src/types/api'

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors?: Record<string, string>
  readonly retryAfterSeconds?: number

  constructor(
    message: string,
    status: number,
    code: string,
    fieldErrors?: Record<string, string>,
    retryAfterSeconds?: number
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
    this.retryAfterSeconds = retryAfterSeconds
  }
}

export const axiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:9090',
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true,
})

let unauthorizedHandler: (() => void) | null = null

export const registerUnauthorizedHandler = (handler: () => void): void => {
  unauthorizedHandler = handler
}

const generateCorrelationId = (): string => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `kv-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

axiosInstance.interceptors.request.use((config) => {
  if (!config.headers['X-Correlation-Id']) {
    config.headers['X-Correlation-Id'] = generateCorrelationId()
  }
  return config
})

export const normalizeAxiosError = (error: unknown): ApiError => {
  if (error instanceof ApiError) {
    return error
  }
  if (axios.isCancel(error)) {
    return new ApiError('Request was cancelled', 0, 'REQUEST_CANCELLED')
  }
  const axiosErr = error as AxiosError<ApiResponseDto<unknown>>
  if (!axiosErr.response) {
    const msg =
      axiosErr.code === 'ECONNABORTED'
        ? 'Request timed out. Please check your connection and retry.'
        : 'Unable to reach server. Please verify your network connection.'
    return new ApiError(msg, 0, axiosErr.code || 'ERR_NETWORK')
  }

  const status = axiosErr.response.status
  const errorPayload = axiosErr.response.data?.error
  const retryAfterRaw = axiosErr.response.headers?.['retry-after']
  const retryAfter = retryAfterRaw ? Number(retryAfterRaw) : undefined

  const defaultMessages: Record<number, string> = {
    401: 'Your session has expired. Please sign in again.',
    403: 'You do not have permission to perform this action.',
    404: 'Requested resource could not be found.',
    409: 'This action conflicts with an existing reservation or record.',
    422: 'Submitted data could not be processed.',
    429: 'Too many requests. Please wait a moment and try again.',
    500: 'An unexpected server error occurred. Please try again shortly.',
    503: 'Service is temporarily unavailable. Please try again shortly.',
  }

  const message =
    errorPayload?.message ||
    defaultMessages[status] ||
    axiosErr.message ||
    'Request failed'

  const code = errorPayload?.code || `HTTP_${status}`
  return new ApiError(message, status, code, errorPayload?.failedValidations, retryAfter)
}

axiosInstance.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    const normalized = normalizeAxiosError(error)
    if (normalized.status === 401 && unauthorizedHandler) {
      unauthorizedHandler()
    }
    return Promise.reject(normalized)
  }
)

export const getErrorMessage = (error: unknown, fallback = 'Something went wrong'): string => {
  if (error instanceof ApiError) {
    return error.message
  }
  if (error instanceof Error && error.message) {
    return error.message
  }
  return fallback
}

export const requestWithRetry = async <T>(
  config: AxiosRequestConfig,
  maxRetries = 1
): Promise<T> => {
  for (let attempt = 0; attempt <= maxRetries; attempt += 1) {
    try {
      const response = await axiosInstance.request<ApiResponseDto<T>>(config)
      return response.data.data
    } catch (err) {
      const apiErr = normalizeAxiosError(err)
      const isRetryable = apiErr.status === 0 || apiErr.status === 503 || apiErr.status === 502
      if (!isRetryable || attempt >= maxRetries || apiErr.code === 'REQUEST_CANCELLED') {
        throw apiErr
      }
      await new Promise((resolve) => setTimeout(resolve, 400 * (attempt + 1)))
    }
  }
  throw {
    status: 0,
    code: 'REQUEST_FAILED',
    message: 'Request failed after retries',
  } as ApiError
}
