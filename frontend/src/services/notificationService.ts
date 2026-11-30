import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'
import type { ApiResponseDto, NotificationDto, PagedResponseDto } from 'src/types/api'

export const notificationService = {
  async getNotifications(
    page = 0,
    size = 15,
    signal?: AbortSignal
  ): Promise<PagedResponseDto<NotificationDto>> {
    const res = await axiosInstance.get<ApiResponseDto<PagedResponseDto<NotificationDto>>>(
      apiEndPoints.notifications,
      { params: { page, size }, signal }
    )
    return res.data.data
  },

  async getUnreadCount(signal?: AbortSignal): Promise<number> {
    const res = await axiosInstance.get<ApiResponseDto<{ unreadCount: number }>>(
      apiEndPoints.notificationsUnreadCount,
      { signal }
    )
    return res.data.data.unreadCount
  },

  async markAsRead(notificationId: string): Promise<NotificationDto> {
    const res = await axiosInstance.patch<ApiResponseDto<NotificationDto>>(
      `${apiEndPoints.notifications}/${encodeURIComponent(notificationId)}/read`
    )
    return res.data.data
  },

  async markAllAsRead(): Promise<number> {
    const res = await axiosInstance.patch<ApiResponseDto<{ updatedCount: number }>>(
      apiEndPoints.notificationsReadAll
    )
    return res.data.data.updatedCount
  },
}
