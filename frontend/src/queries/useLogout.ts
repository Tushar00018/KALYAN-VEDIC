import { useMutation, useQuery } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient"
import { apiEndPoints } from "@utils/endpoints"

const logout = async () => {
    const response = await axiosInstance.post(apiEndPoints.logout, {});
    return response.data;
}

export const useLogout = () => {
    return useMutation({
        mutationFn: logout,
    })
}

const getData = async () => {
    const response = await axiosInstance.get(apiEndPoints.user);
    return response.data;
}

export const UseData = () => {
    return useQuery({
        queryFn: getData,
        queryKey: ['user']
    })
}