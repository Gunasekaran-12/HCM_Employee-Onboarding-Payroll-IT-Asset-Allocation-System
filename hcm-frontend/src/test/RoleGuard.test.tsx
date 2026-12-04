import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { RoleGuard } from '@/features/auth/RoleGuard';
import * as AuthContextModule from '@/features/auth/AuthContext';
import { Role } from '@/types/auth.types';

describe('RoleGuard component', () => {
  it('renders children when user role is in allowedRoles list', () => {
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      user: {
        id: '1',
        email: 'admin@company.com',
        firstName: 'System',
        lastName: 'Admin',
        role: 'SUPER_ADMIN',
      },
      token: 'mock-token',
      isAuthenticated: true,
      isLoading: false,
      login: vi.fn(),
      logout: vi.fn(),
      logoutAll: vi.fn(),
      hasRole: (role: Role) => role === 'SUPER_ADMIN',
      hasAnyRole: (roles: Role[]) => roles.includes('SUPER_ADMIN'),
    });

    render(
      <MemoryRouter initialEntries={['/admin-zone']}>
        <Routes>
          <Route
            path="/admin-zone"
            element={
              <RoleGuard allowedRoles={['SUPER_ADMIN']}>
                <div>Secret Admin Content</div>
              </RoleGuard>
            }
          />
          <Route path="/403" element={<div>Access Forbidden</div>} />
        </Routes>
      </MemoryRouter>
    );

    expect(screen.getByText('Secret Admin Content')).toBeInTheDocument();
  });

  it('redirects to /403 when user does not have permission', () => {
    vi.spyOn(AuthContextModule, 'useAuth').mockReturnValue({
      user: {
        id: '2',
        email: 'employee@company.com',
        firstName: 'Jane',
        lastName: 'Employee',
        role: 'EMPLOYEE',
      },
      token: 'mock-token',
      isAuthenticated: true,
      isLoading: false,
      login: vi.fn(),
      logout: vi.fn(),
      logoutAll: vi.fn(),
      hasRole: (role: Role) => role === 'EMPLOYEE',
      hasAnyRole: (roles: Role[]) => roles.includes('EMPLOYEE'),
    });

    render(
      <MemoryRouter initialEntries={['/finance-zone']}>
        <Routes>
          <Route
            path="/finance-zone"
            element={
              <RoleGuard allowedRoles={['FINANCE_ADMIN', 'SUPER_ADMIN']}>
                <div>Confidential Finance Content</div>
              </RoleGuard>
            }
          />
          <Route path="/403" element={<div>Access Forbidden</div>} />
        </Routes>
      </MemoryRouter>
    );

    expect(screen.queryByText('Confidential Finance Content')).not.toBeInTheDocument();
    expect(screen.getByText('Access Forbidden')).toBeInTheDocument();
  });
});
