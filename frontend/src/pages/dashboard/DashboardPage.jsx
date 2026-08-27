import React from 'react';
import { useAuth } from '../../features/auth/hooks/useAuth';
import { ROLE_LABELS } from '../../constants/roles';
import { SummaryCards } from '../../features/dashboard/components/SummaryCards';
import { QuickActions } from '../../features/dashboard/components/QuickActions';
import { RecentTransactions } from '../../features/dashboard/components/RecentTransactions';
import { RecentPayments } from '../../features/dashboard/components/RecentPayments';
import { InventorySummary } from '../../features/dashboard/components/InventorySummary';
import { SalesSummary } from '../../features/dashboard/components/SalesSummary';
import { OutstandingSummary } from '../../features/dashboard/components/OutstandingSummary';
import { Building, ShieldCheck, Activity } from 'lucide-react';

export function DashboardPage() {
  const { user } = useAuth();

  const primaryRole = user?.roles ? Array.from(user.roles)[0] : null;
  const roleLabel = primaryRole ? ROLE_LABELS[primaryRole] || primaryRole : 'Operator';

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Banner / Tenant Workspace Header */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4 bg-gradient-to-r from-slate-900 via-slate-900 to-slate-800 text-white rounded-2xl p-6 sm:p-7 shadow-lg border border-slate-800">
        <div className="space-y-1.5">
          <div className="flex items-center gap-2">
            <span className="text-xs uppercase font-bold tracking-wider text-brand-400 bg-brand-950/80 px-2.5 py-0.5 rounded-full border border-brand-800/80">
              {roleLabel} Workspace
            </span>
            {user?.organizationId ? (
              <span className="text-xs text-slate-300 flex items-center gap-1">
                <Building className="h-3.5 w-3.5 text-slate-400" />
                Tenant Org #{user.organizationId}
              </span>
            ) : (
              <span className="text-xs text-slate-300 flex items-center gap-1">
                <ShieldCheck className="h-3.5 w-3.5 text-brand-400" />
                Multi-Tenant Root
              </span>
            )}
          </div>

          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
            Operations Dashboard
          </h1>

          <p className="text-xs sm:text-sm text-slate-400 max-w-2xl">
            Live poultry batch tracking, distribution vouchers, stock point balances, and authoritative financial ledgers.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className="flex items-center gap-2 px-3.5 py-2 rounded-xl bg-slate-800/90 border border-slate-700 text-xs">
            <Activity className="h-3.5 w-3.5 text-emerald-400 animate-pulse" />
            <span className="text-slate-200 font-medium font-mono">
              /api/v1/ REST Live
            </span>
          </div>
        </div>
      </div>

      {/* 1. Summary Metric Cards */}
      <SummaryCards />

      {/* 2. Authorized Quick Actions */}
      <QuickActions />

      {/* 3. Main Dashboard Grid - Row 1 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <RecentTransactions />
        <SalesSummary />
      </div>

      {/* 4. Main Dashboard Grid - Row 2 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <InventorySummary />
        <OutstandingSummary />
      </div>

      {/* 5. Main Dashboard Grid - Row 3 */}
      <div className="grid grid-cols-1 gap-6">
        <RecentPayments />
      </div>
    </div>
  );
}

export default DashboardPage;
