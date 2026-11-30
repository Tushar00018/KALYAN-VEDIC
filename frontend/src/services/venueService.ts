import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'
import type {
  ApiResponseDto,
  CreateServicePayload,
  PagedResponseDto,
  ReviewDto,
  ReviewPayload,
  ServiceDiscoveryParams,
  ServiceDto,
  ServiceResourceDto,
} from 'src/types/api'
import type { AuditPayload } from 'src/typing/payload'

export const venueService = {
  async discoverServices(
    params: ServiceDiscoveryParams,
    signal?: AbortSignal
  ): Promise<PagedResponseDto<ServiceDto>> {
    const cleaned = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== undefined && value !== '')
    )
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<ServiceDto>>>(
      apiEndPoints.serviceDiscover,
      { params: cleaned, signal }
    )
    return res.data.data
  },

  async getAllServices(searchKey?: string, signal?: AbortSignal): Promise<ServiceDto[]> {
    const url = searchKey
      ? `${apiEndPoints.services}/${encodeURIComponent(searchKey)}`
      : apiEndPoints.services
    const res = await axiosInstance.get<ApiResponseDto<ServiceDto[]>>(url, { signal })
    return res.data.data
  },

  async getServiceById(id: string, signal?: AbortSignal): Promise<ServiceDto> {
    const res = await axiosInstance.get<ApiResponseDto<ServiceDto>>(
      `${apiEndPoints.serviceById}/${encodeURIComponent(id)}`,
      { signal }
    )
    return res.data.data
  },

  async searchAutocomplete(search: string, signal?: AbortSignal): Promise<string[]> {
    const res = await axiosInstance.get<ApiResponseDto<string[]>>(apiEndPoints.serviceSearch, {
      params: { search },
      signal,
    })
    return res.data.data
  },

  async createService(payload: CreateServicePayload): Promise<ServiceDto> {
    const res = await axiosInstance.post<ApiResponseDto<ServiceDto>>(apiEndPoints.services, payload)
    return res.data.data
  },

  async updateService(id: string, payload: CreateServicePayload): Promise<ServiceDto> {
    const res = await axiosInstance.put<ApiResponseDto<ServiceDto>>(
      `${apiEndPoints.services}/${encodeURIComponent(id)}`,
      payload
    )
    return res.data.data
  },

  async deleteService(id: string): Promise<void> {
    await axiosInstance.delete(`${apiEndPoints.services}/${encodeURIComponent(id)}`)
  },

  async uploadImages(files: File[]): Promise<ServiceResourceDto> {
    const formData = new FormData()
    files.forEach((file) => formData.append('files', file))
    const res = await axiosInstance.post<ApiResponseDto<ServiceResourceDto>>(
      apiEndPoints.serviceUpload,
      formData,
      {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 30000,
      }
    )
    return res.data.data
  },

  async getReviews(
    serviceId: string,
    page = 0,
    size = 10,
    signal?: AbortSignal
  ): Promise<PagedResponseDto<ReviewDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<ReviewDto>>>(
      `${apiEndPoints.services}/${encodeURIComponent(serviceId)}/reviews`,
      { params: { page, size }, signal }
    )
    return res.data.data
  },

  async addReview(serviceId: string, payload: ReviewPayload): Promise<ReviewDto> {
    const res = await axiosInstance.post<ApiResponseDto<ReviewDto>>(
      `${apiEndPoints.services}/${encodeURIComponent(serviceId)}/reviews`,
      payload
    )
    return res.data.data
  },

  async recordAudit(payload: AuditPayload): Promise<void> {
    await axiosInstance.post(apiEndPoints.audit, payload)
  },

  async getRecentViewed(userId?: string, signal?: AbortSignal): Promise<ServiceDto[]> {
    const url = userId
      ? `${apiEndPoints.recentViewed}/${encodeURIComponent(userId)}`
      : apiEndPoints.recentViewed
    const res = await axiosInstance.get<ApiResponseDto<ServiceDto[]>>(url, { signal })
    return res.data.data
  },

  async syncElasticIndex(): Promise<void> {
    await axiosInstance.get(apiEndPoints.loadElastic)
  },
}
