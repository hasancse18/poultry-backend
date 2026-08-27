import React, { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { voucherService } from '../../../services/voucherService';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { productService } from '../../../services/productService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Badge } from '../../../components/common/Badge';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { formatCurrency, formatDate } from '../../../utils/formatters';
import {
  FileText,
  ArrowLeft,
  Edit2,
  CheckCircle,
  Send,
  XCircle,
  Printer,
  Package,
  Building2,
  Users,
  DollarSign,
  AlertCircle,
  Lock,
  Layers,
  Store,
} from 'lucide-react';

const STATUS_CONFIG = {
  DRAFT: { variant: 'warning', label: 'DRAFT' },
  CONFIRMED: { variant: 'primary', label: 'CONFIRMED' },
  POSTED: { variant: 'success', label: 'POSTED' },
  CANCELLED: { variant: 'danger', label: 'CANCELLED' },
  REVERSED: { variant: 'info', label: 'REVERSED' },
};

export function VoucherDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { isOrgAdmin, isManager, isDealer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  const [isPostModalOpen, setIsPostModalOpen] = useState(false);
  const [isCancelModalOpen, setIsCancelModalOpen] = useState(false);
  const [actionError, setActionError] = useState('');

  // Fetch Voucher
  const {
    data: voucher,
    isLoading: isVoucherLoading,
    isError: isVoucherError,
    error: voucherError,
    refetch: refetchVoucher,
  } = useQuery({
    queryKey: ['voucher-detail', id],
    queryFn: () => voucherService.get(id),
    enabled: !!id,
  });

  // Fetch Dealer
  const { data: dealer } = useQuery({
    queryKey: ['dealer-detail', voucher?.dealerId],
    queryFn: () => dealerService.get(voucher.dealerId),
    enabled: !!voucher?.dealerId,
  });

  // Fetch Farmer
  const { data: farmer } = useQuery({
    queryKey: ['farmer-detail', voucher?.farmerId],
    queryFn: () => farmerService.get(voucher.farmerId),
    enabled: !!voucher?.farmerId,
  });

  // Fetch Products lookup
  const { data: productsData } = useQuery({
    queryKey: ['products-all-lookup'],
    queryFn: () => productService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const products = productsData?.content || [];
  const productMap = new Map(products.map((p) => [p.id, p]));

  // Confirm Mutation
  const confirmMutation = useMutation({
    mutationFn: () => voucherService.confirm(id),
    onSuccess: (updated) => {
      queryClient.setQueryData(['voucher-detail', id], updated);
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      setActionError('');
    },
    onError: (err) => {
      setActionError(err.message || 'Failed to confirm voucher.');
    },
  });

  // Post Mutation
  const postMutation = useMutation({
    mutationFn: () => voucherService.post(id),
    onSuccess: (updated) => {
      queryClient.setQueryData(['voucher-detail', id], updated);
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      queryClient.invalidateQueries({ queryKey: ['inventory-list'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-ledger'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-outstanding'] });
      setIsPostModalOpen(false);
      setActionError('');
    },
    onError: (err) => {
      setActionError(err.message || 'Failed to post voucher. Check dealer stock availability.');
      setIsPostModalOpen(false);
    },
  });

  // Cancel Mutation
  const cancelMutation = useMutation({
    mutationFn: () => voucherService.cancel(id),
    onSuccess: (updated) => {
      queryClient.setQueryData(['voucher-detail', id], updated);
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      setIsCancelModalOpen(false);
      setActionError('');
    },
    onError: (err) => {
      setActionError(err.message || 'Failed to cancel voucher.');
      setIsCancelModalOpen(false);
    },
  });

  if (isVoucherLoading) {
    return <LoadingState message="Loading voucher details..." />;
  }

  if (isVoucherError) {
    return (
      <ErrorState
        title="Failed to load voucher"
        message={voucherError?.message || 'Voucher not found or inaccessible.'}
        onRetry={refetchVoucher}
      />
    );
  }

  const statusConf = STATUS_CONFIG[voucher.status] || { variant: 'default', label: voucher.status };
  const isPosted = voucher.status === 'POSTED';
  const isDraft = voucher.status === 'DRAFT';
  const isConfirmed = voucher.status === 'CONFIRMED';
  const isCancelled = voucher.status === 'CANCELLED';

  const handlePrint = () => {
    window.print();
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 print:hidden">
        <div className="flex items-center gap-3">
          <Link to="/vouchers">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Vouchers">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-black text-slate-900 tracking-tight font-mono">
                {voucher.voucherNumber}
              </h1>
              <Badge variant={statusConf.variant} size="md">
                {statusConf.label}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 mt-0.5">
              Issued on {formatDate(voucher.voucherDate)} · ID: #{voucher.id}
            </p>
          </div>
        </div>

        {/* Header Action Buttons */}
        <div className="flex flex-wrap items-center gap-2.5">
          <Button
            variant="outline"
            size="md"
            leftIcon={Printer}
            onClick={handlePrint}
            className="font-semibold text-slate-700 shadow-sm"
          >
            Print Invoice
          </Button>

          {canManage && (
            <>
              {/* DRAFT Actions */}
              {isDraft && (
                <>
                  <Link to={`/vouchers/${voucher.id}/edit`}>
                    <Button variant="outline" size="md" leftIcon={Edit2} className="font-semibold text-slate-700">
                      Edit Draft
                    </Button>
                  </Link>

                  <Button
                    variant="primary"
                    size="md"
                    leftIcon={CheckCircle}
                    onClick={() => confirmMutation.mutate()}
                    isLoading={confirmMutation.isPending}
                    className="shadow-sm font-semibold"
                  >
                    Confirm Voucher
                  </Button>

                  <Button
                    variant="ghost"
                    size="md"
                    leftIcon={XCircle}
                    onClick={() => setIsCancelModalOpen(true)}
                    className="text-red-600 hover:text-red-700 hover:bg-red-50"
                  >
                    Cancel
                  </Button>
                </>
              )}

              {/* CONFIRMED Actions */}
              {isConfirmed && (
                <>
                  <Button
                    variant="primary"
                    size="md"
                    leftIcon={Send}
                    onClick={() => setIsPostModalOpen(true)}
                    className="shadow-sm font-semibold bg-emerald-600 hover:bg-emerald-700"
                  >
                    Post to Inventory &amp; Ledger
                  </Button>

                  <Button
                    variant="ghost"
                    size="md"
                    leftIcon={XCircle}
                    onClick={() => setIsCancelModalOpen(true)}
                    className="text-red-600 hover:text-red-700 hover:bg-red-50"
                  >
                    Cancel
                  </Button>
                </>
              )}
            </>
          )}
        </div>
      </div>

      {actionError && (
        <div className="flex items-start gap-2.5 p-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in print:hidden">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{actionError}</div>
        </div>
      )}

      {/* Posted Immutable Banner */}
      {isPosted && (
        <div className="flex items-center gap-3 p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-xs font-semibold print:hidden">
          <Lock className="h-5 w-5 text-emerald-600 shrink-0" />
          <div>
            <span>This distribution voucher has been POSTED and permanently settled.</span>
            <p className="text-[11px] text-emerald-700 font-normal mt-0.5">
              Stock has been deducted from the dealer stock point and a debit entry has been posted to the farmer ledger. Financial transactions are immutable.
            </p>
          </div>
        </div>
      )}

      {/* Printable Invoice Header (Visible in print & UI) */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Recipient Farmer Card */}
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-4 border-b border-slate-100 flex flex-row items-center justify-between">
            <CardTitle className="text-sm flex items-center gap-2">
              <Users className="h-4 w-4 text-brand-600" />
              Recipient Farmer
            </CardTitle>
            <Link to={`/farmers/${voucher.farmerId}/ledger`} className="text-xs text-brand-700 hover:underline font-semibold print:hidden">
              View Ledger →
            </Link>
          </CardHeader>
          <CardContent className="p-4 space-y-2 text-xs">
            <div className="flex justify-between">
              <span className="text-slate-400">Farmer Name:</span>
              <span className="font-bold text-slate-900">{farmer?.name || `Farmer #${voucher.farmerId}`}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Farmer Code:</span>
              <span className="font-mono text-slate-700">{farmer?.code || '—'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Phone Number:</span>
              <span className="text-slate-700">{farmer?.phone || '—'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Farm Location:</span>
              <span className="text-slate-700">{farmer?.address || '—'}</span>
            </div>
          </CardContent>
        </Card>

        {/* Dispatching Dealer Card */}
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-4 border-b border-slate-100 flex flex-row items-center justify-between">
            <CardTitle className="text-sm flex items-center gap-2">
              <Store className="h-4 w-4 text-indigo-600" />
              Dispatching Dealer
            </CardTitle>
            <Link to={`/dealers/${voucher.dealerId}`} className="text-xs text-brand-700 hover:underline font-semibold print:hidden">
              View Dealer →
            </Link>
          </CardHeader>
          <CardContent className="p-4 space-y-2 text-xs">
            <div className="flex justify-between">
              <span className="text-slate-400">Dealer Name:</span>
              <span className="font-bold text-slate-900">{dealer?.name || `Dealer #${voucher.dealerId}`}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Shop Name:</span>
              <span className="text-slate-700">{dealer?.shopName || '—'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Dealer Code:</span>
              <span className="font-mono text-slate-700">{dealer?.code || '—'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-400">Contact:</span>
              <span className="text-slate-700">{dealer?.phone || '—'}</span>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Items Table Card */}
      <Card className="border-slate-200/80 shadow-subtle overflow-hidden">
        <CardHeader className="p-4 border-b border-slate-100">
          <CardTitle className="text-sm flex items-center gap-2">
            <Package className="h-4 w-4 text-brand-600" />
            Distributed Items &amp; Products
          </CardTitle>
        </CardHeader>

        <div className="overflow-x-auto">
          <Table>
            <Thead>
              <Tr>
                <Th className="w-12 text-center">#</Th>
                <Th>Product Description</Th>
                <Th className="text-right">Quantity</Th>
                <Th className="text-right">Unit Rate</Th>
                <Th className="text-right">Line Total</Th>
              </Tr>
            </Thead>
            <Tbody>
              {(voucher.items || []).map((item, idx) => {
                const prod = productMap.get(item.productId);
                return (
                  <Tr key={item.id || idx}>
                    <Td className="text-center font-mono text-xs text-slate-400">{idx + 1}</Td>
                    <Td>
                      <div className="font-bold text-slate-900">
                        {prod?.name || `Product #${item.productId}`}
                      </div>
                      <div className="text-[11px] font-mono text-slate-400">
                        SKU: {prod?.sku || '—'}
                      </div>
                    </Td>
                    <Td className="text-right font-mono font-semibold text-slate-800">
                      {Number(item.quantity).toLocaleString()} {prod?.unit || 'units'}
                    </Td>
                    <Td className="text-right font-mono text-slate-700">
                      {formatCurrency(item.unitPrice)}
                    </Td>
                    <Td className="text-right font-mono font-bold text-slate-900">
                      {formatCurrency(item.amount)}
                    </Td>
                  </Tr>
                );
              })}
            </Tbody>
          </Table>
        </div>

        {/* Financial Totals Footer */}
        <div className="p-6 bg-slate-50 border-t border-slate-200/80 flex flex-col sm:flex-row sm:justify-end">
          <div className="w-full sm:w-72 space-y-2.5 text-xs">
            <div className="flex justify-between text-slate-600">
              <span>Items Subtotal:</span>
              <span className="font-mono font-bold text-slate-900">{formatCurrency(voucher.subtotal)}</span>
            </div>
            {Number(voucher.discount) > 0 && (
              <div className="flex justify-between text-emerald-700 font-medium">
                <span>Discount Allowed:</span>
                <span className="font-mono font-bold">-{formatCurrency(voucher.discount)}</span>
              </div>
            )}
            <div className="pt-2 border-t border-slate-200 flex justify-between text-sm">
              <span className="font-extrabold text-slate-900 uppercase">Net Total Amount:</span>
              <span className="font-mono font-black text-slate-900 text-base">{formatCurrency(voucher.totalAmount)}</span>
            </div>
          </div>
        </div>
      </Card>

      {/* Confirmation Post Modal */}
      <Modal
        isOpen={isPostModalOpen}
        onClose={() => setIsPostModalOpen(false)}
        title="Post Voucher to Inventory & Ledger"
        description="Are you sure you want to permanently post this voucher?"
      >
        <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 space-y-2">
          <p className="font-semibold">Financial &amp; Stock Posting Notice:</p>
          <ul className="list-disc pl-4 space-y-1 text-amber-800">
            <li>Dealer stock will be immediately deducted for all {voucher.items?.length} items.</li>
            <li>A DEBIT of <strong>{formatCurrency(voucher.totalAmount)}</strong> will be recorded on Farmer {farmer?.name}'s ledger.</li>
            <li>Once posted, this transaction is permanent and immutable.</li>
          </ul>
        </div>

        <ModalFooter>
          <Button variant="outline" size="md" onClick={() => setIsPostModalOpen(false)} disabled={postMutation.isPending}>
            Cancel
          </Button>
          <Button
            variant="primary"
            size="md"
            leftIcon={Send}
            onClick={() => postMutation.mutate()}
            isLoading={postMutation.isPending}
            className="bg-emerald-600 hover:bg-emerald-700"
          >
            Confirm &amp; Post
          </Button>
        </ModalFooter>
      </Modal>

      {/* Cancel Modal */}
      <Modal
        isOpen={isCancelModalOpen}
        onClose={() => setIsCancelModalOpen(false)}
        title="Cancel Voucher"
        description="Are you sure you want to cancel this voucher? This cannot be undone."
      >
        <ModalFooter>
          <Button variant="outline" size="md" onClick={() => setIsCancelModalOpen(false)} disabled={cancelMutation.isPending}>
            Back
          </Button>
          <Button
            variant="danger"
            size="md"
            leftIcon={XCircle}
            onClick={() => cancelMutation.mutate()}
            isLoading={cancelMutation.isPending}
          >
            Cancel Voucher
          </Button>
        </ModalFooter>
      </Modal>
    </div>
  );
}

export default VoucherDetailsPage;
