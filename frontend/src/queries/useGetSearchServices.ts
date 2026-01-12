import { useQuery } from '@tanstack/react-query'
import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'

const getSearchServices = async (searchKey: string): Promise<string[]> => {
  const response = await axiosInstance.get(`${apiEndPoints.serviceSearch}?search=${searchKey}`)
  return response.data.data
}

export const useGetSearchServices = (searchKey: string) => {
  return useQuery<String[]>({
    queryKey: [searchKey],
    staleTime: 5 * 60 * 1000,
    queryFn: () => getSearchServices(searchKey),
    enabled: searchKey === '' ? false : true,
  })
}
