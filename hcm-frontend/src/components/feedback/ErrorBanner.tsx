import React from 'react';
import { AlertCircle, RefreshCw } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ApiError } from '@/types/common.types';

export interface ErrorBannerProps {
  error: ApiError | Error | unknown;
  onRetry?: () => void;
  title?: string;
  className?: string;
}

export const ErrorBanner: React.FC<ErrorBannerProps> = ({
  error,
  onRetry,
  title = 'Failed to load data',
  className = '',
}) => {
  let message = 'An unexpected error occurred. Please try again.';
  let status: number | undefined;

  if (error && typeof error === 'object') {
    const errObj = error as { message?: unknown; status?: unknown };
    if (typeof errObj.message === 'string') {
      message = errObj.message;
    }
    if (typeof errObj.status === 'number') {
      status = errObj.status;
    }
  }

  return (
    <div
      role="alert"
      className={`rounded-xl border border-rose-200 bg-rose-50/70 p-4 sm:p-5 text-rose-900 ${className}`}
    >
      <div className="flex items-start gap-3.5">
        <div className="p-1 rounded-full bg-rose-100 text-rose-600 shrink-0 mt-0.5">
          <AlertCircle className="w-5 h-5" />
        </div>
        <div className="flex-1">
          <div className="flex items-center gap-2">
            <h4 className="text-sm font-semibold text-rose-950">{title}</h4>
            {status !== undefined && status > 0 && (
              <span className="text-[10px] font-mono font-medium px-1.5 py-0.5 rounded bg-rose-200/80 text-rose-800">
                HTTP {status}
              </span>
            )}
          </div>
          <p className="text-xs sm:text-sm text-rose-700 mt-1 leading-relaxed">{message}</p>

          {onRetry && (
            <div className="mt-3">
              <Button
                variant="outline"
                size="sm"
                onClick={onRetry}
                className="bg-white border-rose-300 text-rose-800 hover:bg-rose-100"
                leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
              >
                Retry Request
              </Button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

