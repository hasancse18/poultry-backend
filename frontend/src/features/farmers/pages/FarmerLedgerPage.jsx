import React, { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ledgerService } from '../../../services/ledgerService';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { RecordPaymentModal } from '../../payments/components/RecordPaymentModal';
import { formatCurrency, formatDate } from '../../../utils/formatters';
import {
  FileSpreadsheet,
  ArrowLeft,
  DollarSign,
  CreditCard,
  Plus,
  TrendingUp,
  TrendingDown,
  Users,
  Store,
  RefreshCw,
  Eye,
  FileText,
} from 'lucide-react';

export function FarmerLedgerPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isOrgAdmin, isManager, isAccountant, isDealer } = useAuth();
  const canRecord = isOrgAdmin || isManager || isAccountant || isDealer;

  const [page, setPage] = useState(0);
  const pageSize = 20;
  const [isPaymentModalOpen, setIsPaymentModalOpen] = useState(false);
  const [viewMode, setViewMode] = useState('paginated'); // 'paginated' | 'statement'

  // Fetch Farmer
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

  // Fetch Dealer
  const { data: dealer } = useQuery({
    queryKey: ['dealer-detail', farmer?.dealerId],
    queryFn: () => dealerService.get(farmer.dealerId),
    enabled: !!farmer?.dealerId,
  });

  // Fetch Outstanding
  const { data: outstandingData, refetch: refetchOutstanding } = useQuery({
    queryKey: ['farmer-outstanding', id],
    queryFn: () => ledgerService.getOutstanding(id),
    enabled: !!id,
  });

  // Fetch Paginated Ledger
  const {
    data: ledgerData,
    isLoading: isLedgerLoading,
    isError: isLedgerError,
    error: ledgerError,
    refetch: refetchLedger,
  } = useQuery({
    queryKey: ['farmer-ledger', id, page, pageSize],
    queryFn: () => ledgerService.getLedger(id, { page, size: pageSize }),
    enabled: !!id && viewMode === 'paginated',
  });

  // Fetch Full Statement for Running Balance
  const {
    data: statementData,
    isLoading: isStatementLoading,
    refetch: refetchStatement,
  } = useQuery({
    queryKey: ['farmer-statement', id],
    queryFn: () => ledgerService.getStatement(id),
    enabled: !!id && viewMode === 'statement',
  });

  const handleRefresh = () => {
    refetchOutstanding();
    if (viewMode === 'paginated') refetchLedger();
    else refetchStatement();
  };

  if (isFarmerLoading) {
    return <LoadingState message="Loading farmer account ledger..." />;
  }

  if (isFarmerError) {
    return (
      <ErrorState
        title="Failed to load farmer"
        message={farmerError?.message || 'Farmer not found or inaccessible.'}
        onRetry={refetchFarmer}
      />
    );
  }

  const ledgerEntries = ledgerData?.content || [];
  const totalElements = ledgerData?.totalElements || 0;
  const totalPages = ledgerData?.totalPages || 0;
  const outstandingAmount = outstandingData?.outstandingAmount || 0;

  // Compute statement with running balance
  let runningBalance = 0;
  const statementWithBalances = (statementData || []).map((entry) => {
    const amount = Number(entry.amount) || 0;
    if (entry.entryType === 'DEBIT') {
      runningBalance += amount;
    } else {
      runningBalance -= amount;
    }
    return { ...entry, runningBalance };
  });

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to={`/farmers/${id}`}>
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Farmer Profile">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-black text-slate-900 tracking-tight">
                {farmer.name}'s Ledger
              </h1>
              <Badge variant="primary" size="md">
                Farmer #{farmer.id}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 font-mono mt-0.5">
              Code: {farmer.code || '—'} · Location: {farmer.address || '—'}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Button
            variant="outline"
            size="md"
            leftIcon={RefreshCw}
            onClick={handleRefresh}
            className="text-xs font-semibold text-slate-700 shadow-sm"
          >
            Refresh
          </Button>

          {canManage && (
            <>
              <Link to={`/vouchers/new?farmerId=${farmer.id}&dealerId=${farmer.dealerId || ''}`}>
                <Button variant="outline" size="md" leftIcon={FileText} className="font-semibold text-slate-700">
                  Create Voucher
                </Button>
              </Link>

              <Button
                variant="primary"
                size="md"
                leftIcon={CreditCard}
                onClick={() => setIsPaymentModalOpen(true)}
                className="shadow-sm font-semibold bg-emerald-600 hover:bg-emerald-700"
              >
                Record Payment
              </Button>
            </>
          )}
        </div>
      </div>

      {/* Top Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {/* Outstanding Balance Banner */}
        <Card className="border-slate-200/80 shadow-subtle p-5 bg-gradient-to-br from-slate-900 to-slate-800 text-white">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
              Current Outstanding Balance
            </span>
            <div className="p-2 rounded-lg bg-slate-800 text-rose-400">
              <DollarSign className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-3xl font-black font-mono text-white">
              {formatCurrency(outstandingAmount)}
            </span>
            <span className="text-xs text-slate-400 block mt-1">
              {outstandingAmount > 0 ? 'Receivable debt owed by farmer' : 'Account is fully balanced'}
            </span>
          </div>
        </Card>

        {/* Assigned Dealer */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Assigned Dealer Enterprise
            </span>
            <div className="p-2 rounded-lg bg-slate-100 text-slate-700">
              <Store className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-lg font-bold text-slate-900 block truncate">
              {dealer?.name || (farmer.dealerId ? `Dealer #${farmer.dealerId}` : 'Independent / Direct')}
            </span>
            <span className="text-xs text-slate-400 block mt-0.5">
              {dealer?.shopName || 'Distribution Partner'}
            </span>
          </div>
        </Card>

        {/* Total Historical Ledger Events */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Financial Entries
            </span>
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-700">
              <FileSpreadsheet className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-3xl font-black text-indigo-900 font-mono">
              {totalElements}
            </span>
            <span className="text-xs text-indigo-600 block mt-0.5">debit &amp; credit transactions</span>
          </div>
        </Card>
      </div>

      {/* View Mode Toggle: Paginated Recent vs Statement View */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-1.5 p-1 bg-slate-100 rounded-xl">
          <button
            type="button"
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all ${
              viewMode === 'paginated'
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
            onClick={() => setViewMode('paginated')}
          >
            Recent Ledger Entries
          </button>
          <button
            type="button"
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all ${
              viewMode === 'statement'
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
            onClick={() => setViewMode('statement')}
          >
            Full Account Statement (Running Balance)
          </button>
        </div>
      </div>

      {/* Paginated Ledger Table View */}
      {viewMode === 'paginated' && (
        <>
          {isLedgerLoading ? (
            <LoadingState message="Loading ledger transactions..." />
          ) : isLedgerError ? (
            <ErrorState
              title="Failed to load ledger"
              message={ledgerError?.message || 'Could not fetch ledger transactions.'}
              onRetry={refetchLedger}
            />
          ) : ledgerEntries.length === 0 ? (
            <EmptyState
              icon={FileSpreadsheet}
              title="No ledger entries"
              message="No financial transactions have been recorded for this farmer yet."
            />
          ) : (
            <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Date</Th>
                      <Th>Entry Type</Th>
                      <Th className="text-right">Debit (+Debt)</Th>
                      <Th className="text-right">Credit (-Debt)</Th>
                      <Th>Description</Th>
                      <Th className="text-right">Reference</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {ledgerEntries.map((entry) => {
                      const isDebit = entry.entryType === 'DEBIT';
                      return (
                        <Tr key={entry.id} className="hover:bg-slate-50/70 text-xs">
                          {/* Date */}
                          <Td className="whitespace-nowrap font-mono text-[11px] text-slate-600">
                            {formatDate(entry.transactionDate)}
                          </Td>

                          {/* Entry Type */}
                          <Td>
                            <Badge variant={isDebit ? 'danger' : 'success'} size="sm">
                              {entry.entryType}
                            </Badge>
                          </Td>

                          {/* Debit */}
                          <Td className="text-right font-mono font-bold text-rose-700">
                            {isDebit ? `+${formatCurrency(entry.amount)}` : '—'}
                          </Td>

                          {/* Credit */}
                          <Td className="text-right font-mono font-bold text-emerald-700">
                            {!isDebit ? `-${formatCurrency(entry.amount)}` : '—'}
                          </Td>

                          {/* Description */}
                          <Td className="text-slate-900 font-medium">
                            {entry.description || '—'}
                          </Td>

                          {/* Reference Link */}
                          <Td className="text-right font-mono">
                            {entry.voucherId ? (
                              <Link
                                to={`/vouchers/${entry.voucherId}`}
                                className="text-brand-700 hover:underline font-semibold text-xs"
                              >
                                Voucher #{entry.voucherId} →
                              </Link>
                            ) : entry.paymentId ? (
                              <span className="text-slate-600 text-xs">Payment #{entry.paymentId}</span>
                            ) : (
                              '—'
                            )}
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
        </>
      )}

      {/* Statement View with Running Balances */}
      {viewMode === 'statement' && (
        <>
          {isStatementLoading ? (
            <LoadingState message="Calculating full account statement..." />
          ) : statementWithBalances.length === 0 ? (
            <EmptyState
              icon={FileSpreadsheet}
              title="No statement entries"
              message="No financial transactions found for statement calculation."
            />
          ) : (
            <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Date</Th>
                      <Th>Description / Ref</Th>
                      <Th className="text-right">Debit (+)</Th>
                      <Th className="text-right">Credit (-)</Th>
                      <Th className="text-right">Running Balance</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {statementWithBalances.map((entry) => {
                      const isDebit = entry.entryType === 'DEBIT';
                      return (
                        <Tr key={entry.id} className="hover:bg-slate-50/70 text-xs">
                          {/* Date */}
                          <Td className="whitespace-nowrap font-mono text-[11px] text-slate-600">
                            {formatDate(entry.transactionDate)}
                          </Td>

                          {/* Description */}
                          <Td className="text-slate-900 font-medium">
                            {entry.description || '—'}
                          </Td>

                          {/* Debit */}
                          <Td className="text-right font-mono font-bold text-rose-700">
                            {isDebit ? formatCurrency(entry.amount) : '—'}
                          </Td>

                          {/* Credit */}
                          <Td className="text-right font-mono font-bold text-emerald-700">
                            {!isDebit ? formatCurrency(entry.amount) : '—'}
                          </Td>

                          {/* Running Balance */}
                          <Td className="text-right font-mono font-black text-slate-900 text-sm">
                            {formatCurrency(entry.runningBalance)}
                          </Td>
                        </Tr>
                      );
                    })}
                  </Tbody>
                </Table>
              </div>
            </Card>
          )}
        </>
      )}

      {/* Payment Modal */}
      <RecordPaymentModal
        isOpen={isPaymentModalOpen}
        onClose={() => setIsPaymentModalOpen(false)}
        defaultFarmerId={farmer.id}
        defaultDealerId={farmer.dealerId}
      />
    </div>
  );
}

export default FarmerLedgerPage;
