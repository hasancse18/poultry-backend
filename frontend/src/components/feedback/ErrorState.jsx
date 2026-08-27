import React from 'react';
import { AlertTriangle, RefreshCw } from 'lucide-react';
import { Button } from '../common/Button';
import { cn } from '../../utils/cn';

export function ErrorState({
  title = 'Failed to load data',
  message = 'An unexpected error occurred while communicating with the server.',
  code,
  onRetry,
  className,
}) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center p-8 text-center bg-white rounded-xl border border-red-100 shadow-sm',
        className
      )}
    >
      <div className="flex h-12 w-12 items-center justify-center rounded-full bg-red-50 text-red-600 mb-4 ring-8 ring-red-50/50">
        <AlertTriangle className="h-6 w-6" />
      </div>

      <h3 className="text-base font-semibold text-slate-900">{title}</h3>

      <p className="mt-1.5 max-w-md text-sm text-slate-500">{message}</p>

      {code && (
        <span className="mt-2 text-xs font-mono bg-slate-100 px-2 py-0.5 rounded text-slate-600">
          Error Code: {code}
        </span>
      )}

      {onRetry && (
        <div className="mt-5">
          <Button
            variant="outline"
            size="sm"
            onClick={onRetry}
            leftIcon={RefreshCw}
          >
            Try Again
          </Button>
        </div>
      )}
    </div>
  );
}

export default ErrorState;
