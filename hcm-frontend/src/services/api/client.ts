import axios, { AxiosInstance, InternalAxiosRequestConfig, AxiosResponse, AxiosError } from 'axios';
import { storage } from '@/utils/storage';
import { normalizeApiError } from './error-handler';
import { ApiResponse, PaginatedResponse } from '@/types/common.types';
import { AuthResponse } from '@/types/auth.types';

const BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/+$/, '');

export const apiClient: AxiosInstance = axios.create({
  baseURL: BASE_URL,
  timeout: 15000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

let isRefreshing = false;
let failedQueue: Array<{
  resolve: (token: string) => void;
  reject: (err: unknown) => void;
}> = [];

function processQueue(error: unknown, token: string | null) {
  failedQueue.forEach((prom) => {
    if (error || !token) {
      prom.reject(error);
    } else {
      prom.resolve(token);
    }
  });
  failedQueue = [];
}

apiClient.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = storage.getToken();
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(normalizeApiError(error))
);

interface RetriableConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

apiClient.interceptors.response.use(
  (response: AxiosResponse) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as RetriableConfig | undefined;
    const status = error.response?.status;
    const url = originalRequest?.url || '';

    const isAuthEndpoint =
      url.includes('/auth/login') ||
      url.includes('/auth/refresh') ||
      url.includes('/auth/forgot-password') ||
      url.includes('/auth/reset-password');

    if (status === 401 && originalRequest && !originalRequest._retry && !isAuthEndpoint) {
      if (isRefreshing) {
        return new Promise<string>((resolve, reject) => {
          failedQueue.push({ resolve, reject });
        })
          .then((newToken) => {
            if (originalRequest.headers) {
              originalRequest.headers.Authorization = `Bearer ${newToken}`;
            }
            return apiClient(originalRequest);
          })
          .catch((err) => Promise.reject(err));
      }

      originalRequest._retry = true;
      isRefreshing = true;

      try {
        const refreshRes = await axios.post<ApiResponse<AuthResponse>>(
          `${BASE_URL}/auth/refresh`,
          {},
          { withCredentials: true }
        );
        const refreshed = refreshRes.data?.data;
        const newAccessToken = refreshed?.tokens?.accessToken;
        if (newAccessToken) {
          storage.setToken(newAccessToken);
          if (refreshed.user) {
            storage.setUser(refreshed.user);
          }
          processQueue(null, newAccessToken);
          if (originalRequest.headers) {
            originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
          }
          return apiClient(originalRequest);
        }
      } catch (refreshError) {
        processQueue(refreshError, null);
        storage.clearAll();
        window.dispatchEvent(new CustomEvent('hcm:unauthorized'));
        return Promise.reject(normalizeApiError(refreshError));
      } finally {
        isRefreshing = false;
      }
    }

    if (status === 401 && !isAuthEndpoint) {
      storage.clearAll();
      window.dispatchEvent(new CustomEvent('hcm:unauthorized'));
    }

    return Promise.reject(normalizeApiError(error));
  }
);

export function unwrapData<T>(payload: ApiResponse<T> | T): T {
  if (payload && typeof payload === 'object' && 'data' in payload && (payload as ApiResponse<T>).data !== undefined) {
    return (payload as ApiResponse<T>).data;
  }
  return payload as T;
}

export function unwrapPaged<T>(payload: ApiResponse<PaginatedResponse<T>> | PaginatedResponse<T> | T[]): PaginatedResponse<T> {
  if (Array.isArray(payload)) {
    return {
      content: payload,
      totalElements: payload.length,
      totalPages: 1,
      size: payload.length,
      number: 0,
      first: true,
      last: true,
      empty: payload.length === 0,
    };
  }
  if (payload && typeof payload === 'object' && 'content' in payload) {
    return payload as PaginatedResponse<T>;
  }
  if (payload && typeof payload === 'object' && 'data' in payload) {
    const inner = (payload as ApiResponse<PaginatedResponse<T>>).data;
    if (inner && typeof inner === 'object' && 'content' in inner) {
      return inner;
    }
  }
  return {
    content: [],
    totalElements: 0,
    totalPages: 0,
    size: 10,
    number: 0,
    first: true,
    last: true,
    empty: true,
  };
}
