import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../features/auth/hooks/useAuth';
import { Menu, LogOut, Building, User, Shield, KeyRound } from 'lucide-react';
import { Badge } from '../components/common/Badge';
import { ROLE_LABELS } from '../constants/roles';
import { ChangePasswordModal } from '../features/auth/components/ChangePasswordModal';

export function TopNav({ onMenuToggle }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [isPasswordModalOpen, setIsPasswordModalOpen] = useState(false);

  const primaryRole = user?.roles ? Array.from(user.roles)[0] : null;
  const roleLabel = primaryRole ? ROLE_LABELS[primaryRole] || primaryRole : 'User';

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true, state: {} });
  };

  return (
    <header className="h-16 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between sticky top-0 z-30 shadow-subtle">
      {/* Left: Mobile Toggle & Tenant Context */}
      <div className="flex items-center gap-3">
        <button
          onClick={onMenuToggle}
          className="lg:hidden p-2 rounded-lg text-slate-500 hover:bg-slate-100 hover:text-slate-700 transition-colors"
          aria-label="Open sidebar menu"
        >
          <Menu className="h-5 w-5" />
        </button>

        {/* Tenant Organization Indicator */}
        {user?.organizationId ? (
          <div className="flex items-center gap-2 px-2.5 py-1 rounded-lg bg-slate-50 border border-slate-200/80 text-xs text-slate-700 font-medium">
            <Building className="h-3.5 w-3.5 text-slate-400" />
            <span>Organization #{user.organizationId}</span>
          </div>
        ) : (
          <div className="hidden sm:flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-brand-50 border border-brand-200/60 text-xs text-brand-700 font-medium">
            <Shield className="h-3.5 w-3.5" />
            <span>System Platform</span>
          </div>
        )}
      </div>

      {/* Right: User Profile & Actions */}
      <div className="flex items-center gap-2 sm:gap-3">
        {user && (
          <div className="flex items-center gap-3 pl-2 sm:pl-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-100 text-brand-800 font-semibold text-xs ring-2 ring-brand-200">
              <User className="h-4 w-4" />
            </div>

            <div className="hidden md:flex flex-col text-left">
              <div className="flex items-center gap-1.5">
                <span className="text-xs font-semibold text-slate-900 leading-tight">
                  {user.fullName || user.username}
                </span>
                {user.status && (
                  <Badge
                    variant={user.status === 'ACTIVE' ? 'success' : 'danger'}
                    size="sm"
                    className="py-0 px-1.5 text-[10px]"
                  >
                    {user.status}
                  </Badge>
                )}
              </div>
              <span className="text-[11px] text-brand-700 font-medium leading-tight">
                {roleLabel}
              </span>
            </div>
          </div>
        )}

        {/* Change Password Button */}
        <button
          onClick={() => setIsPasswordModalOpen(true)}
          title="Change account password"
          className="flex items-center gap-1.5 px-2.5 py-1.5 text-xs font-medium text-slate-600 hover:text-brand-700 hover:bg-brand-50 rounded-lg transition-colors border border-slate-200/70 hover:border-brand-200 ml-1 sm:ml-2"
        >
          <KeyRound className="h-3.5 w-3.5 text-slate-500" />
          <span className="hidden md:inline">Change Password</span>
        </button>

        {/* Sign Out Button */}
        <button
          onClick={handleLogout}
          title="Sign out of your account"
          className="flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-slate-600 hover:text-red-600 hover:bg-red-50 rounded-lg transition-colors border border-slate-200/70 hover:border-red-200"
        >
          <LogOut className="h-3.5 w-3.5" />
          <span className="hidden sm:inline">Sign Out</span>
        </button>
      </div>

      {/* Change Password Modal */}
      <ChangePasswordModal
        isOpen={isPasswordModalOpen}
        onClose={() => setIsPasswordModalOpen(false)}
      />
    </header>
  );
}

export default TopNav;
