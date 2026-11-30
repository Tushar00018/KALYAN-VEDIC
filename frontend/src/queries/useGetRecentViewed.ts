import { useQuery } from '@tanstack/react-query'
import { venueService } from 'src/services/venueService'
import type { ServiceDto } from 'src/types/api'

export const useGetRecentViewed = (userId?: string, enabled = true) => {
  return useQuery<ServiceDto[]>({
    queryKey: ['recent-view-services', userId || 'me'],
    queryFn: ({ signal }) => venueService.getRecentViewed(userId, signal),
    staleTime: 2 * 60 * 1000,
    enabled,
  })
}
