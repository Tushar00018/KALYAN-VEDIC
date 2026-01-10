import { useMutation } from "@tanstack/react-query";
import { axiosInstance } from "@utils/ApiClient";
import { apiEndPoints } from "@utils/endpoints";
import { AxiosError } from "axios";
import { UserStatus, UserType } from "src/typing/common";

export type LoginPayload = {
    email: string;
    password: string;
};

export type LoginResponse = {
    success: boolean;
    message: string,
    data: {
        id: string;
        email: string;
        firstName: string;
        lastName: string;
        mobile: string;
        type: UserType;
        status: UserStatus;
        profile: string;
    };
};

const login = async (payload: LoginPayload): Promise<LoginResponse> => {
    const response = await axiosInstance.post(apiEndPoints.login, payload);
    return response.data;
};

export const useLogin = () => {
    return useMutation({
        mutationFn: login,
    });
};
