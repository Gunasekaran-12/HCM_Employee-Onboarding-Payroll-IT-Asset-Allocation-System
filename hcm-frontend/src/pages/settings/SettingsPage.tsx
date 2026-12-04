import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Lock, LogOut } from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { authApi } from '@/services/api/auth.api';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { InputField } from '@/components/forms/InputField';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { toast } from 'sonner';
import { ApiError } from '@/types/common.types';

const passwordSchema = z.object({
  currentPassword: z.string().min(1, 'Current password is required'),
  newPassword: z.string().min(8, 'New password must be at least 8 characters'),
  confirmPassword: z.string().min(8, 'Confirm new password'),
}).refine((d) => d.newPassword === d.confirmPassword, {
  message: 'Passwords do not match',
  path: ['confirmPassword'],
});

type PasswordForm = z.infer<typeof passwordSchema>;

export const SettingsPage: React.FC = () => {
  const { user, logout, logoutAll } = useAuth();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PasswordForm>({ resolver: zodResolver(passwordSchema) });

  const onChangePassword = async (data: PasswordForm) => {
    try {
      await authApi.changePassword(data.currentPassword, data.newPassword);
      toast.success('Password updated and previous sessions revoked. Please sign in again.');
      reset();
      await logout();
      navigate('/login');
    } catch (err) {
      const apiErr = err as ApiError;
      toast.error(apiErr.message || 'Failed to change password');
    }
  };

  const handleLogoutAll = async () => {
    await logoutAll();
    navigate('/login');
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Account Security & Preferences
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Manage your password credentials, active refresh sessions, and RBAC security posture.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Lock className="w-4 h-4 text-brand-600" />
              <CardTitle>Change Password</CardTitle>
            </div>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit(onChangePassword)} className="space-y-4">
              <InputField
                label="Current Password"
                type="password"
                required
                error={errors.currentPassword?.message}
                {...register('currentPassword')}
              />
              <InputField
                label="New Password"
                type="password"
                required
                error={errors.newPassword?.message}
                {...register('newPassword')}
              />
              <InputField
                label="Confirm New Password"
                type="password"
                required
                error={errors.confirmPassword?.message}
                {...register('confirmPassword')}
              />
              <Button type="submit" variant="primary" isLoading={isSubmitting}>
                Update Password
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-emerald-600" />
              <CardTitle>Session & Token Controls</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="space-y-4 text-xs text-slate-600">
            <div className="p-3 rounded-lg bg-slate-50 border border-slate-200 space-y-2">
              <div className="flex justify-between">
                <span className="font-medium text-slate-700">Authenticated Identity</span>
                <span className="font-semibold text-slate-900">{user?.email}</span>
              </div>
              <div className="flex justify-between items-center">
                <span className="font-medium text-slate-700">Active Role</span>
                <Badge variant="brand">{user?.role}</Badge>
              </div>
              <div className="flex justify-between">
                <span className="font-medium text-slate-700">Token Storage</span>
                <span className="font-mono text-emerald-700">In-Memory + HttpOnly Refresh Cookie</span>
              </div>
            </div>

            <p className="leading-relaxed">
              Revoking all sessions invalidates every refresh token across all browsers and devices immediately.
            </p>

            <Button
              variant="danger"
              leftIcon={<LogOut className="w-4 h-4" />}
              onClick={handleLogoutAll}
            >
              Sign Out From All Devices
            </Button>
          </CardContent>
        </Card>
      </div>
    </div>
  );
};
