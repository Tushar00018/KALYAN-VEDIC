import { useQuery } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient"
import { apiEndPoints } from "@utils/endpoints"
import { AxiosError } from "axios";
import { Service } from "src/typing/responses";

const getAllServies = async (): Promise<Service[]> => {
    const respose = await axiosInstance.get(apiEndPoints.services);
    return respose.data.data.content;
}

export const useGetServices = () => {
    return useQuery<Service[], AxiosError>({
        queryKey: ['services'],
        queryFn: getAllServies,
        staleTime: 2 * 60 * 1000
    })
}  