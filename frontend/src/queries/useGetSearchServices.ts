import { useQuery } from '@tanstack/react-query'
import { venueService } from 'src/services/venueService'

export const useGetSearchServices = (searchKey: string) => {
  return useQuery<string[]>({
    queryKey: ['service-search', searchKey],
    staleTime: 5 * 60 * 1000,
    queryFn: ({ signal }) => venueService.searchAutocomplete(searchKey, signal),
    enabled: searchKey.trim().length > 0,
  })
}
