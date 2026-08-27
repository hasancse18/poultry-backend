import React from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '../../utils/cn';

export function LoadingSpinner({ size = 'md', className }) {
  const sizeClasses = {
    sm: 'h-4 w-4',
    md: 'h-8 w-8',
    lg: 'h-12 w-12',
  };

  return (
    <Loader2
      className={cn('animate-spin text-brand-600', sizeClasses[size], className)}
    />
  );
}

export function LoadingScreen({ message = 'Loading application...' }) {
  return (
    <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-slate-50/80 backdrop-blur-sm">
      <div className="flex flex-col items-center space-y-4">
        <LoadingSpinner size="lg" />
        <p className="text-sm font-medium text-slate-600 animate-pulse">{message}</p>
      </div>
    </div>
  );
}

export function Skeleton({ className }) {
  return (
    <div className={cn('animate-pulse rounded-md bg-slate-200/80', className)} />
  );
}

export function CardSkeleton({ rows = 3 }) {
  return (
    <div className="rounded-xl border border-slate-200/80 bg-white p-6 shadow-card space-y-4 animate-pulse">
      <div className="h-5 w-1/3 bg-slate-200 rounded" />
      <div className="space-y-2">
        {Array.from({ length: rows }).map((_, idx) => (
          <div key={idx} className="h-4 bg-slate-100 rounded w-full" />
        ))}
      </div>
    </div>
  );
}

export function LoadingState({ message = 'Loading...', className }) {
  return (
    <div className={cn('p-12 flex flex-col items-center justify-center text-center space-y-3', className)}>
      <LoadingSpinner size="lg" />
      <p className="text-sm font-medium text-slate-500">{message}</p>
    </div>
  );
}

export default LoadingSpinner;
