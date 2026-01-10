import { useQuery } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient"
import { apiEndPoints } from "@utils/endpoints"
import { AxiosError } from "axios";
import { Service } from "src/typing/responses";

type GetServicesParams = {
    searchKey?: string;
};

export const getServices = async ({ searchKey }: GetServicesParams): Promise<Service[] | string[]> => {
    const response = await axiosInstance.get( `${apiEndPoints.services+(searchKey ? `/${searchKey}` : '')}`);
    if (searchKey) {
        return response.data.data;
    }
    return response.data.data.content;
};

export const useGetServices = (searchKey?: string) => {
    return useQuery<Service[] | string[], AxiosError>({
        queryKey: ["services", searchKey],
        queryFn: () => getServices({ searchKey }),
        staleTime: 2 * 60 * 1000,
        placeholderData: (prevData) => prevData,
        enabled: searchKey === '' ? false : true
    });
};