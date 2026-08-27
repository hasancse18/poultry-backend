import React from 'react';
import { useAuth } from '../../features/auth/hooks/useAuth';
import {
  Layers,
  Users,
  FileText,
  TrendingUp,
  CheckCircle,
  Building,
  ArrowUpRight,
  Boxes,
} from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/common/Card';
import { Badge } from '../../components/common/Badge';
import { Link } from 'react-router-dom';

export function DashboardOverviewPage() {
  const { user } = useAuth();

  const userRole = user?.roles ? Array.from(user.roles)[0] || 'USER' : 'USER';

  return (
    <div className="space-y-6">
      {/* Top Banner / Welcome */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4 bg-gradient-to-r from-slate-900 to-slate-800 text-white rounded-2xl p-6 sm:p-8 shadow-lg border border-slate-700">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="text-xs uppercase font-bold tracking-wider text-brand-400 bg-brand-950/60 px-2.5 py-0.5 rounded-full border border-brand-800/60">
              {userRole} Workspace
            </span>
            {user?.organizationId && (
              <span className="text-xs text-slate-300 flex items-center gap-1">
                <Building className="h-3.5 w-3.5" /> Org #{user.organizationId}
              </span>
            )}
          </div>
          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
            Welcome back, {user?.fullName || user?.username || 'Operator'}
          </h1>
          <p className="text-sm text-slate-300 max-w-xl">
            Poultry operations cloud is active. Real-time multi-tenant ledger and batch distribution are synchronized.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className="flex items-center gap-2 px-4 py-2 rounded-xl bg-slate-800/80 border border-slate-700 text-xs">
            <div className="h-2.5 w-2.5 rounded-full bg-emerald-400 animate-pulse" />
            <span className="text-slate-200 font-medium">Backend: Connected</span>
          </div>
        </div>
      </div>

      {/* Metric Cards Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-6">
        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5 flex items-center justify-between">
            <div className="space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Active Batches
              </p>
              <p className="text-2xl font-bold text-slate-900">12</p>
              <p className="text-xs text-emerald-600 font-medium flex items-center gap-0.5">
                <TrendingUp className="h-3 w-3" /> In Lifecycle
              </p>
            </div>
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-brand-50 text-brand-600">
              <Layers className="h-6 w-6" />
            </div>
          </CardContent>
        </Card>

        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5 flex items-center justify-between">
            <div className="space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Registered Farmers
              </p>
              <p className="text-2xl font-bold text-slate-900">48</p>
              <p className="text-xs text-slate-500">Under Management</p>
            </div>
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-sky-50 text-sky-600">
              <Users className="h-6 w-6" />
            </div>
          </CardContent>
        </Card>

        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5 flex items-center justify-between">
            <div className="space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Feed Vouchers
              </p>
              <p className="text-2xl font-bold text-slate-900">186</p>
              <p className="text-xs text-amber-600 font-medium">Reconciled</p>
            </div>
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-amber-50 text-amber-600">
              <FileText className="h-6 w-6" />
            </div>
          </CardContent>
        </Card>

        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5 flex items-center justify-between">
            <div className="space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Stock Points
              </p>
              <p className="text-2xl font-bold text-slate-900">8</p>
              <p className="text-xs text-brand-600 font-medium">Company & Dealer</p>
            </div>
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-purple-50 text-purple-600">
              <Boxes className="h-6 w-6" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Quick Navigation / Module Status */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="lg:col-span-2">
          <CardHeader>
            <div className="flex items-center justify-between">
              <div>
                <CardTitle>Core Domain Modules</CardTitle>
                <p className="text-xs text-slate-500 mt-0.5">
                  Pre-configured endpoints ready for Phase 1 feature consumption
                </p>
              </div>
              <Badge variant="brand" size="sm">Phase 0 Architecture Ready</Badge>
            </div>
          </CardHeader>
          <CardContent className="p-0">
            <div className="divide-y divide-slate-100">
              {[
                { name: 'Batches & Daily Records', path: '/batches', desc: 'Manage farmer chick placements, mortality, feed intake, and logs', status: 'Ready' },
                { name: 'Vouchers & Distribution', path: '/vouchers', desc: 'Feed/Medicine vouchers, 2-step confirmation and stock ledger update', status: 'Ready' },
                { name: 'Farmer Ledger & Payments', path: '/farmers', desc: 'Real-time debits/credits, running balance, reversal audit log', status: 'Ready' },
                { name: 'Sale Lots & Broker Reconciliation', path: '/sale-lots', desc: 'Bird sale records, weight calculations, broker allocations', status: 'Ready' },
                { name: 'Inventory & Stock Points', path: '/inventory', desc: 'Purchases, transfers, adjustments, stock point balances', status: 'Ready' },
              ].map((module, i) => (
                <div key={i} className="p-4 flex items-center justify-between hover:bg-slate-50/70 transition-colors">
                  <div className="space-y-0.5">
                    <Link to={module.path} className="text-sm font-semibold text-slate-800 hover:text-brand-600 flex items-center gap-1">
                      {module.name}
                      <ArrowUpRight className="h-3.5 w-3.5 opacity-60" />
                    </Link>
                    <p className="text-xs text-slate-500">{module.desc}</p>
                  </div>
                  <Badge variant="success" size="sm">{module.status}</Badge>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>

        {/* Backend & Security Summary */}
        <Card>
          <CardHeader>
            <CardTitle>Architecture Status</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex items-start gap-3 text-xs text-slate-600">
              <CheckCircle className="h-4 w-4 text-emerald-500 shrink-0 mt-0.5" />
              <div>
                <strong className="text-slate-800 block">Axios REST Client</strong>
                Configured with JWT Bearer interceptor &amp; centralized error mapping.
              </div>
            </div>

            <div className="flex items-start gap-3 text-xs text-slate-600">
              <CheckCircle className="h-4 w-4 text-emerald-500 shrink-0 mt-0.5" />
              <div>
                <strong className="text-slate-800 block">TanStack Query</strong>
                Query cache initialized with 5-minute stale times and 4xx smart retries.
              </div>
            </div>

            <div className="flex items-start gap-3 text-xs text-slate-600">
              <CheckCircle className="h-4 w-4 text-emerald-500 shrink-0 mt-0.5" />
              <div>
                <strong className="text-slate-800 block">React Hook Form + Zod</strong>
                Form schemas aligned with backend Jakarta validation constraints.
              </div>
            </div>

            <div className="flex items-start gap-3 text-xs text-slate-600">
              <CheckCircle className="h-4 w-4 text-emerald-500 shrink-0 mt-0.5" />
              <div>
                <strong className="text-slate-800 block">Role-Based Guarding</strong>
                Protected and Public routes guarding authenticated scopes.
              </div>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}

export default DashboardOverviewPage;
