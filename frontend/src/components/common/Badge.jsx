import React from 'react';
import { cn } from '../../utils/cn';

const variantStyles = {
  success: 'bg-emerald-50 text-emerald-700 border-emerald-200/60 ring-emerald-600/20',
  warning: 'bg-amber-50 text-amber-700 border-amber-200/60 ring-amber-600/20',
  danger: 'bg-red-50 text-red-700 border-red-200/60 ring-red-600/20',
  info: 'bg-sky-50 text-sky-700 border-sky-200/60 ring-sky-600/20',
  brand: 'bg-brand-50 text-brand-700 border-brand-200/60 ring-brand-600/20',
  default: 'bg-slate-100 text-slate-700 border-slate-200 ring-slate-500/20',
};

const dotStyles = {
  success: 'bg-emerald-500',
  warning: 'bg-amber-500',
  danger: 'bg-red-500',
  info: 'bg-sky-500',
  brand: 'bg-brand-500',
  default: 'bg-slate-400',
};

export function Badge({
  children,
  variant = 'default',
  dot = false,
  className,
  size = 'sm',
}) {
  return (
    <span
      className={cn(
        'inline-flex items-center font-medium rounded-full border',
        size === 'sm' ? 'px-2.5 py-0.5 text-xs' : 'px-3 py-1 text-sm',
        variantStyles[variant] || variantStyles.default,
        className
      )}
    >
      {dot && (
        <span
          className={cn(
            'mr-1.5 h-1.5 w-1.5 rounded-full',
            dotStyles[variant] || dotStyles.default
          )}
        />
      )}
      {children}
    </span>
  );
}

export default Badge;
