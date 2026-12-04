import axios, { AxiosError } from 'axios';
import { ApiError } from '@/types/common.types';

interface BackendErrorPayload {
  message?: string;
  error?: string;
  validationErrors?: Array<{ field: string; message: string }>;
  errors?: Record<string, unknown>;
}

export function normalizeApiError(error: unknown): ApiError {
  if (axios.isAxiosError(error)) {
    const axiosError = error as AxiosError<BackendErrorPayload | string>;

    if (!axiosError.response) {
      if (axiosError.code === 'ECONNABORTED') {
        return {
          status: 408,
          message: 'The server request timed out. Please check your network connection and try again.',
          error: 'Request Timeout',
        };
      }
      return {
        status: 0,
        message: 'Unable to connect to the HCM backend service at ' + (axiosError.config?.baseURL || '/api/v1') + '. Please verify that the Spring Boot server is running.',
        error: 'Network Error',
      };
    }

    const { status, data } = axiosError.response;
    let message = '';
    let validationErrors: ApiError['validationErrors'] = undefined;

    if (data && typeof data === 'object') {
      if (typeof data.message === 'string') {
        message = data.message;
      } else if (typeof data.error === 'string') {
        message = data.error;
      }

      if (Array.isArray(data.validationErrors)) {
        validationErrors = data.validationErrors;
      } else if (data.errors && typeof data.errors === 'object') {
        validationErrors = Object.entries(data.errors).map(([field, msg]) => ({
          field,
          message: String(msg),
        }));
      }
    } else if (typeof data === 'string' && data.length > 0 && data.length < 300) {
      message = data;
    }

    switch (status) {
      case 400:
        return { status: 400, message: message || 'Invalid request payload or parameters.', error: 'Bad Request', validationErrors };
      case 401:
        return {
          status: 401,
          message: 'Your session has expired or authentication credentials are invalid. Please sign in again.',
          error: 'Unauthorized',
        };
      case 403:
        return { status: 403, message: message || 'You do not have administrative permission to access this resource.', error: 'Forbidden' };
      case 404:
        return { status: 404, message: message || 'The requested endpoint or record was not found.', error: 'Not Found' };
      case 409:
        return { status: 409, message: message || 'A data conflict occurred.', error: 'Conflict' };
      case 422:
        return { status: 422, message: message || 'Unprocessable entity. Validation failed.', error: 'Unprocessable Entity', validationErrors };
      case 423:
        return { status: 423, message: message || 'Account is temporarily locked due to failed login attempts.', error: 'Locked' };
      case 429:
        return { status: 429, message: message || 'Too many requests. Please slow down and try again shortly.', error: 'Rate Limited' };
      case 500:
      default:
        return { status: status || 500, message: message || 'Internal server error occurred on the HCM backend.', error: 'Server Error' };
    }
  }

  if (error instanceof Error) {
    return { status: 500, message: error.message, error: 'Client Error' };
  }

  return { status: 500, message: 'An unexpected error occurred.', error: 'Unknown Error' };
}
