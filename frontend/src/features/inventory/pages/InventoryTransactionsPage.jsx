import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { inventoryService } from '../../../services/inventoryService';
import { productService } from '../../../services/productService';
import { dealerService } from '../../../services/dealerService';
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
import { formatDate, formatCurrency } from '../../../utils/formatters';
import {
  History,
  ArrowLeft,
  Package,
  Building2,
  Store,
  TrendingUp,
  TrendingDown,
  Boxes,
} from 'lucide-react';

const TRANSACTION_TYPES = [
  { value: '', label: 'All Transaction Types' },
  { value: 'PURCHASE', label: 'PURCHASE (Stock Inward)' },
  { value: 'TRANSFER_IN', label: 'TRANSFER_IN (Received)' },
  { value: 'TRANSFER_OUT', label: 'TRANSFER_OUT (Dispatched)' },
  { value: 'SALE', label: 'SALE (Sold to Farmer/Customer)' },
  { value: 'RETURN', label: 'RETURN (Restocked)' },
  { value: 'ADJUSTMENT', label: 'ADJUSTMENT (Count/Damages)' },
  { value: 'REVERSAL', label: 'REVERSAL (Reversed Event)' },
];

const DEALER_TRANSACTION_TYPES = [
  { value: '', label: 'All Transaction Types' },
  { value: 'PURCHASE', label: 'PURCHASE (Direct from Supplier)' },
  { value: 'SALE', label: 'SALE (Distributed to Farmer)' },
  { value: 'ADJUSTMENT', label: 'ADJUSTMENT (Count/Damages)' },
  { value: 'RETURN', label: 'RETURN (Restocked)' },
  { value: 'REVERSAL', label: 'REVERSAL (Reversed Event)' },
];

export function InventoryTransactionsPage() {
  const { isIndependentDealer } = useAuth();
  const [selectedProduct, setSelectedProduct] = useState('');
  const [selectedType, setSelectedType] = useState('');
  const [selectedDealer, setSelectedDealer] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 20;

  // Fetch products for filter and name lookup
  const { data: productsData } = useQuery({
    queryKey: ['products-all-lookup'],
    queryFn: () => productService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const products = productsData?.content || [];
  const productMap = new Map(products.map((p) => [p.id, p]));

  // Fetch dealers for filter and name lookup
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];
  const dealerMap = new Map(dealers.map((d) => [d.id, d.name]));

  // Fetch Transactions
  const {
    data: transactionsData,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: [
      'inventory-transactions',
      {
        productId: selectedProduct || undefined,
        type: selectedType || undefined,
        dealerId: selectedDealer || undefined,
        page,
        size: pageSize,
      },
    ],
    queryFn: () =>
      inventoryService.transactions({
        productId: selectedProduct || undefined,
        type: selectedType || undefined,
        dealerId: selectedDealer || undefined,
        page,
        size: pageSize,
      }),
  });

  const transactions = transactionsData?.content || [];
  const totalElements = transactionsData?.totalElements || 0;
  const totalPages = transactionsData?.totalPages || 0;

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
              <h1 className="text-2xl font-black text-slate-900 tracking-tight">
                Inventory Audit Trail
              </h1>
              <Badge variant="primary" size="md">
                {totalElements} {totalElements === 1 ? 'event' : 'events'}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 mt-0.5">
              Complete, immutable ledger of all stock purchases, transfers, sales, returns, and adjustments
            </p>
          </div>
        </div>

        <Link to="/inventory">
          <Button variant="outline" size="md" leftIcon={Boxes} className="font-semibold text-slate-700">
            Stock Points Overview
          </Button>
        </Link>
      </div>

      {/* Filter Bar */}
      <Card className="border-slate-200/80 shadow-subtle">
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-12 gap-3">
            {/* Product Filter */}
            <div className={isIndependentDealer ? 'sm:col-span-6' : 'sm:col-span-4'}>
              <Select
                value={selectedProduct}
                onChange={(e) => {
                  setSelectedProduct(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Products &amp; Items</option>
                {products.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name} ({p.sku})
                  </option>
                ))}
              </Select>
            </div>

            {/* Type Filter */}
            <div className={isIndependentDealer ? 'sm:col-span-6' : 'sm:col-span-4'}>
              <Select
                value={selectedType}
                onChange={(e) => {
                  setSelectedType(e.target.value);
                  setPage(0);
                }}
              >
                {(isIndependentDealer ? DEALER_TRANSACTION_TYPES : TRANSACTION_TYPES).map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </Select>
            </div>

            {/* Dealer Filter (Hidden for Independent Dealer) */}
            {!isIndependentDealer && (
              <div className="sm:col-span-4">
                <Select
                  value={selectedDealer}
                  onChange={(e) => {
                    setSelectedDealer(e.target.value);
                    setPage(0);
                  }}
                >
                  <option value="">All Dealers &amp; Central</option>
                  {dealers.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name} ({d.shopName || d.code})
                    </option>
                  ))}
                </Select>
              </div>
            )}
          </div>
        </CardContent>
      </Card>

      {/* Table Data View */}
      {isLoading ? (
        <LoadingState message="Loading audit transaction logs..." />
      ) : isError ? (
        <ErrorState
          title="Failed to load transaction logs"
          message={error?.message || 'There was an error communicating with the backend.'}
          onRetry={refetch}
        />
      ) : transactions.length === 0 ? (
        <EmptyState
          icon={History}
          title="No transactions found"
          message={
            selectedProduct || selectedType || selectedDealer
              ? 'No transaction logs matched your selected filter criteria.'
              : 'No stock transactions have occurred in this tenant yet.'
          }
        />
      ) : (
        <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>Date &amp; Time</Th>
                  <Th>Product Item</Th>
                  <Th>Event Type</Th>
                  <Th className="text-right">Quantity Delta</Th>
                  <Th className="text-right">Balance After</Th>
                  <Th>Location / Dealer</Th>
                  <Th>Reference / Remarks</Th>
                </Tr>
              </Thead>
              <Tbody>
                {transactions.map((tx) => {
                  const prod = productMap.get(tx.productId);
                  const dealerName = tx.dealerId ? dealerMap.get(tx.dealerId) : null;
                  const delta = Number(tx.quantity) || 0;
                  const isPositive = delta > 0;

                  return (
                    <Tr key={tx.id} className="hover:bg-slate-50/70 text-xs">
                      {/* Date */}
                      <Td className="whitespace-nowrap font-mono text-[11px] text-slate-600">
                        {formatDate(tx.transactionDate || tx.createdAt)}
                      </Td>

                      {/* Product */}
                      <Td>
                        <div className="font-bold text-slate-900">
                          <Link to={`/products/${tx.productId}`} className="hover:text-brand-700 hover:underline">
                            {prod?.name || `Product #${tx.productId}`}
                          </Link>
                        </div>
                        <div className="text-[10px] font-mono text-slate-400">
                          SKU: {prod?.sku || '—'}
                        </div>
                      </Td>

                      {/* Type Badge */}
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
                          {isPositive ? `+${delta.toLocaleString()}` : delta.toLocaleString()}{' '}
                          <span className="text-[10px] font-normal text-slate-400">{prod?.unit || ''}</span>
                        </span>
                      </Td>

                      {/* Balance After */}
                      <Td className="text-right font-mono font-black text-slate-900">
                        {Number(tx.balanceAfter).toLocaleString()}{' '}
                        <span className="text-[10px] font-normal text-slate-400">{prod?.unit || ''}</span>
                      </Td>

                      {/* Location / Dealer */}
                      <Td>
                        <div className="flex items-center gap-1.5 text-slate-700">
                          {tx.dealerId ? (
                            <>
                              <Store className="h-3.5 w-3.5 text-indigo-600 shrink-0" />
                              <Link to={`/dealers/${tx.dealerId}`} className="font-medium hover:underline">
                                {dealerName || `Dealer #${tx.dealerId}`}
                              </Link>
                            </>
                          ) : (
                            <>
                              <Building2 className="h-3.5 w-3.5 text-brand-600 shrink-0" />
                              <span className="font-medium">Company Warehouse</span>
                            </>
                          )}
                        </div>
                      </Td>

                      {/* Remarks */}
                      <Td className="text-slate-600 max-w-xs truncate">
                        {tx.remarks ? (
                          <span>{tx.remarks}</span>
                        ) : tx.referenceType ? (
                          <span className="font-mono text-[11px] text-slate-500">
                            {tx.referenceType} #{tx.referenceId || ''}
                          </span>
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
    </div>
  );
}

export default InventoryTransactionsPage;
