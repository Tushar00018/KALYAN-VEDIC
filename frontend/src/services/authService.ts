import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'
import type {
  ApiResponseDto,
  ChangePasswordPayload,
  LoginPayload,
  PagedResponseDto,
  RegisterPayload,
  ResetPasswordPayload,
  UpdateProfilePayload,
  UserDto,
  UserStatus,
} from 'src/types/api'

export const authService = {
  async login(payload: LoginPayload): Promise<ApiResponseDto<UserDto>> {
    const res = await axiosInstance.post<ApiResponseDto<UserDto>>(apiEndPoints.login, payload)
    return res.data
  },

  async register(payload: RegisterPayload): Promise<ApiResponseDto<UserDto>> {
    const res = await axiosInstance.post<ApiResponseDto<UserDto>>(apiEndPoints.register, payload)
    return res.data
  },

  async logout(): Promise<ApiResponseDto<void>> {
    const res = await axiosInstance.post<ApiResponseDto<void>>(apiEndPoints.logout, {})
    return res.data
  },

  async getMe(signal?: AbortSignal): Promise<UserDto> {
    const res = await axiosInstance.get<ApiResponseDto<UserDto>>(apiEndPoints.me, { signal })
    return res.data.data
  },

  async updateMe(payload: UpdateProfilePayload): Promise<UserDto> {
    const res = await axiosInstance.patch<ApiResponseDto<UserDto>>(apiEndPoints.me, payload)
    return res.data.data
  },

  async changePassword(payload: ChangePasswordPayload): Promise<ApiResponseDto<void>> {
    const res = await axiosInstance.patch<ApiResponseDto<void>>(apiEndPoints.changePassword, payload)
    return res.data
  },

  async resetPassword(payload: ResetPasswordPayload): Promise<ApiResponseDto<UserDto>> {
    const res = await axiosInstance.patch<ApiResponseDto<UserDto>>(apiEndPoints.resetPassword, payload)
    return res.data
  },

  async listUsers(page = 0, size = 20, signal?: AbortSignal): Promise<PagedResponseDto<UserDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<UserDto>>>(
      apiEndPoints.user,
      { params: { page, size }, signal }
    )
    return res.data.data
  },

  async updateUserStatus(userId: string, status: UserStatus): Promise<UserDto> {
    const res = await axiosInstance.patch<ApiResponseDto<UserDto>>(
      `${apiEndPoints.adminUserStatus}/${userId}/status`,
      { status }
    )
    return res.data.data
  },
}
