import React from 'react';
import { Outlet, useLocation, Link } from 'react-router-dom';
import { ShieldCheck, CheckCircle2, TrendingUp, Users } from 'lucide-react';

export function AuthLayout() {
  const location = useLocation();
  const isRegister = location.pathname.startsWith('/register') || location.pathname.startsWith('/create-organization');

  return (
    <div className="min-h-screen bg-slate-950 py-10 px-4 sm:px-6 lg:px-8 flex flex-col justify-center items-center relative overflow-y-auto">
      {/* Background Decorative Gradients */}
      <div className="absolute -top-40 -right-40 w-96 h-96 bg-brand-500/10 rounded-full blur-3xl pointer-events-none" />
      <div className="absolute -bottom-40 -left-40 w-96 h-96 bg-amber-500/10 rounded-full blur-3xl pointer-events-none" />

      {/* Brand Header */}
      <div className="w-full text-center mb-6 z-10">
        <Link to="/login" className="inline-flex items-center gap-2.5 group">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-600 text-white shadow-glow group-hover:scale-105 transition-transform">
            <ShieldCheck className="h-6 w-6" />
          </div>
          <div className="text-left">
            <span className="text-xl font-black text-white tracking-tight block">
              Poultry<span className="text-brand-400">Saas</span>
            </span>
            <span className="text-[10px] uppercase font-bold tracking-widest text-slate-400 block -mt-1">
              Cloud Operations
            </span>
          </div>
        </Link>
      </div>

      {/* Content Container (dynamically sized based on view) */}
      <div className={`w-full z-10 transition-all duration-200 ${isRegister ? 'max-w-2xl' : 'max-w-md'}`}>
        <div className="bg-white py-8 px-6 sm:px-10 shadow-2xl rounded-2xl border border-slate-100/90">
          <Outlet />
        </div>

        {/* Security & Reliability Footer Badges */}
        <div className="mt-6 flex flex-wrap items-center justify-center gap-6 text-center text-xs text-slate-400">
          <div className="flex items-center gap-1.5">
            <CheckCircle2 className="h-3.5 w-3.5 text-brand-400" />
            <span>Multi-Tenant Cloud</span>
          </div>
          <div className="flex items-center gap-1.5">
            <TrendingUp className="h-3.5 w-3.5 text-brand-400" />
            <span>Live JPA Ledgers</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Users className="h-3.5 w-3.5 text-brand-400" />
            <span>Role-Secured</span>
          </div>
        </div>
      </div>
    </div>
  );
}

export default AuthLayout;
