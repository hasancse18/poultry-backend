import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { paymentService } from '../../../services/paymentService';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { ledgerService } from '../../../services/ledgerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Select } from '../../../components/common/Select';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { RecordPaymentModal } from '../components/RecordPaymentModal';
import { formatCurrency, formatDate } from '../../../utils/formatters';
import {
  CreditCard,
  Plus,
  Users,
  Building2,
  DollarSign,
  TrendingDown,
  Tag,
  Store,
  RefreshCw,
  Search,
} from 'lucide-react';

const PAYMENT_METHOD_CONFIG = {
  CASH: { variant: 'success', label: 'CASH' },
  BANK: { variant: 'primary', label: 'BANK' },
  MOBILE_BANKING: { variant: 'info', label: 'MOBILE MONEY' },
};

export function PaymentsOverviewPage() {
  const { isOrgAdmin, isManager, isAccountant, isDealer } = useAuth();
  const canRecord = isOrgAdmin || isManager || isAccountant || isDealer;

  const [selectedFarmerId, setSelectedFarmerId] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 15;
  const [isModalOpen, setIsModalOpen] = useState(false);

  // Fetch Farmers
  const { data: farmersData, isLoading: isFarmersLoading } = useQuery({
    queryKey: ['farmers-all-lookup'],
    queryFn: () => farmerService.list({ size: 200 }),
    staleTime: 5 * 60 * 1000,
  });
  const farmers = farmersData?.content || [];
  const selectedFarmer = farmers.find((f) => f.id === Number(selectedFarmerId)) || farmers[0];
  const activeFarmerId = selectedFarmerId || (farmers.length > 0 ? farmers[0].id : null);

  // Fetch Dealers lookup
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];
  const dealerMap = new Map(dealers.map((d) => [d.id, d]));

  // Fetch Farmer Outstanding
  const { data: outstandingData, refetch: refetchOutstanding } = useQuery({
    queryKey: ['farmer-outstanding', activeFarmerId],
    queryFn: () => ledgerService.getOutstanding(activeFarmerId),
    enabled: !!activeFarmerId,
  });

  // Fetch Farmer Payments
  const {
    data: paymentsData,
    isLoading: isPaymentsLoading,
    isError: isPaymentsError,
    error: paymentsError,
    refetch: refetchPayments,
  } = useQuery({
    queryKey: ['farmer-payments', activeFarmerId, page, pageSize],
    queryFn: () => paymentService.list(activeFarmerId, { page, size: pageSize }),
    enabled: !!activeFarmerId,
  });

  const payments = paymentsData?.content || [];
  const totalElements = paymentsData?.totalElements || 0;
  const totalPages = paymentsData?.totalPages || 0;

  const handleRefresh = () => {
    refetchOutstanding();
    refetchPayments();
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 tracking-tight">Farmer Payments</h1>
            <Badge variant="primary" size="md">
              Collections &amp; Receipts
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Record and review cash, bank, and mobile payments received from contract farmers
          </p>
        </div>

        {canRecord && (
          <Button
            variant="primary"
            size="md"
            leftIcon={Plus}
            onClick={() => setIsModalOpen(true)}
            className="shadow-sm font-semibold bg-emerald-600 hover:bg-emerald-700"
          >
            Record Payment
          </Button>
        )}
      </div>

      {/* Farmer Selector & Outstanding Metrics Card */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {/* Left Column: Farmer Selector */}
        <Card className="lg:col-span-2 border-slate-200/80 shadow-subtle p-5">
          <label className="text-xs font-bold text-slate-700 uppercase tracking-wider block mb-2">
            Select Farmer to View Collections
          </label>
          <div className="flex flex-col sm:flex-row items-center gap-3">
            <div className="flex-1 w-full">
              <Select
                value={activeFarmerId || ''}
                onChange={(e) => {
                  setSelectedFarmerId(e.target.value);
                  setPage(0);
                }}
                disabled={isFarmersLoading}
              >
                {farmers.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} ({f.code || f.phone})
                  </option>
                ))}
              </Select>
            </div>
            <Button
              variant="outline"
              size="md"
              leftIcon={RefreshCw}
              onClick={handleRefresh}
              className="text-xs text-slate-600"
            >
              Refresh
            </Button>
          </div>

          {selectedFarmer && (
            <div className="mt-4 pt-3 border-t border-slate-100 flex flex-wrap items-center gap-4 text-xs text-slate-500">
              <span>Code: <strong className="text-slate-800 font-mono">{selectedFarmer.code || '—'}</strong></span>
              <span>Phone: <strong className="text-slate-800">{selectedFarmer.phone || '—'}</strong></span>
              <span>Address: <strong className="text-slate-800">{selectedFarmer.address || '—'}</strong></span>
            </div>
          )}
        </Card>

        {/* Right Column: Outstanding Balance Banner */}
        <Card className="border-slate-200/80 shadow-subtle p-5 bg-gradient-to-br from-slate-900 to-slate-800 text-white">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
              Outstanding Debt
            </span>
            <div className="p-2 rounded-lg bg-slate-800 text-rose-400">
              <DollarSign className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-3xl font-black font-mono text-white">
              {formatCurrency(outstandingData?.outstandingAmount || 0)}
            </span>
            <span className="text-xs text-slate-400 block mt-1">
              Current ledger receivable for selected farmer
            </span>
          </div>
        </Card>
      </div>

      {/* Payments History Table */}
      {isPaymentsLoading ? (
        <LoadingState message="Loading payment history..." />
      ) : isPaymentsError ? (
        <ErrorState
          title="Failed to load payments"
          message={paymentsError?.message || 'Could not fetch payments.'}
          onRetry={refetchPayments}
        />
      ) : payments.length === 0 ? (
        <EmptyState
          icon={CreditCard}
          title="No payments recorded"
          message={
            selectedFarmer
              ? `No payment collections recorded for farmer ${selectedFarmer.name} yet.`
              : 'No payments have been recorded yet.'
          }
          action={
            canRecord ? (
              <Button
                variant="primary"
                size="md"
                leftIcon={Plus}
                onClick={() => setIsModalOpen(true)}
                className="bg-emerald-600 hover:bg-emerald-700"
              >
                Record First Payment
              </Button>
            ) : null
          }
        />
      ) : (
        <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
          <CardHeader className="p-4 border-b border-slate-100 flex flex-row items-center justify-between">
            <CardTitle className="text-sm flex items-center gap-2">
              <CreditCard className="h-4 w-4 text-brand-600" />
              Payment Records ({totalElements})
            </CardTitle>
          </CardHeader>

          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>Payment Date</Th>
                  <Th>Collecting Dealer</Th>
                  <Th>Method</Th>
                  <Th>Reference / TrxID</Th>
                  <Th className="text-right">Amount</Th>
                  <Th>Status</Th>
                  <Th>Notes</Th>
                </Tr>
              </Thead>
              <Tbody>
                {payments.map((p) => {
                  const dealer = dealerMap.get(p.dealerId);
                  const methodConf = PAYMENT_METHOD_CONFIG[p.paymentMethod] || {
                    variant: 'default',
                    label: p.paymentMethod,
                  };

                  return (
                    <Tr key={p.id} className="hover:bg-slate-50/70 text-xs">
                      {/* Date */}
                      <Td className="whitespace-nowrap font-mono text-[11px] text-slate-600">
                        {formatDate(p.paymentDate)}
                      </Td>

                      {/* Dealer */}
                      <Td>
                        <div className="font-semibold text-slate-900">
                          {dealer?.name || `Dealer #${p.dealerId}`}
                        </div>
                        <div className="text-[10px] text-slate-400 font-mono">
                          {dealer?.shopName || '—'}
                        </div>
                      </Td>

                      {/* Method */}
                      <Td>
                        <Badge variant={methodConf.variant} size="sm">
                          {methodConf.label}
                        </Badge>
                      </Td>

                      {/* Reference Number */}
                      <Td className="font-mono text-slate-700">
                        {p.referenceNumber || '—'}
                      </Td>

                      {/* Amount */}
                      <Td className="text-right font-mono font-black text-sm text-emerald-700">
                        +{formatCurrency(p.amount)}
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge variant={p.status === 'POSTED' ? 'success' : 'danger'} size="sm">
                          {p.status}
                        </Badge>
                      </Td>

                      {/* Notes */}
                      <Td className="text-slate-500 max-w-xs truncate">
                        {p.notes || '—'}
                      </Td>
                    </Tr>
                  );
                })}
              </Tbody>
            </Table>
          </div>

          {/* Pagination */}
          <div className="p-4 border-t border-slate-100">
            <Pagination
              currentPage={page}
              totalPages={totalPages}
              totalItems={totalElements}
              pageSize={pageSize}
              onPageChange={(newPage) => setPage(newPage)}
            />
          </div>
        </Card>
      )}

      {/* Record Payment Modal */}
      <RecordPaymentModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        defaultFarmerId={activeFarmerId}
      />
    </div>
  );
}

export default PaymentsOverviewPage;
