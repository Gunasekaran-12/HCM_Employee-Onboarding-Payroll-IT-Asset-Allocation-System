import { createBrowserRouter, Navigate } from 'react-router-dom';
import { AuthLayout } from '@/layouts/AuthLayout';
import { DashboardLayout } from '@/layouts/DashboardLayout';
import { ProtectedRoute } from '@/features/auth/ProtectedRoute';
import { RoleGuard } from '@/features/auth/RoleGuard';
import {
  HR_ROLES,
  FINANCE_ROLES,
  IT_ROLES,
  MANAGEMENT_ROLES,
} from '@/constants';

// Auth Pages
import { LoginPage } from '@/pages/auth/LoginPage';
import { ForgotPasswordPage } from '@/pages/auth/ForgotPasswordPage';
import { ResetPasswordPage } from '@/pages/auth/ResetPasswordPage';

// Core App Pages
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { EmployeesListPage } from '@/pages/employees/EmployeesListPage';
import { EmployeeDetailPage } from '@/pages/employees/EmployeeDetailPage';
import { OnboardingListPage } from '@/pages/onboarding/OnboardingListPage';
import { OnboardingDetailPage } from '@/pages/onboarding/OnboardingDetailPage';
import { PayrollPage } from '@/pages/payroll/PayrollPage';
import { AssetsListPage } from '@/pages/assets/AssetsListPage';
import { AssetDetailPage } from '@/pages/assets/AssetDetailPage';
import { ApprovalsPage } from '@/pages/approvals/ApprovalsPage';
import { ReportsPage } from '@/pages/reports/ReportsPage';
import { ProfilePage } from '@/pages/profile/ProfilePage';
import { AdminUsersPage } from '@/pages/admin/AdminUsersPage';
import { SettingsPage } from '@/pages/settings/SettingsPage';
import { ForbiddenPage } from '@/pages/errors/ForbiddenPage';
import { NotFoundPage } from '@/pages/errors/NotFoundPage';
import { LifecycleControlTowerPage } from '@/pages/enterprise/LifecycleControlTowerPage';
import { PayrollIntelligencePage } from '@/pages/enterprise/PayrollIntelligencePage';
import { AssetIntelligencePage } from '@/pages/enterprise/AssetIntelligencePage';
import { WorkforceIntelligencePage } from '@/pages/enterprise/WorkforceIntelligencePage';
import { ComplianceCenterPage } from '@/pages/enterprise/ComplianceCenterPage';

export const router = createBrowserRouter([
  {
    element: <AuthLayout />,
    children: [
      { path: '/login', element: <LoginPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password', element: <ResetPasswordPage /> },
    ],
  },
  {
    element: (
      <ProtectedRoute>
        <DashboardLayout />
      </ProtectedRoute>
    ),
    children: [
      { path: '/', element: <Navigate to="/dashboard" replace /> },
      { path: '/dashboard', element: <DashboardPage /> },
      {
        path: '/employees',
        element: (
          <RoleGuard allowedRoles={[...HR_ROLES, ...FINANCE_ROLES, 'IT_ADMIN']}>
            <EmployeesListPage />
          </RoleGuard>
        ),
      },
      {
        path: '/employees/:id',
        element: (
          <RoleGuard allowedRoles={[...HR_ROLES, ...FINANCE_ROLES, 'IT_ADMIN', 'EMPLOYEE']}>
            <EmployeeDetailPage />
          </RoleGuard>
        ),
      },
      {
        path: '/onboarding',
        element: (
          <RoleGuard allowedRoles={[...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES]}>
            <OnboardingListPage />
          </RoleGuard>
        ),
      },
      {
        path: '/onboarding/:id',
        element: (
          <RoleGuard allowedRoles={[...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES]}>
            <OnboardingDetailPage />
          </RoleGuard>
        ),
      },
      {
        path: '/lifecycle-control-tower',
        element: (
          <RoleGuard allowedRoles={[...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES]}>
            <LifecycleControlTowerPage />
          </RoleGuard>
        ),
      },
      {
        path: '/payroll',
        element: (
          <RoleGuard allowedRoles={[...FINANCE_ROLES, 'EMPLOYEE']}>
            <PayrollPage />
          </RoleGuard>
        ),
      },
      {
        path: '/payroll-intelligence',
        element: (
          <RoleGuard allowedRoles={[...FINANCE_ROLES, 'HR_ADMIN']}>
            <PayrollIntelligencePage />
          </RoleGuard>
        ),
      },
      {
        path: '/assets',
        element: (
          <RoleGuard allowedRoles={[...IT_ROLES, 'EMPLOYEE']}>
            <AssetsListPage />
          </RoleGuard>
        ),
      },
      {
        path: '/assets/:id',
        element: (
          <RoleGuard allowedRoles={[...IT_ROLES, 'EMPLOYEE']}>
            <AssetDetailPage />
          </RoleGuard>
        ),
      },
      {
        path: '/asset-intelligence',
        element: (
          <RoleGuard allowedRoles={[...IT_ROLES, 'FINANCE_ADMIN', 'HR_ADMIN']}>
            <AssetIntelligencePage />
          </RoleGuard>
        ),
      },
      {
        path: '/workforce-intelligence',
        element: <WorkforceIntelligencePage />,
      },
      {
        path: '/approvals',
        element: (
          <RoleGuard allowedRoles={MANAGEMENT_ROLES}>
            <ApprovalsPage />
          </RoleGuard>
        ),
      },
      {
        path: '/reports',
        element: (
          <RoleGuard allowedRoles={MANAGEMENT_ROLES}>
            <ReportsPage />
          </RoleGuard>
        ),
      },
      {
        path: '/compliance',
        element: (
          <RoleGuard allowedRoles={['SUPER_ADMIN', 'HR_ADMIN', 'FINANCE_ADMIN', 'IT_ADMIN']}>
            <ComplianceCenterPage />
          </RoleGuard>
        ),
      },
      {
        path: '/admin/users',
        element: (
          <RoleGuard allowedRoles={['SUPER_ADMIN']}>
            <AdminUsersPage />
          </RoleGuard>
        ),
      },
      { path: '/profile', element: <ProfilePage /> },
      { path: '/settings', element: <SettingsPage /> },
    ],
  },
  { path: '/403', element: <ForbiddenPage /> },
  { path: '*', element: <NotFoundPage /> },
]);
