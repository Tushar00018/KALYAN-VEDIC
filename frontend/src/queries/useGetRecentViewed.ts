import { useQuery } from '@tanstack/react-query'
import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'
import { AxiosError } from 'axios'
import { Service } from 'src/typing/responses'

const getRecentViewedServices = async (userId: string) => {
  const response = await axiosInstance.get(`${apiEndPoints.recentViewed}/${userId}`)
  return response.data.data
}

export const useGetRecentViewed = (userId: string) => {
  return useQuery<Service[] | AxiosError>({
    queryKey: ['recent-view-services'],
    queryFn: () => getRecentViewedServices(userId),
    staleTime: 2 * 60 * 1000,
  })
}
