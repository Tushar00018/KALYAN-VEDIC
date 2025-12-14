import { useMutation } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient";
import { apiEndPoints } from "@utils/endpoints";

interface RegistrationPayload {
    email: string;
    firstName: string;
    lastName: string;
    mobile: string;
    type: string;
    password: string;
}

const register = async (payload: RegistrationPayload) => {
    const response = await axiosInstance.post(apiEndPoints.register, payload);
    return response.data;
}

export const useRegister = () => {
    return useMutation({
        mutationFn: register
    })
}