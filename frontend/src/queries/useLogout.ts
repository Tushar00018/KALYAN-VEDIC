import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { authService } from 'src/services/authService'
import type { PagedResponseDto, UserDto } from 'src/types/api'

export const useLogout = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => authService.logout(),
    onSettled: () => {
      queryClient.clear()
    },
  })
}

export const useAdminUsers = (page = 0, size = 20, enabled = true) => {
  return useQuery<PagedResponseDto<UserDto>>({
    queryKey: ['admin-users', page, size],
    queryFn: ({ signal }) => authService.listUsers(page, size, signal),
    enabled,
  })
}
