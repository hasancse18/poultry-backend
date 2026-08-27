import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { voucherService } from '../../../services/voucherService';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Select } from '../../../components/common/Select';
import { Card, CardContent } from '../../../components/common/Card';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { formatCurrency, formatDate } from '../../../utils/formatters';
import {
  FileText,
  Plus,
  Eye,
  Edit2,
  CheckCircle,
  Building2,
  Users,
  Filter,
  Layers,
} from 'lucide-react';

const STATUS_CONFIG = {
  DRAFT: { variant: 'warning', label: 'DRAFT' },
  CONFIRMED: { variant: 'primary', label: 'CONFIRMED' },
  POSTED: { variant: 'success', label: 'POSTED' },
  CANCELLED: { variant: 'danger', label: 'CANCELLED' },
  REVERSED: { variant: 'info', label: 'REVERSED' },
};

export function VouchersListPage() {
  const navigate = useNavigate();
  const { isOrgAdmin, isManager, isDealer } = useAuth();
  const canCreate = isOrgAdmin || isManager || isDealer;

  const [selectedDealer, setSelectedDealer] = useState('');
  const [selectedFarmer, setSelectedFarmer] = useState('');
  const [selectedStatus, setSelectedStatus] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 15;

  // Fetch dealers for filter & lookup
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];
  const dealerMap = new Map(dealers.map((d) => [d.id, d]));

  // Fetch farmers for filter & lookup
  const { data: farmersData } = useQuery({
    queryKey: ['farmers-all-lookup'],
    queryFn: () => farmerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const farmers = farmersData?.content || [];
  const farmerMap = new Map(farmers.map((f) => [f.id, f]));

  // Fetch Vouchers
  const {
    data: vouchersData,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: [
      'vouchers-list',
      {
        dealerId: selectedDealer || undefined,
        farmerId: selectedFarmer || undefined,
        status: selectedStatus || undefined,
        page,
        size: pageSize,
      },
    ],
    queryFn: () =>
      voucherService.list({
        dealerId: selectedDealer || undefined,
        farmerId: selectedFarmer || undefined,
        status: selectedStatus || undefined,
        page,
        size: pageSize,
      }),
  });

  const vouchers = vouchersData?.content || [];
  const totalElements = vouchersData?.totalElements || 0;
  const totalPages = vouchersData?.totalPages || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 tracking-tight">Distribution Vouchers</h1>
            <Badge variant="primary" size="md">
              {totalElements} {totalElements === 1 ? 'voucher' : 'vouchers'}
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Feed, medicine, and chick distribution invoices issued to farmers with ledger integration
          </p>
        </div>

        {canCreate && (
          <Link to="/vouchers/new">
            <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
              Create Voucher
            </Button>
          </Link>
        )}
      </div>

      {/* Filter Bar */}
      <Card className="border-slate-200/80 shadow-subtle">
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-12 gap-3">
            {/* Status Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedStatus}
                onChange={(e) => {
                  setSelectedStatus(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Statuses</option>
                <option value="DRAFT">Draft (Unconfirmed)</option>
                <option value="CONFIRMED">Confirmed (Pending Posting)</option>
                <option value="POSTED">Posted (Inventory &amp; Ledger Settled)</option>
                <option value="CANCELLED">Cancelled</option>
                <option value="REVERSED">Reversed</option>
              </Select>
            </div>

            {/* Farmer Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedFarmer}
                onChange={(e) => {
                  setSelectedFarmer(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Farmers</option>
                {farmers.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} ({f.code || f.phone})
                  </option>
                ))}
              </Select>
            </div>

            {/* Dealer Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedDealer}
                onChange={(e) => {
                  setSelectedDealer(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Dealers</option>
                {dealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.shopName || d.code})
                  </option>
                ))}
              </Select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Table Data View */}
      {isLoading ? (
        <LoadingState message="Loading distribution vouchers..." />
      ) : isError ? (
        <ErrorState
          title="Failed to load vouchers"
          message={error?.message || 'There was an error communicating with the backend.'}
          onRetry={refetch}
        />
      ) : vouchers.length === 0 ? (
        <EmptyState
          icon={FileText}
          title="No vouchers found"
          message={
            selectedStatus || selectedFarmer || selectedDealer
              ? 'No vouchers match the selected filters.'
              : 'No distribution vouchers have been created yet.'
          }
          action={
            canCreate && !selectedStatus && !selectedFarmer && !selectedDealer ? (
              <Button variant="primary" size="md" leftIcon={Plus} onClick={() => navigate('/vouchers/new')}>
                Create First Voucher
              </Button>
            ) : null
          }
        />
      ) : (
        <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>Voucher # / Date</Th>
                  <Th>Farmer</Th>
                  <Th>Dealer</Th>
                  <Th className="text-center">Items</Th>
                  <Th className="text-right">Total Amount</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Actions</Th>
                </Tr>
              </Thead>
              <Tbody>
                {vouchers.map((v) => {
                  const farmer = farmerMap.get(v.farmerId);
                  const dealer = dealerMap.get(v.dealerId);
                  const statusConf = STATUS_CONFIG[v.status] || { variant: 'default', label: v.status };

                  return (
                    <Tr key={v.id} className="hover:bg-slate-50/70 transition-colors">
                      {/* Voucher # and Date */}
                      <Td>
                        <Link
                          to={`/vouchers/${v.id}`}
                          className="font-bold text-slate-900 hover:text-brand-700 font-mono transition-colors block"
                        >
                          {v.voucherNumber}
                        </Link>
                        <span className="text-[11px] text-slate-400 font-medium">
                          {formatDate(v.voucherDate)}
                        </span>
                      </Td>

                      {/* Farmer */}
                      <Td>
                        <div className="font-semibold text-slate-900">
                          <Link to={`/farmers/${v.farmerId}`} className="hover:underline">
                            {farmer?.name || `Farmer #${v.farmerId}`}
                          </Link>
                        </div>
                        <div className="text-[11px] text-slate-500 font-mono">
                          {farmer?.code || farmer?.phone || '—'}
                        </div>
                      </Td>

                      {/* Dealer */}
                      <Td>
                        <div className="font-semibold text-slate-900">
                          <Link to={`/dealers/${v.dealerId}`} className="hover:underline">
                            {dealer?.name || `Dealer #${v.dealerId}`}
                          </Link>
                        </div>
                        <div className="text-[11px] text-slate-500 font-mono">
                          {dealer?.shopName || dealer?.code || '—'}
                        </div>
                      </Td>

                      {/* Items Count */}
                      <Td className="text-center">
                        <span className="font-mono text-xs font-semibold bg-slate-100 px-2 py-0.5 rounded text-slate-700">
                          {v.items?.length || 0}
                        </span>
                      </Td>

                      {/* Total Amount */}
                      <Td className="text-right font-mono text-sm font-black text-slate-900">
                        {formatCurrency(v.totalAmount)}
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge variant={statusConf.variant} size="sm">
                          {statusConf.label}
                        </Badge>
                      </Td>

                      {/* Actions */}
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1">
                          <Link to={`/vouchers/${v.id}`}>
                            <Button
                              variant="ghost"
                              size="sm"
                              className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                              title="View voucher details"
                            >
                              <Eye className="h-4 w-4" />
                            </Button>
                          </Link>

                          {v.status === 'DRAFT' && canCreate && (
                            <Link to={`/vouchers/${v.id}/edit`}>
                              <Button
                                variant="ghost"
                                size="sm"
                                className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                                title="Edit draft voucher"
                              >
                                <Edit2 className="h-4 w-4" />
                              </Button>
                            </Link>
                          )}
                        </div>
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
    </div>
  );
}

export default VouchersListPage;
