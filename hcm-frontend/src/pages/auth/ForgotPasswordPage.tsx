import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Link } from 'react-router-dom';
import { Mail, ArrowLeft, CheckCircle2 } from 'lucide-react';
import { authApi } from '@/services/api/auth.api';
import { InputField } from '@/components/forms/InputField';
import { Button } from '@/components/common/Button';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';

const schema = z.object({
  email: z.string().min(1, 'Email is required').email('Enter a valid corporate email address'),
});

type FormData = z.infer<typeof schema>;

export const ForgotPasswordPage: React.FC = () => {
  const [submitted, setSubmitted] = useState(false);
  const [apiError, setApiError] = useState<unknown | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  const onSubmit = async (data: FormData) => {
    setApiError(null);
    try {
      await authApi.forgotPassword(data.email);
      setSubmitted(true);
    } catch (err) {
      setApiError(err);
    }
  };

  return (
    <div className="text-left">
      <h1 className="text-xl font-bold text-slate-900 tracking-tight">Reset Corporate Password</h1>
      <p className="text-xs text-slate-500 mt-1 mb-6">
        Enter your work email address to initiate a time-limited password recovery token.
      </p>

      {Boolean(apiError) && <ErrorBanner error={apiError} className="mb-4" />}

      {submitted ? (
        <div className="rounded-xl bg-emerald-50 border border-emerald-200 p-4 space-y-3">
          <div className="flex items-center gap-2 text-emerald-800 font-semibold text-sm">
            <CheckCircle2 className="w-4 h-4" />
            Recovery Request Recorded
          </div>
          <p className="text-xs text-emerald-700 leading-relaxed">
            If an active account matches that email, a one-time reset token (valid for 15 minutes) has been generated.
          </p>
          <div className="flex items-center justify-between pt-2">
            <Link to="/reset-password" className="text-xs font-semibold text-brand-600 hover:underline">
              Have a reset token? Proceed →
            </Link>
            <Link to="/login" className="text-xs text-slate-600 hover:underline">
              Back to Sign In
            </Link>
          </div>
        </div>
      ) : (
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <InputField
            label="Work Email Address"
            type="email"
            placeholder="name@company.com"
            required
            leftIcon={<Mail className="w-4 h-4" />}
            error={errors.email?.message}
            {...register('email')}
          />

          <Button type="submit" variant="primary" className="w-full" isLoading={isSubmitting}>
            Request Password Reset
          </Button>

          <div className="flex items-center justify-between text-xs pt-2">
            <Link to="/login" className="inline-flex items-center gap-1 text-slate-600 hover:text-slate-900">
              <ArrowLeft className="w-3.5 h-3.5" />
              Back to Sign In
            </Link>
            <Link to="/reset-password" className="text-brand-600 hover:underline">
              Enter Reset Token
            </Link>
          </div>
        </form>
      )}
    </div>
  );
};
