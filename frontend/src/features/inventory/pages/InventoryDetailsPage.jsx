import React, { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { inventoryService } from '../../../services/inventoryService';
import { productService } from '../../../services/productService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Badge } from '../../../components/common/Badge';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { formatDate, formatCurrency } from '../../../utils/formatters';
import { StockPurchaseModal } from '../components/StockPurchaseModal';
import { StockTransferModal } from '../components/StockTransferModal';
import { StockAdjustmentModal } from '../components/StockAdjustmentModal';
import {
  Boxes,
  ArrowLeft,
  Building2,
  Store,
  Package,
  PlusCircle,
  ArrowRightLeft,
  SlidersHorizontal,
  History,
  TrendingUp,
  TrendingDown,
  Calendar,
  Layers,
  RefreshCw,
} from 'lucide-react';

export function InventoryDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isOrgAdmin, isManager, isDealer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  // Modals state
  const [isPurchaseOpen, setIsPurchaseOpen] = useState(false);
  const [isTransferOpen, setIsTransferOpen] = useState(false);
  const [isAdjustmentOpen, setIsAdjustmentOpen] = useState(false);

  // Fetch single inventory item
  const {
    data: inventory,
    isLoading: isInventoryLoading,
    isError: isInventoryError,
    error: inventoryError,
    refetch: refetchInventory,
  } = useQuery({
    queryKey: ['inventory-detail', id],
    queryFn: () => inventoryService.get(id),
    enabled: !!id,
  });

  // Fetch product info
  const { data: product } = useQuery({
    queryKey: ['product-detail', inventory?.productId],
    queryFn: () => productService.get(inventory.productId),
    enabled: !!inventory?.productId,
  });

  // Fetch dealer info (if dealer stock point)
  const { data: dealer } = useQuery({
    queryKey: ['dealer-detail', inventory?.dealerId],
    queryFn: () => dealerService.get(inventory.dealerId),
    enabled: !!inventory?.dealerId,
  });

  // Fetch transactions for this inventory item
  const {
    data: transactionsData,
    isLoading: isTransactionsLoading,
    refetch: refetchTransactions,
  } = useQuery({
    queryKey: ['inventory-transactions-by-item', id],
    queryFn: () => inventoryService.transactions({ inventoryId: id, size: 50 }),
    enabled: !!id,
  });
  const transactions = transactionsData?.content || [];

  if (isInventoryLoading) {
    return <LoadingState message="Loading stock point details..." />;
  }

  if (isInventoryError) {
    return (
      <ErrorState
        title="Failed to load stock point"
        message={inventoryError?.message || 'Inventory record not found or inaccessible.'}
        onRetry={refetchInventory}
      />
    );
  }

  const isCompany = inventory.stockPoint === 'COMPANY';
  const qty = Number(inventory.quantity) || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/inventory">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Inventory Overview">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
                {product?.name || `Product #${inventory.productId}`}
              </h1>
              <Badge variant={isCompany ? 'primary' : 'warning'} size="md">
                {isCompany ? 'Company Central Stock' : 'Dealer Stock Point'}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 font-mono mt-0.5">
              Stock Point ID: #{inventory.id} · Version: v{inventory.version}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {canManage && (
            <>
              <Button
                variant="outline"
                size="md"
                leftIcon={ArrowRightLeft}
                onClick={() => setIsTransferOpen(true)}
                className="font-semibold text-slate-700"
              >
                Transfer
              </Button>

              <Button
                variant="outline"
                size="md"
                leftIcon={SlidersHorizontal}
                onClick={() => setIsAdjustmentOpen(true)}
                className="font-semibold text-slate-700"
              >
                Adjust
              </Button>

              <Button
                variant="primary"
                size="md"
                leftIcon={PlusCircle}
                onClick={() => setIsPurchaseOpen(true)}
                className="shadow-sm font-semibold"
              >
                Inward More
              </Button>
            </>
          )}
        </div>
      </div>

      {/* Main Stats Banner */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {/* Current Available Stock */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Current Available Quantity
            </span>
            <div className="p-2 rounded-lg bg-brand-50 text-brand-700">
              <Boxes className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span
              className={`text-3xl font-black font-mono ${
                qty === 0 ? 'text-slate-400' : qty < 50 ? 'text-amber-700' : 'text-slate-900'
              }`}
            >
              {qty.toLocaleString()}
            </span>
            <span className="text-sm font-medium text-slate-500">{product?.unit || 'units'}</span>
          </div>
        </Card>

        {/* Location / Owner */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Stock Point Owner
            </span>
            <div className="p-2 rounded-lg bg-slate-100 text-slate-700">
              {isCompany ? <Building2 className="h-4 w-4" /> : <Store className="h-4 w-4" />}
            </div>
          </div>
          <div className="mt-3">
            <span className="text-lg font-bold text-slate-900 block truncate">
              {isCompany ? 'Company Central Warehouse' : dealer?.name || `Dealer #${inventory.dealerId}`}
            </span>
            <span className="text-xs text-slate-400 block mt-0.5">
              {isCompany ? 'Organization Tenant Central' : dealer?.shopName ? `Shop: ${dealer.shopName}` : 'Dealer Point'}
            </span>
          </div>
        </Card>

        {/* Total Logged Transactions */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Movement Events
            </span>
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-700">
              <History className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-3xl font-black text-indigo-900 font-mono">
              {transactions.length}
            </span>
            <span className="text-xs text-indigo-600 block mt-0.5">recorded stock movements</span>
          </div>
        </Card>
      </div>

      {/* Grid: Left Product Specs & Right Transaction Audit Trail */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Product & Stock Point Metadata */}
        <div className="lg:col-span-1 space-y-6">
          <Card className="border-slate-200/80 shadow-subtle">
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Package className="h-4 w-4 text-brand-600" />
                Linked Product
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-3.5 text-xs text-slate-600">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Product Name</span>
                <Link to={`/products/${inventory.productId}`} className="font-bold text-brand-700 hover:underline">
                  {product?.name || `Product #${inventory.productId}`}
                </Link>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">SKU Code</span>
                <span className="font-mono font-bold text-slate-900">{product?.sku || '—'}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Unit of Measure</span>
                <span className="font-mono text-slate-800">{product?.unit || 'unit'}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Purchase Rate</span>
                <span className="font-mono text-slate-800">{formatCurrency(product?.purchasePrice)}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Selling Rate</span>
                <span className="font-mono font-bold text-slate-900">{formatCurrency(product?.sellingPrice)}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Lock Version</span>
                <span className="font-mono font-semibold text-slate-700">v{inventory.version}</span>
              </div>

              <div className="flex items-center justify-between">
                <span className="text-slate-400">Last Stock Mutation</span>
                <span className="font-medium text-slate-800">{formatDate(inventory.updatedAt)}</span>
              </div>
            </CardContent>
          </Card>
        </div>

        {/* Right Column: Transaction Movement History for this Stock Point */}
        <div className="lg:col-span-2 space-y-6">
          <Card className="border-slate-200/80 shadow-subtle">
            <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
              <CardTitle className="text-base flex items-center gap-2">
                <History className="h-4 w-4 text-brand-600" />
                Stock Movement History ({transactions.length})
              </CardTitle>
              <Button
                variant="ghost"
                size="sm"
                className="h-8 w-8 p-0"
                onClick={() => {
                  refetchInventory();
                  refetchTransactions();
                }}
                title="Refresh history"
              >
                <RefreshCw className="h-3.5 w-3.5" />
              </Button>
            </CardHeader>

            {isTransactionsLoading ? (
              <div className="p-8 text-center text-xs text-slate-500">Loading stock movements...</div>
            ) : transactions.length === 0 ? (
              <div className="p-8 text-center space-y-2">
                <History className="h-8 w-8 text-slate-300 mx-auto" />
                <p className="text-xs text-slate-500">No stock movements recorded for this point yet.</p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Date &amp; Time</Th>
                      <Th>Movement Type</Th>
                      <Th className="text-right">Quantity Delta</Th>
                      <Th className="text-right">Balance After</Th>
                      <Th>Remarks / Ref</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {transactions.map((tx) => {
                      const delta = Number(tx.quantity) || 0;
                      const isPositive = delta > 0;

                      return (
                        <Tr key={tx.id} className="hover:bg-slate-50/70 text-xs">
                          {/* Date */}
                          <Td className="whitespace-nowrap font-mono text-[11px] text-slate-600">
                            {formatDate(tx.transactionDate || tx.createdAt)}
                          </Td>

                          {/* Type */}
                          <Td>
                            <Badge
                              variant={
                                tx.type === 'PURCHASE' || tx.type === 'TRANSFER_IN' || tx.type === 'RETURN'
                                  ? 'success'
                                  : tx.type === 'ADJUSTMENT'
                                  ? 'warning'
                                  : 'danger'
                              }
                              size="sm"
                            >
                              {tx.type}
                            </Badge>
                          </Td>

                          {/* Delta */}
                          <Td className="text-right font-mono font-bold">
                            <span
                              className={`flex items-center justify-end gap-1 ${
                                isPositive ? 'text-emerald-700' : 'text-rose-700'
                              }`}
                            >
                              {isPositive ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
                              {isPositive ? `+${delta.toLocaleString()}` : delta.toLocaleString()}
                            </span>
                          </Td>

                          {/* Balance After */}
                          <Td className="text-right font-mono font-bold text-slate-900">
                            {Number(tx.balanceAfter).toLocaleString()}
                          </Td>

                          {/* Remarks */}
                          <Td className="text-slate-600 max-w-xs truncate">
                            {tx.remarks || tx.referenceType ? `${tx.referenceType || ''} ${tx.remarks || ''}` : '—'}
                          </Td>
                        </Tr>
                      );
                    })}
                  </Tbody>
                </Table>
              </div>
            )}
          </Card>
        </div>
      </div>

      {/* Modals */}
      <StockPurchaseModal
        isOpen={isPurchaseOpen}
        onClose={() => setIsPurchaseOpen(false)}
        defaultProductId={inventory.productId}
        defaultStockPoint={inventory.stockPoint}
        defaultDealerId={inventory.dealerId}
      />

      <StockTransferModal
        isOpen={isTransferOpen}
        onClose={() => setIsTransferOpen(false)}
        defaultProductId={inventory.productId}
        defaultFromStockPoint={inventory.stockPoint}
        defaultFromDealerId={inventory.dealerId}
      />

      <StockAdjustmentModal
        isOpen={isAdjustmentOpen}
        onClose={() => setIsAdjustmentOpen(false)}
        defaultProductId={inventory.productId}
        defaultStockPoint={inventory.stockPoint}
        defaultDealerId={inventory.dealerId}
      />
    </div>
  );
}

export default InventoryDetailsPage;
