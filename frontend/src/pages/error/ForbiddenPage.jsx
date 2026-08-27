import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../features/auth/hooks/useAuth';
import { ROLE_LABELS } from '../../constants/roles';
import { Button } from '../../components/common/Button';
import { ShieldAlert, Home, LogOut, Shield } from 'lucide-react';

export function ForbiddenPage() {
  const { user, isSuperAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const primaryRole = user?.roles ? Array.from(user.roles)[0] : null;
  const roleLabel = primaryRole ? ROLE_LABELS[primaryRole] || primaryRole : 'User';

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true, state: {} });
  };

  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center text-center p-6 animate-in fade-in duration-200">
      <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-amber-50 text-amber-600 mb-4 ring-8 ring-amber-50/50">
        <ShieldAlert className="h-8 w-8" />
      </div>

      <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">403</h1>
      <p className="mt-2 text-base font-semibold text-slate-800">Access Restricted</p>

      {user && (
        <div className="mt-2 px-3 py-1.5 rounded-lg bg-slate-100 border border-slate-200 text-xs text-slate-700 font-medium inline-block">
          Logged in as: <strong className="font-mono">@{user.username}</strong> ({roleLabel})
        </div>
      )}

      <p className="mt-2 max-w-sm text-xs sm:text-sm text-slate-500">
        {isSuperAdmin
          ? 'This is a tenant-scoped operation. As a Super Admin, your tools are in the Platform Dashboard.'
          : 'Your account does not have permission to access this resource. Please contact your organization administrator.'}
      </p>

      <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
        {isSuperAdmin ? (
          <Link to="/super-admin">
            <Button variant="primary" leftIcon={Shield}>
              Go to Platform Dashboard
            </Button>
          </Link>
        ) : (
          <Link to="/dashboard">
            <Button variant="primary" leftIcon={Home}>
              Go to Operations Dashboard
            </Button>
          </Link>
        )}

        <Button
          variant="outline"
          leftIcon={LogOut}
          onClick={handleLogout}
          className="text-slate-600 hover:text-red-600"
        >
          Sign Out / Switch Account
        </Button>
      </div>
    </div>
  );
}

export default ForbiddenPage;
