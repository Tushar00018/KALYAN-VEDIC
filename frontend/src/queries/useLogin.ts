import { useMutation } from "@tanstack/react-query"
import { axiosInstance } from "@utils/ApiClient"
import { apiEndPoints } from "@utils/endpoints";

const login: any = async (payload: Payload) => {
    return await axiosInstance.post(apiEndPoints.login, payload);
}

export const useLogin = () => {
    return useMutation({
        mutationFn: login,
    })
}