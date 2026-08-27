import React from 'react';
import { useParams, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { batchService } from '../../../services/batchService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Badge } from '../../../components/common/Badge';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { ChangePasswordModal } from '../../auth/components/ChangePasswordModal';
import {
  Users,
  Building2,
  Phone,
  MapPin,
  FileText,
  ArrowLeft,
  Edit,
  ShieldCheck,
  CreditCard,
  Receipt,
  ExternalLink,
  Store,
  KeyRound,
  Layers,
  Plus,
} from 'lucide-react';

export function FarmerDetailsPage() {
  const { id } = useParams();
  const { user, isOrgAdmin, isManager, isDealer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;
  const [isPasswordModalOpen, setIsPasswordModalOpen] = React.useState(false);

  // Fetch Farmer details
  const {
    data: farmer,
    isLoading: isFarmerLoading,
    isError: isFarmerError,
    error: farmerError,
    refetch: refetchFarmer,
  } = useQuery({
    queryKey: ['farmer-detail', id],
    queryFn: () => farmerService.get(id),
    enabled: !!id,
  });

  // Fetch Assigned Dealer details
  const { data: assignedDealer, isLoading: isDealerLoading } = useQuery({
    queryKey: ['farmer-assigned-dealer', farmer?.dealerId],
    queryFn: () => dealerService.get(farmer.dealerId),
    enabled: !!farmer?.dealerId,
  });

  // Fetch Live Outstanding balance
  const { data: outstandingData } = useQuery({
    queryKey: ['farmer-outstanding', id],
    queryFn: () => farmerService.getOutstanding(id),
    enabled: !!id,
  });

  // Fetch Recent Ledger entries
  const { data: ledgerData, isLoading: isLedgerLoading } = useQuery({
    queryKey: ['farmer-ledger-preview', id],
    queryFn: () => farmerService.getLedger(id, { page: 0, size: 5, sort: 'id,desc' }),
    enabled: !!id,
  });

  // Fetch Farmer Batches
  const { data: batchesData, isLoading: isBatchesLoading } = useQuery({
    queryKey: ['farmer-batches-preview', id],
    queryFn: () => batchService.list({ farmerId: id, size: 5 }),
    enabled: !!id,
  });

  const batches = batchesData?.content || [];
  const ledgerEntries = ledgerData?.content || [];

  if (isFarmerLoading) {
    return <LoadingState message="Loading farmer profile and ledger balance..." />;
  }

  if (isFarmerError) {
    return (
      <ErrorState
        title="Failed to Load Farmer"
        message={farmerError?.message || 'Could not fetch farmer details from server.'}
        onRetry={refetchFarmer}
      />
    );
  }

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Breadcrumb Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/farmers">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Farmers">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2.5">
              <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
                {farmer.name}
              </h1>
              <Badge variant={farmer.status === 'ACTIVE' ? 'success' : 'danger'} size="md">
                {farmer.status}
              </Badge>
            </div>
            <p className="text-xs sm:text-sm text-slate-500">
              Registered Farmer Account · Assigned to{' '}
              <strong className="text-slate-800">
                {assignedDealer ? assignedDealer.name : `Dealer #${farmer.dealerId}`}
              </strong>
            </p>
          </div>
        </div>

        {canManage && (
          <Link to={`/farmers/${farmer.id}/edit`}>
            <Button variant="primary" size="md" leftIcon={Edit}>
              Edit Farmer Profile
            </Button>
          </Link>
        )}
      </div>

      {/* Financial Health Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <Card className="p-4 border-l-4 border-l-brand-600 bg-gradient-to-br from-white to-brand-50/20">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Current Outstanding Balance
              </p>
              <h3 className="text-2xl font-black text-slate-900 mt-1 font-mono">
                ৳{Number(outstandingData?.outstandingAmount || outstandingData?.outstandingBalance || 0).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </h3>
              <Link to={`/farmers/${farmer.id}/ledger`} className="text-xs font-semibold text-brand-700 hover:underline mt-1 inline-block">
                Open Full Ledger &rarr;
              </Link>
            </div>
            <div className="p-3 bg-brand-100/60 rounded-xl text-brand-700">
              <CreditCard className="h-6 w-6" />
            </div>
          </div>
        </Card>

        <Card className="p-4 border-l-4 border-l-blue-600 bg-gradient-to-br from-white to-blue-50/20">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Assigned Dealer Enterprise
              </p>
              <h3 className="text-lg font-bold text-slate-900 mt-1 truncate max-w-[200px]" title={assignedDealer?.name || `Dealer #${farmer.dealerId}`}>
                {assignedDealer?.name || `Dealer #${farmer.dealerId}`}
              </h3>
              {assignedDealer?.shopName && (
                <p className="text-xs text-slate-500 truncate">{assignedDealer.shopName}</p>
              )}
            </div>
            <div className="p-3 bg-blue-100/60 rounded-xl text-blue-700">
              <Building2 className="h-6 w-6" />
            </div>
          </div>
        </Card>

        <Card className="p-4 border-l-4 border-l-emerald-600 bg-gradient-to-br from-white to-emerald-50/20">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Portal Login Username
              </p>
              <h3 className="text-lg font-mono font-bold text-slate-900 mt-1">
                {farmer.username ? `@${farmer.username}` : 'No login active'}
              </h3>
              <p className="text-xs text-slate-500">Role: FARMER</p>
            </div>
            <div className="p-3 bg-emerald-100/60 rounded-xl text-emerald-700">
              <ShieldCheck className="h-6 w-6" />
            </div>
          </div>
        </Card>
      </div>

      {/* Main Details & Ledger View */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left 2 Cols: Details & Recent Ledger */}
        <div className="lg:col-span-2 space-y-6">
          {/* Profile Card */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Users className="h-4 w-4 text-brand-600" />
                Farmer Profile &amp; Contact Details
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-4 text-sm">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="flex items-center gap-3 text-slate-700">
                  <Phone className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">Contact Phone</span>
                    <span className="font-medium">{farmer.phone || '—'}</span>
                  </div>
                </div>

                <div className="flex items-center gap-3 text-slate-700">
                  <FileText className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">National ID / NID</span>
                    <span className="font-mono font-medium">{farmer.nid || '—'}</span>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-slate-100">
                <div className="flex items-center gap-3 text-slate-700">
                  <MapPin className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">Village / Farm Location</span>
                    <span className="font-medium">{farmer.village || '—'}</span>
                  </div>
                </div>

                <div className="flex items-center gap-3 text-slate-700">
                  <Building2 className="h-4 w-4 text-slate-400 shrink-0" />
                  <div>
                    <span className="text-xs text-slate-400 block">Assigned Dealer Enterprise</span>
                    <div className="font-semibold text-slate-900 flex items-center gap-1.5">
                      {assignedDealer ? (
                        <Link
                          to={`/dealers/${assignedDealer.id}`}
                          className="text-brand-600 hover:text-brand-700 hover:underline flex items-center gap-1"
                        >
                          {assignedDealer.name} {assignedDealer.shopName ? `(${assignedDealer.shopName})` : ''}
                          <ExternalLink className="h-3 w-3" />
                        </Link>
                      ) : (
                        <span>Dealer #{farmer.dealerId}</span>
                      )}
                    </div>
                    {assignedDealer?.phone && (
                      <span className="text-[11px] text-slate-400 block">Phone: {assignedDealer.phone}</span>
                    )}
                  </div>
                </div>
              </div>

              {farmer.address && (
                <div className="pt-2 border-t border-slate-100 text-slate-700">
                  <span className="text-xs text-slate-400 block">Full Delivery Address</span>
                  <span className="font-medium">{farmer.address}</span>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Active Flock Batches */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
              <CardTitle className="text-base flex items-center gap-2">
                <Layers className="h-4 w-4 text-brand-600" />
                Flock Batches ({batches.length})
              </CardTitle>
              {canManage && (
                <Link to={`/batches/new?farmerId=${farmer.id}`}>
                  <Button variant="outline" size="sm" leftIcon={Plus} className="text-xs font-semibold">
                    Start New Batch
                  </Button>
                </Link>
              )}
            </CardHeader>

            {isBatchesLoading ? (
              <LoadingState message="Loading batches..." />
            ) : batches.length === 0 ? (
              <EmptyState
                icon={Layers}
                title="No Batches Active"
                description="This farmer has no active or past flock batches recorded."
                action={
                  canManage ? (
                    <Link to={`/batches/new?farmerId=${farmer.id}`}>
                      <Button variant="primary" size="sm" leftIcon={Plus}>
                        Start First Batch
                      </Button>
                    </Link>
                  ) : null
                }
              />
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Batch #</Th>
                      <Th>Placement Date</Th>
                      <Th className="text-right">Live Birds</Th>
                      <Th className="text-right">Age</Th>
                      <Th>Status</Th>
                      <Th className="text-right">Action</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {batches.map((b) => (
                      <Tr key={b.id}>
                        <Td className="font-mono font-bold text-xs text-slate-900">
                          <Link to={`/batches/${b.id}`} className="hover:text-brand-700 hover:underline">
                            {b.batchNumber}
                          </Link>
                        </Td>
                        <Td className="text-xs text-slate-600">
                          {formatDate(b.placementDate)}
                        </Td>
                        <Td className="text-right font-mono font-bold text-xs text-slate-900">
                          {Number(b.currentQuantity).toLocaleString()}
                        </Td>
                        <Td className="text-right font-mono text-xs text-indigo-700 font-semibold">
                          {b.batchAgeDays}d
                        </Td>
                        <Td>
                          <Badge variant={b.status === 'ACTIVE' ? 'success' : 'default'} size="sm">
                            {b.status}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          <Link to={`/batches/${b.id}`}>
                            <Button variant="ghost" size="sm" className="text-xs font-semibold text-brand-700">
                              View →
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

          {/* Recent Financial Ledger Transactions */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
              <CardTitle className="text-base flex items-center gap-2">
                <Receipt className="h-4 w-4 text-brand-600" />
                Recent Ledger Transactions ({ledgerEntries.length})
              </CardTitle>
            </CardHeader>

            {isLedgerLoading ? (
              <LoadingState message="Loading recent ledger transactions..." />
            ) : ledgerEntries.length === 0 ? (
              <EmptyState
                icon={Receipt}
                title="No Ledger Records Yet"
                description="This farmer has no distribution vouchers or payment transactions posted to their ledger."
              />
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Date</Th>
                      <Th>Type</Th>
                      <Th>Debit (৳)</Th>
                      <Th>Credit (৳)</Th>
                      <Th>Balance (৳)</Th>
                      <Th>Reference</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {ledgerEntries.map((entry) => (
                      <Tr key={entry.id}>
                        <Td className="text-xs text-slate-600">
                          {entry.createdAt ? new Date(entry.createdAt).toLocaleDateString() : '—'}
                        </Td>
                        <Td>
                          <span className="text-xs font-semibold text-slate-800">
                            {entry.transactionType || entry.type || 'TRANSACTION'}
                          </span>
                        </Td>
                        <Td className="text-xs font-mono text-red-600 font-semibold">
                          {entry.debit && Number(entry.debit) > 0 ? `৳${Number(entry.debit).toLocaleString()}` : '—'}
                        </Td>
                        <Td className="text-xs font-mono text-emerald-600 font-semibold">
                          {entry.credit && Number(entry.credit) > 0 ? `৳${Number(entry.credit).toLocaleString()}` : '—'}
                        </Td>
                        <Td className="text-xs font-mono font-bold text-slate-900">
                          ৳{Number(entry.runningBalance || entry.balance || 0).toLocaleString()}
                        </Td>
                        <Td className="text-xs text-slate-500 font-mono">
                          {entry.referenceNumber || entry.reference || '—'}
                        </Td>
                      </Tr>
                    ))}
                  </Tbody>
                </Table>
              </div>
            )}
          </Card>
        </div>

        {/* Right 1 Col: Tenant & System Metadata */}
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
                  {farmer.username ? `@${farmer.username}` : '—'}
                </span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Account Status</span>
                <Badge variant={farmer.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                  {farmer.status}
                </Badge>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-slate-400">Email</span>
                <span className="font-medium text-slate-700">{farmer.email || '—'}</span>
              </div>

              {farmer.username && (user?.farmerId === farmer.id || canManage) && (
                <div className="pt-2 border-t border-slate-100">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    className="w-full text-xs font-semibold text-brand-700 border-brand-200 hover:bg-brand-50 flex items-center justify-center gap-1.5"
                    leftIcon={KeyRound}
                    onClick={() => setIsPasswordModalOpen(true)}
                  >
                    Change Password
                  </Button>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Tenant & Assigned Dealer Mapping */}
          <Card>
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Building2 className="h-4 w-4 text-brand-600" />
                Enterprise Mapping
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-3.5 text-xs text-slate-600">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Organization Tenant</span>
                <span className="font-semibold text-slate-900">Org #{farmer.organizationId}</span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Assigned Dealer</span>
                <span className="font-semibold text-slate-900">
                  {assignedDealer ? (
                    <Link to={`/dealers/${assignedDealer.id}`} className="text-brand-600 hover:underline">
                      {assignedDealer.name}
                    </Link>
                  ) : (
                    `Dealer #${farmer.dealerId}`
                  )}
                </span>
              </div>
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Registered On</span>
                <span className="font-medium text-slate-700">
                  {farmer.createdAt ? new Date(farmer.createdAt).toLocaleDateString() : '—'}
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-slate-400">Last Profile Update</span>
                <span className="font-medium text-slate-700">
                  {farmer.updatedAt ? new Date(farmer.updatedAt).toLocaleDateString() : '—'}
                </span>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>

      {/* Change Password Modal */}
      <ChangePasswordModal
        isOpen={isPasswordModalOpen}
        onClose={() => setIsPasswordModalOpen(false)}
      />
    </div>
  );
}

export default FarmerDetailsPage;
