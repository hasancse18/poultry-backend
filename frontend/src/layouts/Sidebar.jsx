import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../features/auth/hooks/useAuth';
import { NAVIGATION_ITEMS } from '../constants/navigation';
import { ShieldCheck, X } from 'lucide-react';
import { cn } from '../utils/cn';

export function Sidebar({ isMobile = false, onClose }) {
  const { hasAnyRole, user } = useAuth();

  // Filter nav items based on authenticated user's assigned roles
  const visibleNavItems = NAVIGATION_ITEMS.filter((item) =>
    hasAnyRole(item.roles)
  );

  return (
    <aside
      className={cn(
        'flex flex-col h-full bg-slate-900 text-slate-300 border-r border-slate-800 select-none',
        isMobile ? 'w-72' : 'w-64'
      )}
    >
      {/* Brand Header */}
      <div className="flex h-16 items-center justify-between px-6 border-b border-slate-800">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-600 text-white font-bold shadow-glow">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <span className="font-bold text-white tracking-tight text-base">
              Poultry<span className="text-brand-400">Saas</span>
            </span>
            <span className="block text-[10px] uppercase font-semibold text-slate-400 tracking-wider">
              Management Cloud
            </span>
          </div>
        </div>

        {isMobile && (
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
            aria-label="Close navigation"
          >
            <X className="h-5 w-5" />
          </button>
        )}
      </div>

      {/* Navigation Links */}
      <div className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
        <div className="px-3 pb-2 text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
          Main Menu
        </div>
        {visibleNavItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.path}
              to={item.path}
              onClick={isMobile ? onClose : undefined}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all duration-150 group',
                  isActive
                    ? 'bg-brand-600 text-white font-semibold shadow-sm'
                    : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800/60'
                )
              }
            >
              {({ isActive }) => (
                <>
                  <Icon
                    className={cn(
                      'h-4 w-4 shrink-0 transition-colors',
                      isActive
                        ? 'text-white'
                        : 'text-slate-400 group-hover:text-slate-200'
                    )}
                  />
                  <span>{item.title}</span>
                </>
              )}
            </NavLink>
          );
        })}
      </div>

      {/* Sidebar Footer / User Context Summary */}
      {user && (
        <div className="p-4 border-t border-slate-800 bg-slate-950/40">
          <div className="flex items-center gap-3">
            <div className="flex h-8 w-8 items-center justify-center rounded-full bg-slate-800 text-brand-400 font-semibold text-xs ring-1 ring-slate-700">
              {user.username?.charAt(0).toUpperCase() || 'U'}
            </div>
            <div className="flex-1 min-w-0">
              <p className="text-xs font-medium text-white truncate">
                {user.fullName || user.username}
              </p>
              <p className="text-[11px] text-slate-400 truncate">
                {user.email || (user.roles ? Array.from(user.roles).join(', ') : 'User')}
              </p>
            </div>
          </div>
        </div>
      )}
    </aside>
  );
}

export default Sidebar;
