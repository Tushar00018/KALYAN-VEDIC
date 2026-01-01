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
    401: '/logout',
    403: '/unauthorized'
}

axiosInstance.interceptors.response.use(
    (response) => {
        return response;
    },
    (error) => {
        console.error('AXIOS ERROR:', error);

        const statusCode = error.response?.status;

        if (error.code === 'ERR_NETWORK') {
            window.location.href = '/logout';
            return;
        }

        if (statusCode && redirectionPaths[statusCode]) {
            window.location.href = redirectionPaths[statusCode];
        }

        return Promise.reject(error);
    }
);

