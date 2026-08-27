import React from 'react';
import { useParams, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import {
  Building2,
  Store,
  Phone,
  MapPin,
  FileText,
  CreditCard,
  Calendar,
  Edit2,
  ArrowLeft,
  Users,
  Plus,
  Eye,
  ShieldCheck,
} from 'lucide-react';

export function DealerDetailsPage() {
  const { id } = useParams();
  const { isOrgAdmin, isManager, isDealer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  // Fetch Dealer details
  const {
    data: dealer,
    isLoading: isDealerLoading,
    isError: isDealerError,
    error: dealerError,
    refetch: refetchDealer,
  } = useQuery({
    queryKey: ['dealer-detail', id],
    queryFn: () => dealerService.get(id),
    enabled: !!id,
  });

  // Fetch Related Farmers assigned to this dealer
  const {
    data: farmersData,
    isLoading: isFarmersLoading,
    refetch: refetchFarmers,
  } = useQuery({
    queryKey: ['dealer-farmers', id],
    queryFn: () => farmerService.list({ dealerId: id, size: 50 }),
    enabled: !!id,
  });

  const farmers = farmersData?.content || [];

  if (isDealerLoading) {
    return <LoadingState message="Loading dealer profile and assigned farmers..." />;
  }

  if (isDealerError) {
    return (
      <ErrorState
        title="Failed to Load Dealer"
        message={dealerError?.message || 'Could not fetch dealer details from server.'}
        onRetry={refetchDealer}
      />
    );
  }

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Breadcrumb Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/dealers">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Dealers">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs uppercase font-bold tracking-wider text-brand-600 bg-brand-50 px-2 py-0.5 rounded-full border border-brand-200">
                Dealer ID #{dealer.id}
              </span>
              <Badge variant={dealer.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                {dealer.status}
              </Badge>
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight mt-1">
              {dealer.name}
            </h1>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          {canManage && (
            <Link to={`/dealers/${dealer.id}/edit`}>
              <Button variant="outline" size="md" leftIcon={Edit2}>
                Edit Profile
              </Button>
            </Link>
          )}

          {canManage && (
            <Link to={`/farmers/new?dealerId=${dealer.id}`}>
              <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
                Assign New Farmer
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Main Profile Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left 2 Cols: Detailed Information */}
        <div className="lg:col-span-2 space-y-6">
          <Card>
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Store className="h-4 w-4 text-brand-600" />
                Enterprise &amp; Contact Information
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-4 text-sm">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-100 space-y-1">
                  <span className="text-xs font-semibold text-slate-400 block">Shop / Trade Name</span>
                  <span className="font-bold text-slate-900 text-base">
                    {dealer.shopName || '—'}
                  </span>
                </div>

                <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-100 space-y-1">
                  <span className="text-xs font-semibold text-slate-400 block">Credit Limit Allowance</span>
                  <span className="font-bold font-mono text-emerald-700 text-base">
                    ৳{Number(dealer.creditLimit || 0).toLocaleString(undefined, {
                      minimumFractionDigits: 2,
                      maximumFractionDigits: 2,
                    })}
                  </span>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
                <div className="flex items-center gap-3 text-slate-700">
                  <Phone className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">Phone Number</span>
                    <span className="font-medium">{dealer.phone || '—'}</span>
                  </div>
                </div>

                <div className="flex items-center gap-3 text-slate-700">
                  <FileText className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">National ID / NID</span>
                    <span className="font-mono font-medium">{dealer.nid || '—'}</span>
                  </div>
                </div>
              </div>

              <div className="pt-2 border-t border-slate-100 flex items-start gap-3 text-slate-700">
                <MapPin className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div>
                  <span className="text-xs text-slate-400 block">Business Address</span>
                  <span className="font-medium">{dealer.address || '—'}</span>
                </div>
              </div>
            </CardContent>
          </Card>

          {/* Related Farmers List */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
              <CardTitle className="text-base flex items-center gap-2">
                <Users className="h-4 w-4 text-brand-600" />
                Assigned Farmers ({farmers.length})
              </CardTitle>

              {canManage && (
                <Link to={`/farmers/new?dealerId=${dealer.id}`}>
                  <Button variant="ghost" size="sm" leftIcon={Plus} className="text-brand-600 hover:text-brand-700">
                    Add Farmer
                  </Button>
                </Link>
              )}
            </CardHeader>

            {isFarmersLoading ? (
              <LoadingState message="Loading assigned farmers..." />
            ) : farmers.length === 0 ? (
              <EmptyState
                icon={Users}
                title="No Farmers Assigned"
                description="This dealer currently has no farmers assigned to their distribution network."
                actionLabel={canManage ? 'Assign First Farmer' : undefined}
                onAction={canManage ? () => (window.location.href = `/farmers/new?dealerId=${dealer.id}`) : undefined}
              />
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Farmer Name</Th>
                      <Th>Contact Phone</Th>
                      <Th>Village / Location</Th>
                      <Th>Status</Th>
                      <Th className="text-right">Action</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {farmers.map((farmer) => (
                      <Tr key={farmer.id}>
                        <Td>
                          <div className="font-semibold text-slate-900">{farmer.name}</div>
                          {farmer.nid && (
                            <div className="text-[11px] font-mono text-slate-400">NID: {farmer.nid}</div>
                          )}
                        </Td>
                        <Td>
                          <div className="text-xs text-slate-700 font-medium">{farmer.phone || '—'}</div>
                        </Td>
                        <Td>
                          <div className="text-xs text-slate-600">{farmer.village || farmer.address || '—'}</div>
                        </Td>
                        <Td>
                          <Badge variant={farmer.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                            {farmer.status}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          <Link to={`/farmers/${farmer.id}`}>
                            <Button variant="ghost" size="sm" className="h-8 w-8 p-0" title="View farmer">
                              <Eye className="h-4 w-4 text-slate-600" />
                            </Button>
                          </Link>
                        </Td>
                      </Tr>
                    ))}
                  </Tbody>
                </Table>
              </div>
            )}
          </Card>
        </div>

        {/* Right 1 Col: Metadata & Tenant Context */}
        <div className="space-y-6">
          {/* Login Credentials Card */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <ShieldCheck className="h-4 w-4 text-brand-600" />
                Portal Login Access
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-3.5 text-xs text-slate-600">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Username</span>
                <span className="font-bold text-slate-900 font-mono">
                  {dealer.username ? `@${dealer.username}` : '—'}
                </span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Account Status</span>
                <Badge variant={dealer.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                  {dealer.status}
                </Badge>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-slate-400">Email</span>
                <span className="font-medium text-slate-700">{dealer.email || '—'}</span>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Building2 className="h-4 w-4 text-brand-600" />
                Tenant Registry Context
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-3.5 text-xs text-slate-600">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Organization Context</span>
                <span className="font-semibold text-slate-900">Tenant #{dealer.organizationId}</span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Total Network Farmers</span>
                <span className="font-bold text-brand-700 font-mono text-sm">{farmers.length}</span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Created At</span>
                <span className="font-medium text-slate-700">
                  {dealer.createdAt ? new Date(dealer.createdAt).toLocaleDateString() : '—'}
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-slate-400">Last Modified</span>
                <span className="font-medium text-slate-700">
                  {dealer.updatedAt ? new Date(dealer.updatedAt).toLocaleDateString() : '—'}
                </span>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}

export default DealerDetailsPage;
