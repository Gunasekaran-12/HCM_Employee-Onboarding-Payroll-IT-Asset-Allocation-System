import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { LoginPage } from '@/pages/auth/LoginPage';
import * as AuthContextModule from '@/features/auth/AuthContext';
import { Role } from '@/types/auth.types';

describe('LoginPage component', () => {
  it('renders sign-in form inputs and submit button', () => {
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      user: null,
      token: null,
      isAuthenticated: false,
      isLoading: false,
      login: vi.fn(),
      logout: vi.fn(),
      logoutAll: vi.fn(),
      hasRole: (_: Role) => false,
      hasAnyRole: (_: Role[]) => false,
    });

    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    expect(screen.getByText('Enterprise Sign In')).toBeInTheDocument();
    expect(screen.getByLabelText(/Work Email Address/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^Password/i, { selector: 'input' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Sign In to Account/i })).toBeInTheDocument();
  });

  it('validates required email and password fields on empty submission', async () => {
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      user: null,
      token: null,
      isAuthenticated: false,
      isLoading: false,
      login: vi.fn(),
      logout: vi.fn(),
      logoutAll: vi.fn(),
      hasRole: (_: Role) => false,
      hasAnyRole: (_: Role[]) => false,
    });

    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole('button', { name: /Sign In to Account/i }));

    await waitFor(() => {
      expect(screen.getByText(/Email is required/i)).toBeInTheDocument();
      expect(screen.getByText(/Password must be at least 6 characters/i)).toBeInTheDocument();
    });
  });

  it('calls login function when valid credentials are submitted', async () => {
    const mockLogin = vi.fn().mockResolvedValue(undefined);

    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      user: null,
      token: null,
      isAuthenticated: false,
      isLoading: false,
      login: mockLogin,
      logout: vi.fn(),
      logoutAll: vi.fn(),
      hasRole: (_: Role) => false,
      hasAnyRole: (_: Role[]) => false,
    });

    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    fireEvent.change(screen.getByLabelText(/Work Email Address/i), {
      target: { value: 'admin@company.com' },
    });
    fireEvent.change(screen.getByLabelText(/^Password/i, { selector: 'input' }), {
      target: { value: 'secretPassword123' },
    });

    fireEvent.click(screen.getByRole('button', { name: /Sign In to Account/i }));

    await waitFor(() => {
      expect(mockLogin).toHaveBeenCalledWith({
        email: 'admin@company.com',
        password: 'secretPassword123',
        rememberMe: true,
      });
    });
  });
});
