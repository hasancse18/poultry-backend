import React from 'react';
import { useAuth } from '../../features/auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/common/Card';
import { Badge } from '../../components/common/Badge';
import { ROLE_LABELS } from '../../constants/roles';
import { Building, ShieldCheck, Users, Mail, Phone, Calendar, Info } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Button } from '../../components/common/Button';

export function OrganizationProfilePage() {
  const { user, isSuperAdmin, isOrgAdmin } = useAuth();

  return (
    <div className="max-w-4xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
          Organization Profile
        </h1>
        <p className="text-xs sm:text-sm text-slate-500">
          Tenant identity, governance, and organizational membership
        </p>
      </div>

      {/* Main Tenant Details Card */}
      <Card>
        <CardHeader className="p-5 flex flex-row items-center justify-between space-y-0">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-700">
              <Building className="h-5 w-5" />
            </div>
            <div>
              <CardTitle>Tenant Business Unit</CardTitle>
              <p className="text-xs text-slate-500">
                {user?.organizationId
                  ? `Active Tenant ID: #${user.organizationId}`
                  : 'Platform Root Administration'}
              </p>
            </div>
          </div>

          <Badge variant="brand" size="md">
            {isSuperAdmin ? 'Platform Root' : `Tenant #${user?.organizationId}`}
          </Badge>
        </CardHeader>

        <CardContent className="p-5 pt-0 space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
            <div className="p-4 rounded-xl bg-slate-50 border border-slate-200/80 space-y-1">
              <span className="text-slate-400 font-medium block">Organization ID</span>
              <p className="font-mono font-bold text-slate-900 text-base">
                {user?.organizationId ? `#${user.organizationId}` : 'None (Super Admin Root)'}
              </p>
            </div>

            <div className="p-4 rounded-xl bg-slate-50 border border-slate-200/80 space-y-1">
              <span className="text-slate-400 font-medium block">Your Organization Roles</span>
              <div className="flex flex-wrap gap-1.5 mt-1">
                {user?.roles &&
                  Array.from(user.roles).map((r) => (
                    <Badge key={r} variant="brand" size="sm">
                      {ROLE_LABELS[r] || r}
                    </Badge>
                  ))}
              </div>
            </div>
          </div>

          {/* User Profile in Org */}
          <div className="p-4 rounded-xl bg-white border border-slate-200 space-y-3 text-xs">
            <h4 className="font-bold text-slate-900 uppercase tracking-wider text-[11px] text-brand-700">
              Active Member Details
            </h4>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              <div>
                <span className="text-slate-400 block">Username:</span>
                <span className="font-mono font-bold text-slate-900">@{user?.username}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Full Name:</span>
                <span className="font-medium text-slate-900">{user?.fullName || '—'}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Email:</span>
                <span className="text-slate-800">{user?.email || '—'}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Phone:</span>
                <span className="text-slate-800">{user?.phone || '—'}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Account Status:</span>
                <Badge variant={user?.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                  {user?.status}
                </Badge>
              </div>
            </div>
          </div>

          {/* Platform Governance Notice */}
          <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-600 space-y-2">
            <div className="flex items-center gap-2 font-semibold text-slate-800">
              <Info className="h-4 w-4 text-brand-600 shrink-0" />
              <span>Multi-Tenant Security &amp; Isolation Notice</span>
            </div>
            <p className="text-slate-500">
              All inventory, vouchers, batches, ledgers, and transactions are strictly isolated to Organization #{user?.organizationId}. Cross-tenant modifications and organization legal code changes are governed by Platform Super Administrators.
            </p>
            {isOrgAdmin && (
              <div className="pt-2">
                <Link to="/organization/users">
                  <Button variant="outline" size="sm" leftIcon={Users}>
                    Manage Organization Users
                  </Button>
                </Link>
              </div>
            )}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

export default OrganizationProfilePage;
