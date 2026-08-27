import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '../../components/common/Button';
import { Home, Compass } from 'lucide-react';

export function NotFoundPage() {
  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center text-center p-6">
      <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-brand-50 text-brand-600 mb-4 ring-8 ring-brand-50/50">
        <Compass className="h-8 w-8" />
      </div>

      <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">404</h1>
      <p className="mt-2 text-base font-medium text-slate-700">Page not found</p>
      <p className="mt-1 max-w-sm text-sm text-slate-500">
        The requested page does not exist or you may not have authorization to view it.
      </p>

      <div className="mt-6">
        <Link to="/">
          <Button variant="primary" leftIcon={Home}>
            Back to Dashboard
          </Button>
        </Link>
      </div>
    </div>
  );
}

export default NotFoundPage;
