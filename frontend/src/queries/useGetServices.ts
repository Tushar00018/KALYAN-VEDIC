import { useQuery } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient"
import { apiEndPoints } from "@utils/endpoints"
import { AxiosError } from "axios";
import { Service } from "src/typing/responses";

type GetServicesParams = {
    searchKey?: string;
    page?: number;
    limit?: number;
};

export const getServices = async ({
    searchKey,
    page = 1,
    limit = 10,
}: GetServicesParams): Promise<Service[] | any> => {
    const params = new URLSearchParams();

    if (searchKey) {
        params.append("search", searchKey);
        params.append("page", page.toString());
        params.append("limit", limit.toString());
    }

    const response = await axiosInstance.get(
        `${apiEndPoints.services}?${params.toString()}`
    );

    return response.data.data.content;
};

export const useGetServices = (searchKey?: string) => {
    return useQuery<Service[], AxiosError>({
        queryKey: ["services", searchKey],
        queryFn: () => getServices({ searchKey }),
        staleTime: 2 * 60 * 1000,
        placeholderData: (prevData) => prevData,
        enabled: searchKey === '' ? false : true
    });
};