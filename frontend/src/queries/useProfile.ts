import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { authService } from 'src/services/authService'
import type {
  ChangePasswordPayload,
  ResetPasswordPayload,
  UpdateProfilePayload,
  UserDto,
  UserStatus,
} from 'src/types/api'

export const useProfile = (enabled = true) => {
  return useQuery<UserDto>({
    queryKey: ['auth-me'],
    queryFn: ({ signal }) => authService.getMe(signal),
    enabled,
    staleTime: 5 * 60 * 1000,
  })
}

export const useUpdateProfile = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (payload: UpdateProfilePayload) => authService.updateMe(payload),
    onSuccess: (updated) => {
      queryClient.setQueryData(['auth-me'], updated)
    },
  })
}

export const useChangePassword = () => {
  return useMutation({
    mutationFn: (payload: ChangePasswordPayload) => authService.changePassword(payload),
  })
}

export const useResetPassword = () => {
  return useMutation({
    mutationFn: (payload: ResetPasswordPayload) => authService.resetPassword(payload),
  })
}

export const useUpdateUserStatus = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ userId, status }: { userId: string; status: UserStatus }) =>
      authService.updateUserStatus(userId, status),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
    },
  })
}
