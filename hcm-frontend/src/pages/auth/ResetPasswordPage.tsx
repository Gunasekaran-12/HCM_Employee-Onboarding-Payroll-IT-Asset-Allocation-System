import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { KeyRound, Lock, ArrowLeft } from 'lucide-react';
import { authApi } from '@/services/api/auth.api';
import { InputField } from '@/components/forms/InputField';
import { Button } from '@/components/common/Button';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { toast } from 'sonner';

const schema = z.object({
  token: z.string().min(8, 'Valid reset token is required'),
  newPassword: z.string().min(8, 'Password must be at least 8 characters long'),
  confirmPassword: z.string().min(8, 'Confirm your new password'),
}).refine((data) => data.newPassword === data.confirmPassword, {
  message: 'Passwords do not match',
  path: ['confirmPassword'],
});

type FormData = z.infer<typeof schema>;

export const ResetPasswordPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const [apiError, setApiError] = useState<unknown | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: { token: searchParams.get('token') || '' },
  });

  const onSubmit = async (data: FormData) => {
    setApiError(null);
    try {
      await authApi.resetPassword(data.token, data.newPassword);
      toast.success('Password reset successfully. Please sign in.');
      navigate('/login');
    } catch (err) {
      setApiError(err);
    }
  };

  return (
    <div className="text-left">
      <h1 className="text-xl font-bold text-slate-900 tracking-tight">Complete Password Reset</h1>
      <p className="text-xs text-slate-500 mt-1 mb-6">
        Enter the one-time token and choose a strong password (minimum 8 characters).
      </p>

      {Boolean(apiError) && <ErrorBanner error={apiError} className="mb-4" />}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <InputField
          label="Reset Token"
          placeholder="Paste one-time token"
          required
          leftIcon={<KeyRound className="w-4 h-4" />}
          error={errors.token?.message}
          {...register('token')}
        />

        <InputField
          label="New Password"
          type="password"
          placeholder="Minimum 8 characters"
          required
          leftIcon={<Lock className="w-4 h-4" />}
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />

        <InputField
          label="Confirm Password"
          type="password"
          placeholder="Re-enter password"
          required
          leftIcon={<Lock className="w-4 h-4" />}
          error={errors.confirmPassword?.message}
          {...register('confirmPassword')}
        />

        <Button type="submit" variant="primary" className="w-full" isLoading={isSubmitting}>
          Reset Password
        </Button>

        <div className="pt-2">
          <Link to="/login" className="inline-flex items-center gap-1 text-xs text-slate-600 hover:text-slate-900">
            <ArrowLeft className="w-3.5 h-3.5" />
            Back to Sign In
          </Link>
        </div>
      </form>
    </div>
  );
};
