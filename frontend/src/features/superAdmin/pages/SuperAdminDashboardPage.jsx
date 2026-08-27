import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { organizationService } from '../../../services/organizationService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatDate } from '../../../utils/formatters';
import {
  Building2,
  CheckCircle2,
  XCircle,
  Plus,
  ArrowUpRight,
  Shield,
  RefreshCw,
  AlertCircle,
} from 'lucide-react';
import { Link } from 'react-router-dom';

export function SuperAdminDashboardPage() {
  const totalOrgsQuery = useQuery({
    queryKey: ['super-admin', 'orgs-total'],
    queryFn: () => organizationService.list({ page: 0, size: 1 }),
  });

  const activeOrgsQuery = useQuery({
    queryKey: ['super-admin', 'orgs-active'],
    queryFn: () => organizationService.list({ status: 'ACTIVE', page: 0, size: 1 }),
  });

  const inactiveOrgsQuery = useQuery({
    queryKey: ['super-admin', 'orgs-inactive'],
    queryFn: () => organizationService.list({ status: 'INACTIVE', page: 0, size: 1 }),
  });

  const recentOrgsQuery = useQuery({
    queryKey: ['super-admin', 'orgs-recent'],
    queryFn: () => organizationService.list({ page: 0, size: 5, sort: 'createdAt,desc' }),
  });

  const totalOrgs = totalOrgsQuery.data?.totalElements ?? null;
  const activeOrgs = activeOrgsQuery.data?.totalElements ?? null;
  const inactiveOrgs = inactiveOrgsQuery.data?.totalElements ?? null;
  const recentOrgs = recentOrgsQuery.data?.content || [];

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Platform Header */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4 bg-gradient-to-r from-slate-900 via-slate-900 to-slate-800 text-white rounded-2xl p-6 sm:p-7 shadow-lg border border-slate-800">
        <div className="space-y-1.5">
          <div className="flex items-center gap-2">
            <span className="text-xs uppercase font-bold tracking-wider text-amber-400 bg-amber-950/80 px-2.5 py-0.5 rounded-full border border-amber-800/80 flex items-center gap-1">
              <Shield className="h-3.5 w-3.5" /> Super Admin Platform Scope
            </span>
          </div>

          <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
            Platform Administration
          </h1>

          <p className="text-xs sm:text-sm text-slate-400 max-w-2xl">
            Multi-tenant organization registry, automatic initial administrator onboarding, and tenant isolation governance.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <Link to="/super-admin/organizations/new">
            <Button variant="primary" size="md" leftIcon={Plus} className="shadow-md">
              Create Organization
            </Button>
          </Link>
        </div>
      </div>

      {/* Platform Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 sm:gap-6">
        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5">
            <div className="flex items-center justify-between">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Total Organizations
              </p>
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-700">
                <Building2 className="h-5 w-5" />
              </div>
            </div>
            <div className="mt-3">
              {totalOrgsQuery.isLoading ? (
                <div className="h-8 w-16 bg-slate-200 animate-pulse rounded my-1" />
              ) : totalOrgsQuery.isError ? (
                <span className="text-xs text-red-500 font-medium">Error loading</span>
              ) : (
                <p className="text-3xl font-bold text-slate-900 tracking-tight">
                  {totalOrgs !== null ? totalOrgs : '0'}
                </p>
              )}
            </div>
            <div className="mt-3 pt-2 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
              GET /api/v1/organizations
            </div>
          </CardContent>
        </Card>

        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5">
            <div className="flex items-center justify-between">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Active Tenants
              </p>
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700">
                <CheckCircle2 className="h-5 w-5" />
              </div>
            </div>
            <div className="mt-3">
              {activeOrgsQuery.isLoading ? (
                <div className="h-8 w-16 bg-slate-200 animate-pulse rounded my-1" />
              ) : activeOrgsQuery.isError ? (
                <span className="text-xs text-red-500 font-medium">Error loading</span>
              ) : (
                <p className="text-3xl font-bold text-emerald-600 tracking-tight">
                  {activeOrgs !== null ? activeOrgs : '0'}
                </p>
              )}
            </div>
            <div className="mt-3 pt-2 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
              Status: ACTIVE
            </div>
          </CardContent>
        </Card>

        <Card hover className="relative overflow-hidden">
          <CardContent className="p-5">
            <div className="flex items-center justify-between">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Inactive / Suspended
              </p>
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-slate-100 text-slate-600">
                <XCircle className="h-5 w-5" />
              </div>
            </div>
            <div className="mt-3">
              {inactiveOrgsQuery.isLoading ? (
                <div className="h-8 w-16 bg-slate-200 animate-pulse rounded my-1" />
              ) : inactiveOrgsQuery.isError ? (
                <span className="text-xs text-red-500 font-medium">Error loading</span>
              ) : (
                <p className="text-3xl font-bold text-slate-700 tracking-tight">
                  {inactiveOrgs !== null ? inactiveOrgs : '0'}
                </p>
              )}
            </div>
            <div className="mt-3 pt-2 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
              Status: INACTIVE
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Recent Organizations Table */}
      <Card>
        <CardHeader className="p-5 flex flex-row items-center justify-between space-y-0">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-100 text-slate-700">
              <Building2 className="h-4 w-4" />
            </div>
            <div>
              <CardTitle>Recent Organizations</CardTitle>
              <p className="text-xs text-slate-500">Latest business units provisioned on the platform</p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={() => recentOrgsQuery.refetch()}
              className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
              title="Refresh organizations"
            >
              <RefreshCw className="h-3.5 w-3.5" />
            </button>
            <Link to="/super-admin/organizations">
              <Button variant="ghost" size="sm" className="text-xs gap-1 text-brand-600">
                View All <ArrowUpRight className="h-3.5 w-3.5" />
              </Button>
            </Link>
          </div>
        </CardHeader>

        <CardContent className="p-0">
          {recentOrgsQuery.isError ? (
            <div className="p-6 text-center space-y-2">
              <AlertCircle className="h-6 w-6 text-red-500 mx-auto" />
              <p className="text-xs font-medium text-red-600">
                {recentOrgsQuery.error?.message || 'Failed to load organizations'}
              </p>
              <Button variant="outline" size="sm" onClick={() => recentOrgsQuery.refetch()}>
                Retry
              </Button>
            </div>
          ) : (
            <TableContainer className="border-none shadow-none rounded-none">
              <TableHeader>
                <TableRow hover={false}>
                  <TableHead>Org Code</TableHead>
                  <TableHead>Organization Name</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Initial Admin</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Created Date</TableHead>
                  <TableHead align="right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {recentOrgsQuery.isLoading ? (
                  <TableLoading colSpan={7} rows={4} />
                ) : recentOrgs.length === 0 ? (
                  <TableEmpty
                    colSpan={7}
                    message="No organizations provisioned yet. Click 'Create Organization' to get started."
                  />
                ) : (
                  recentOrgs.map((org) => (
                    <TableRow key={org.id}>
                      <TableCell className="font-mono font-semibold text-xs text-brand-700">
                        {org.code}
                      </TableCell>
                      <TableCell className="text-xs font-medium text-slate-900">
                        {org.name}
                      </TableCell>
                      <TableCell>
                        <Badge
                          variant={org.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}
                          size="sm"
                        >
                          {org.type === 'POULTRY_COMPANY' ? 'Company' : 'Dealer Org'}
                        </Badge>
                      </TableCell>
                      <TableCell className="font-mono text-xs text-slate-600">
                        {org.adminUsername ? `@${org.adminUsername}` : '—'}
                      </TableCell>
                      <TableCell>
                        <Badge
                          variant={org.status === 'ACTIVE' ? 'success' : 'danger'}
                          size="sm"
                        >
                          {org.status}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-xs text-slate-500">
                        {formatDate(org.createdAt)}
                      </TableCell>
                      <TableCell align="right">
                        <Link to={`/super-admin/organizations/${org.id}`}>
                          <Button variant="outline" size="sm" className="h-7 text-xs px-2.5">
                            Manage
                          </Button>
                        </Link>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </TableContainer>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export default SuperAdminDashboardPage;
