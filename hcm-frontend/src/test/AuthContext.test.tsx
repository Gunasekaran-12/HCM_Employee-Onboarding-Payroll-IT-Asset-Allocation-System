import { render, screen, waitFor, act } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { AuthProvider, useAuth } from '@/features/auth/AuthContext';
import { authApi } from '@/services/api/auth.api';
import { storage } from '@/utils/storage';

vi.mock('@/services/api/auth.api', () => ({
  authApi: {
    login: vi.fn(),
    refresh: vi.fn(),
    logout: vi.fn(),
    logoutAll: vi.fn(),
  },
}));

const AuthProbe = () => {
  const { user, token, isAuthenticated, isLoading, login, logoutAll } = useAuth();
  if (isLoading) return <div>LoadingSession</div>;
  return (
    <div>
      <div data-testid="auth-state">{isAuthenticated ? 'AUTH' : 'ANON'}</div>
      <div data-testid="user-email">{user?.email || 'none'}</div>
      <div data-testid="token-val">{token || 'none'}</div>
      <button onClick={() => login({ email: 'hr.admin@hcm.com', password: 'Password@123' })}>
        DoLogin
      </button>
      <button onClick={() => logoutAll()}>DoLogoutAll</button>
    </div>
  );
};

describe('AuthContext', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    storage.clearAll();
    window.localStorage.clear();
  });

  it('restores session via silent HttpOnly refresh on mount without reading localStorage tokens', async () => {
    vi.mocked(authApi.refresh).mockResolvedValueOnce({
      user: {
        id: 'u1',
        email: 'hr.admin@hcm.com',
        firstName: 'Anita',
        lastName: 'Nair',
        role: 'HR_ADMIN',
        roles: ['HR_ADMIN'],
      },
      tokens: { accessToken: 'mem-jwt-token', expiresIn: 900000 },
    });

    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>
    );

    await waitFor(() => {
      expect(screen.getByTestId('auth-state')).toHaveTextContent('AUTH');
    });

    expect(screen.getByTestId('user-email')).toHaveTextContent('hr.admin@hcm.com');
    expect(screen.getByTestId('token-val')).toHaveTextContent('mem-jwt-token');
    expect(window.localStorage.getItem('hcm_access_token')).toBeNull();
  });

  it('stores access token strictly in memory on login and clears on logoutAll', async () => {
    vi.mocked(authApi.refresh).mockRejectedValueOnce(new Error('No session cookie'));
    vi.mocked(authApi.login).mockResolvedValueOnce({
      user: {
        id: 'u2',
        email: 'finance@hcm.com',
        firstName: 'Kiran',
        lastName: 'Desai',
        role: 'FINANCE_ADMIN',
        roles: ['FINANCE_ADMIN'],
      },
      tokens: { accessToken: 'login-mem-token', expiresIn: 900000 },
    });
    vi.mocked(authApi.logoutAll).mockResolvedValueOnce(undefined);

    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>
    );

    await waitFor(() => {
      expect(screen.getByTestId('auth-state')).toHaveTextContent('ANON');
    });

    await act(async () => {
      screen.getByText('DoLogin').click();
    });

    expect(screen.getByTestId('token-val')).toHaveTextContent('login-mem-token');
    expect(window.localStorage.getItem('hcm_access_token')).toBeNull();
    expect(storage.getToken()).toBe('login-mem-token');

    await act(async () => {
      screen.getByText('DoLogoutAll').click();
    });

    expect(screen.getByTestId('auth-state')).toHaveTextContent('ANON');
    expect(storage.getToken()).toBeNull();
  });
});
