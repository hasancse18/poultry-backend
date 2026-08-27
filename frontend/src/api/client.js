import axios from 'axios';
import { storage } from '../utils/storage';
import { parseApiError } from '../utils/errorHandler';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export const apiClient = axios.create({
  baseURL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 30000,
});

// Request Interceptor: inject Bearer token
apiClient.interceptors.request.use(
  (config) => {
    const token = storage.getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: handle envelope and 401s
apiClient.interceptors.response.use(
  (response) => {
    // Backend returns ApiResponse<T>: { success, message, data }
    return response.data;
  },
  (error) => {
    const parsedError = parseApiError(error);

    // If 401 Unauthorized, clear credentials and redirect if on protected route
    if (parsedError.status === 401) {
      storage.clearAuth();
      if (typeof window !== 'undefined' && !window.location.pathname.startsWith('/login')) {
        window.location.href = '/login';
      }
    }

    return Promise.reject(parsedError);
  }
);

export default apiClient;
