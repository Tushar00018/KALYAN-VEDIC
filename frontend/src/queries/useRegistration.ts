import { useMutation } from '@tanstack/react-query'
import { authService } from 'src/services/authService'
import type { ApiResponseDto, RegisterPayload, UserDto } from 'src/types/api'

export const useRegister = () => {
  return useMutation<ApiResponseDto<UserDto>, Error, RegisterPayload>({
    mutationFn: (payload) => authService.register(payload),
  })
}
