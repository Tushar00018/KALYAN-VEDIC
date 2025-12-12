import axios from 'axios';

export const axiosInstance = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL,
    timeout: 5000,
    headers: {
        'Content-Type': 'application/json',
    },
    withCredentials: true
});

const redirectionPaths: Record<number, string> = {
    401: '/login',
    403: '/unauthorized'
}

axiosInstance.interceptors.response.use(
    (response) => {
        return response;
    },
    (error) => {
        const statusCode: number = error.response?.status;
        if (redirectionPaths[statusCode]) {
            window.location.href = redirectionPaths[statusCode];
        }
        return Promise.reject(error);
    }
);
