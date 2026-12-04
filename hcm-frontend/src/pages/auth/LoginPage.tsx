import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, Server } from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';

const loginSchema = z.object({
  email: z.string().min(1, 'Email is required').email('Please provide a valid work email address'),
  password: z.string().min(6, 'Password must be at least 6 characters long'),
  rememberMe: z.boolean().optional(),
});

type LoginFormData = z.infer<typeof loginSchema>;

export const LoginPage: React.FC = () => {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [showPassword, setShowPassword] = useState(false);
  const [apiError, setApiError] = useState<unknown | null>(null);

  const fromPath = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname || '/dashboard';

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: '',
      password: '',
      rememberMe: true,
    },
  });

  const setCredentials = (email: string) => {
    setValue('email', email, { shouldValidate: true });
    setValue('password', 'Password@123', { shouldValidate: true });
    setApiError(null);
  };

  React.useEffect(() => {
    if (isAuthenticated) {
      navigate('/dashboard', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const onSubmit = async (data: LoginFormData) => {
    setApiError(null);
    try {
      await login(data);
      navigate(fromPath, { replace: true });
    } catch (err: unknown) {
      setApiError(err);
    }
  };

  return (
    <div>
      <div className="mb-6 text-left">
        <h1 className="text-xl font-bold text-slate-900 tracking-tight">Enterprise Sign In</h1>
        <p className="text-xs text-slate-500 mt-1">
          Enter your authorized HCM corporate credentials to access your dashboard.
        </p>
      </div>

      {Boolean(apiError) && (
        <div className="mb-5">
          <ErrorBanner
            error={apiError}
            title="Authentication Failed"
            className="text-left"
          />
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <InputField
          label="Work Email Address"
          type="email"
          autoComplete="email"
          placeholder="name@company.com"
          required
          leftIcon={<Mail className="w-4 h-4" />}
          error={errors.email?.message}
          {...register('email')}
        />

        <InputField
          label="Password"
          type={showPassword ? 'text' : 'password'}
          autoComplete="current-password"
          placeholder="••••••••"
          required
          leftIcon={<Lock className="w-4 h-4" />}
          rightIcon={
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              className="text-slate-400 hover:text-slate-600 focus:outline-none"
              tabIndex={-1}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
            </button>
          }
          error={errors.password?.message}
          {...register('password')}
        />

        <div className="flex items-center justify-between text-xs pt-1">
          <label className="flex items-center gap-2 cursor-pointer text-slate-600">
            <input
              type="checkbox"
              className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
              {...register('rememberMe')}
            />
            <span>Remember this device</span>
          </label>
          <Link to="/forgot-password" className="text-brand-600 hover:text-brand-700 font-medium">
            Forgot password?
          </Link>
        </div>

        <Button
          type="submit"
          variant="primary"
          className="w-full mt-2"
          isLoading={isSubmitting}
        >
          Sign In to Account
        </Button>
      </form>

      <div className="mt-5 p-3 rounded-lg border border-slate-200 bg-slate-50 text-left">
        <span className="text-[11px] font-semibold text-slate-700 block mb-2">
          Demo Roles (Dev Only • Password: <code className="font-mono text-brand-700">Password@123</code>)
        </span>
        <div className="flex flex-wrap gap-1.5">
          {[
            { label: 'Super Admin', email: 'superadmin@company.com' },
            { label: 'HR Admin', email: 'hr.admin@company.com' },
            { label: 'Finance Admin', email: 'finance.admin@company.com' },
            { label: 'Finance Mgr', email: 'finance.manager@company.com' },
            { label: 'IT Admin', email: 'it.admin@company.com' },
            { label: 'Employee', email: 'employee@company.com' },
          ].map((role) => (
            <button
              key={role.label}
              type="button"
              onClick={() => setCredentials(role.email)}
              className="text-[11px] px-2 py-1 bg-white border border-slate-300 rounded font-medium text-slate-700 hover:bg-brand-50 hover:border-brand-300 hover:text-brand-700 transition-colors shadow-2xs cursor-pointer"
            >
              {role.label}
            </button>
          ))}
        </div>
      </div>

      <div className="mt-5 pt-4 border-t border-slate-100 text-left">
        <div className="flex items-start gap-2.5 text-[11px] text-slate-500 bg-slate-50 p-3 rounded-lg border border-slate-200">
          <Server className="w-4 h-4 text-slate-400 shrink-0 mt-0.5" />
          <div>
            <span className="font-semibold text-slate-700 block">Backend Connection</span>
            Secured API endpoint <code className="font-mono text-slate-800">{import.meta.env.VITE_API_BASE_URL || '/api/v1'}</code> with HttpOnly refresh token rotation.
          </div>
        </div>
      </div>
    </div>
  );
};
