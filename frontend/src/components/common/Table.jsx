import React from 'react';
import { cn } from '../../utils/cn';
import { Loader2 } from 'lucide-react';

export function TableContainer({ children, className }) {
  return (
    <div className={cn('w-full overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-card', className)}>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm text-slate-600 border-collapse">
          {children}
        </table>
      </div>
    </div>
  );
}

export function TableHeader({ children, className }) {
  return (
    <thead className={cn('bg-slate-50/80 text-xs font-semibold uppercase text-slate-500 border-b border-slate-200/80', className)}>
      {children}
    </thead>
  );
}

export function TableBody({ children, className }) {
  return (
    <tbody className={cn('divide-y divide-slate-100 bg-white', className)}>
      {children}
    </tbody>
  );
}

export function TableRow({ children, className, hover = true, onClick }) {
  return (
    <tr
      onClick={onClick}
      className={cn(
        'transition-colors duration-100',
        hover && 'hover:bg-slate-50/70',
        onClick && 'cursor-pointer',
        className
      )}
    >
      {children}
    </tr>
  );
}

export function TableHead({ children, className, align = 'left' }) {
  return (
    <th
      scope="col"
      className={cn(
        'px-4 py-3.5 select-none',
        align === 'right' && 'text-right',
        align === 'center' && 'text-center',
        className
      )}
    >
      {children}
    </th>
  );
}

export function TableCell({ children, className, align = 'left' }) {
  return (
    <td
      className={cn(
        'px-4 py-3.5 whitespace-nowrap text-slate-700',
        align === 'right' && 'text-right',
        align === 'center' && 'text-center',
        className
      )}
    >
      {children}
    </td>
  );
}

export function TableEmpty({ colSpan = 1, message = 'No data available' }) {
  return (
    <tr>
      <td
        colSpan={colSpan}
        className="px-4 py-12 text-center text-sm text-slate-400"
      >
        {message}
      </td>
    </tr>
  );
}

export function TableLoading({ colSpan = 1, rows = 3 }) {
  return (
    <>
      {Array.from({ length: rows }).map((_, index) => (
        <tr key={index} className="animate-pulse">
          <td colSpan={colSpan} className="px-4 py-4">
            <div className="h-4 bg-slate-200/70 rounded w-full"></div>
          </td>
        </tr>
      ))}
    </>
  );
}

// Standard Aliases for flexibility
export const Table = TableContainer;
export const Thead = TableHeader;
export const Tbody = TableBody;
export const Tr = TableRow;
export const Th = TableHead;
export const Td = TableCell;

export default TableContainer;
