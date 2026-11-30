import { useMutation } from '@tanstack/react-query'
import { authService } from 'src/services/authService'
import type { ApiResponseDto, LoginPayload, UserDto } from 'src/types/api'

export type { LoginPayload }
export type LoginResponse = ApiResponseDto<UserDto>

export const useLogin = () => {
  return useMutation<LoginResponse, Error, LoginPayload>({
    mutationFn: (payload) => authService.login(payload),
  })
}
