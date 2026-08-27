import React from 'react';
import { PackageOpen } from 'lucide-react';
import { Button } from '../common/Button';
import { cn } from '../../utils/cn';

export function EmptyState({
  title = 'No records found',
  description = 'There are no records to display at this time.',
  icon: Icon = PackageOpen,
  actionLabel,
  onAction,
  className,
}) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center p-12 text-center bg-white rounded-xl border border-dashed border-slate-300',
        className
      )}
    >
      <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-50 text-slate-400 mb-4 ring-8 ring-slate-50/50">
        <Icon className="h-7 w-7" />
      </div>

      <h3 className="text-base font-semibold text-slate-800">{title}</h3>

      <p className="mt-1 max-w-sm text-sm text-slate-500">{description}</p>

      {actionLabel && onAction && (
        <div className="mt-5">
          <Button variant="primary" size="sm" onClick={onAction}>
            {actionLabel}
          </Button>
        </div>
      )}
    </div>
  );
}

export default EmptyState;
