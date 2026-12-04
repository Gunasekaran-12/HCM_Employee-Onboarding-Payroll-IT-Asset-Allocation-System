import { describe, it, expect } from 'vitest';
import { normalizeApiError } from '@/services/api/error-handler';
import { AxiosError, AxiosHeaders, InternalAxiosRequestConfig } from 'axios';

const mockConfig: InternalAxiosRequestConfig = { headers: new AxiosHeaders() };

describe('normalizeApiError', () => {
  it('normalizes network connection error when server is unreachable', () => {
    const error = new AxiosError('Network Error', 'ERR_NETWORK');
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(0);
    expect(normalized.error).toBe('Network Error');
    expect(normalized.message).toContain('Unable to connect to the HCM backend');
  });

  it('normalizes request timeout', () => {
    const error = new AxiosError('timeout', 'ECONNABORTED');
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(408);
    expect(normalized.error).toBe('Request Timeout');
  });

  it('normalizes 401 Unauthorized', () => {
    const error = new AxiosError('Unauthorized', '401', undefined, undefined, {
      status: 401,
      statusText: 'Unauthorized',
      data: { message: 'Token expired' },
      headers: {},
      config: mockConfig,
    });
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(401);
    expect(normalized.message).toContain('session has expired');
  });

  it('normalizes 403 Forbidden', () => {
    const error = new AxiosError('Forbidden', '403', undefined, undefined, {
      status: 403,
      statusText: 'Forbidden',
      data: {},
      headers: {},
      config: mockConfig,
    });
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(403);
    expect(normalized.message).toContain('permission');
  });

  it('extracts field-level validation errors from 400 Bad Request', () => {
    const error = new AxiosError('Bad Request', '400', undefined, undefined, {
      status: 400,
      statusText: 'Bad Request',
      data: {
        message: 'Validation failed',
        validationErrors: [
          { field: 'email', message: 'Email already exists' },
          { field: 'panNumber', message: 'Invalid PAN structure' },
        ],
      },
      headers: {},
      config: mockConfig,
    });
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(400);
    expect(normalized.validationErrors).toBeDefined();
    expect(normalized.validationErrors?.length).toBe(2);
    expect(normalized.validationErrors?.[0].field).toBe('email');
  });

  it('handles regular Error instances', () => {
    const error = new Error('Custom application exception');
    const normalized = normalizeApiError(error);

    expect(normalized.status).toBe(500);
    expect(normalized.message).toBe('Custom application exception');
  });
});
