import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { notificationService } from 'src/services/notificationService'
import type { NotificationDto, PagedResponseDto } from 'src/types/api'

export const useNotifications = (page = 0, size = 15, enabled = true) => {
  return useQuery<PagedResponseDto<NotificationDto>>({
    queryKey: ['notifications', page, size],
    queryFn: ({ signal }) => notificationService.getNotifications(page, size, signal),
    enabled,
  })
}

export const useUnreadNotificationCount = (enabled = true) => {
  return useQuery<number>({
    queryKey: ['notifications-unread-count'],
    queryFn: ({ signal }) => notificationService.getUnreadCount(signal),
    enabled,
    refetchInterval: enabled ? 30 * 1000 : false,
  })
}

export const useMarkNotificationRead = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (notificationId: string) => notificationService.markAsRead(notificationId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] })
      queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })
}

export const useMarkAllNotificationsRead = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => notificationService.markAllAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] })
      queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })
}
