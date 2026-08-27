import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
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
import { formatDate } from '../../../utils/formatters';
import { StockPurchaseModal } from '../components/StockPurchaseModal';
import { StockTransferModal } from '../components/StockTransferModal';
import { StockAdjustmentModal } from '../components/StockAdjustmentModal';
import {
  Boxes,
  Building2,
  Store,
  PlusCircle,
  ArrowRightLeft,
  SlidersHorizontal,
  History,
  Eye,
  ArrowRight,
  Package,
  Filter,
  RefreshCw,
} from 'lucide-react';

export function InventoryOverviewPage() {
  const navigate = useNavigate();
  const { isOrgAdmin, isManager, isDealer, isIndependentDealer, user } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  // Filters
  const [stockPointFilter, setStockPointFilter] = useState('');
  const [productFilter, setProductFilter] = useState('');
  const [dealerFilter, setDealerFilter] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 15;

  // Modals state
  const [isPurchaseOpen, setIsPurchaseOpen] = useState(false);
  const [isTransferOpen, setIsTransferOpen] = useState(false);
  const [isAdjustmentOpen, setIsAdjustmentOpen] = useState(false);

  const [modalContext, setModalContext] = useState({
    productId: null,
    stockPoint: null,
    dealerId: null,
  });

  // Fetch products for lookup and filter
  const { data: productsData } = useQuery({
    queryKey: ['products-all-lookup'],
    queryFn: () => productService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const products = productsData?.content || [];
  const productMap = new Map(products.map((p) => [p.id, p]));

  // Fetch dealers for lookup and filter
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];
  const dealerMap = new Map(dealers.map((d) => [d.id, d.name]));

  // Fetch Inventory List
  const {
    data: inventoryData,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: [
      'inventory-list',
      {
        productId: productFilter || undefined,
        stockPoint: stockPointFilter || undefined,
        dealerId: dealerFilter || undefined,
        page,
        size: pageSize,
      },
    ],
    queryFn: () =>
      inventoryService.list({
        productId: productFilter || undefined,
        stockPoint: stockPointFilter || undefined,
        dealerId: dealerFilter || undefined,
        page,
        size: pageSize,
      }),
  });

  const stockRecords = inventoryData?.content || [];
  const totalElements = inventoryData?.totalElements || 0;
  const totalPages = inventoryData?.totalPages || 0;

  // Metric summaries
  const companyItemsCount = stockRecords.filter((s) => s.stockPoint === 'COMPANY').length;
  const dealerItemsCount = stockRecords.filter((s) => s.stockPoint === 'DEALER').length;

  const openPurchaseModal = (stock = null) => {
    if (stock) {
      setModalContext({
        productId: stock.productId,
        stockPoint: stock.stockPoint,
        dealerId: stock.dealerId,
      });
    } else {
      setModalContext({ productId: null, stockPoint: 'COMPANY', dealerId: null });
    }
    setIsPurchaseOpen(true);
  };

  const openTransferModal = (stock = null) => {
    if (stock) {
      setModalContext({
        productId: stock.productId,
        stockPoint: stock.stockPoint,
        dealerId: stock.dealerId,
      });
    } else {
      setModalContext({ productId: null, stockPoint: 'COMPANY', dealerId: null });
    }
    setIsTransferOpen(true);
  };

  const openAdjustmentModal = (stock = null) => {
    if (stock) {
      setModalContext({
        productId: stock.productId,
        stockPoint: stock.stockPoint,
        dealerId: stock.dealerId,
      });
    } else {
      setModalContext({ productId: null, stockPoint: 'COMPANY', dealerId: null });
    }
    setIsAdjustmentOpen(true);
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 tracking-tight">
              Inventory &amp; Stock Points
            </h1>
            <Badge variant="primary" size="md">
              {totalElements} {totalElements === 1 ? 'record' : 'records'}
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Real-time stock point balances across Company Central Warehouse and Dealer Networks
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Link to="/inventory/transactions">
            <Button
              variant="outline"
              size="md"
              leftIcon={History}
              className="font-semibold text-slate-700 shadow-sm"
            >
              Audit Trail
            </Button>
          </Link>

          {canManage && (
            <>
              {!isIndependentDealer && (
                <Button
                  variant="outline"
                  size="md"
                  leftIcon={ArrowRightLeft}
                  onClick={() => openTransferModal()}
                  className="font-semibold text-slate-700"
                >
                  Transfer
                </Button>
              )}

              <Button
                variant="outline"
                size="md"
                leftIcon={SlidersHorizontal}
                onClick={() => openAdjustmentModal()}
                className="font-semibold text-slate-700"
              >
                Adjust
              </Button>

              <Button
                variant="primary"
                size="md"
                leftIcon={PlusCircle}
                onClick={() => openPurchaseModal()}
                className="shadow-sm font-semibold"
              >
                Inward Stock
              </Button>
            </>
          )}
        </div>
      </div>

      {/* Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {/* Total Records */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Stock Points
            </span>
            <div className="p-2 rounded-lg bg-brand-50 text-brand-700">
              <Boxes className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-2xl font-black text-slate-900 font-mono">
              {totalElements}
            </span>
            <span className="text-xs text-slate-400 block mt-0.5">active tracking balances</span>
          </div>
        </Card>

        {/* Company Warehouse Stock */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Company Warehouse Stock
            </span>
            <div className="p-2 rounded-lg bg-emerald-50 text-emerald-700">
              <Building2 className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-2xl font-black text-emerald-800 font-mono">
              {companyItemsCount}
            </span>
            <span className="text-xs text-emerald-600 block mt-0.5">central warehouse items</span>
          </div>
        </Card>

        {/* Dealer Stock */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Dealer Network Stock
            </span>
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-700">
              <Store className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-2xl font-black text-indigo-900 font-mono">
              {dealerItemsCount}
            </span>
            <span className="text-xs text-indigo-600 block mt-0.5">dealer-held inventory points</span>
          </div>
        </Card>
      </div>

      {/* Filter Bar */}
      <Card className="border-slate-200/80 shadow-subtle">
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-12 gap-3">
            {/* Stock Point Filter (Hidden for Independent Dealer) */}
            {!isIndependentDealer && (
              <div className="sm:col-span-4">
                <Select
                  value={stockPointFilter}
                  onChange={(e) => {
                    setStockPointFilter(e.target.value);
                    setPage(0);
                  }}
                >
                  <option value="">All Stock Ownership (Company + Dealer)</option>
                  <option value="COMPANY">Company Stock Only</option>
                  <option value="DEALER">Dealer Stock Only</option>
                </Select>
              </div>
            )}

            {/* Product Filter */}
            <div className={isIndependentDealer ? 'sm:col-span-12' : 'sm:col-span-4'}>
              <Select
                value={productFilter}
                onChange={(e) => {
                  setProductFilter(e.target.value);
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

            {/* Dealer Filter (if dealer stock and not independent dealer) */}
            {!isIndependentDealer && (
              <div className="sm:col-span-4">
                <Select
                  value={dealerFilter}
                  onChange={(e) => {
                    setDealerFilter(e.target.value);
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
            )}
          </div>
        </CardContent>
      </Card>

      {/* Table Data View */}
      {isLoading ? (
        <LoadingState message="Loading inventory balances..." />
      ) : isError ? (
        <ErrorState
          title="Failed to load inventory"
          message={error?.message || 'There was an error communicating with the backend.'}
          onRetry={refetch}
        />
      ) : stockRecords.length === 0 ? (
        <EmptyState
          icon={Boxes}
          title="No inventory records found"
          message={
            stockPointFilter || productFilter || dealerFilter
              ? 'No stock point balances matched your selected filters.'
              : 'No stock has been inwarded yet. Record purchases to populate inventory.'
          }
          action={
            canManage ? (
              <Button variant="primary" size="md" leftIcon={PlusCircle} onClick={() => openPurchaseModal()}>
                Inward First Stock Item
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
                  <Th>Product Item</Th>
                  <Th>Stock Ownership &amp; Location</Th>
                  <Th>Stock Point Type</Th>
                  <Th className="text-right">Available Quantity</Th>
                  <Th>Last Updated</Th>
                  <Th className="text-right">Actions</Th>
                </Tr>
              </Thead>
              <Tbody>
                {stockRecords.map((stock) => {
                  const isCompany = stock.stockPoint === 'COMPANY';
                  const prod = productMap.get(stock.productId);
                  const dealerName = stock.dealerId ? dealerMap.get(stock.dealerId) : null;
                  const qty = Number(stock.quantity) || 0;

                  return (
                    <Tr key={stock.id} className="hover:bg-slate-50/70 transition-colors">
                      {/* Product */}
                      <Td>
                        <div className="font-bold text-slate-900 hover:text-brand-700 transition-colors">
                          <Link to={`/products/${stock.productId}`}>
                            {prod?.name || `Product #${stock.productId}`}
                          </Link>
                        </div>
                        <div className="text-[11px] font-mono text-slate-500 flex items-center gap-1.5 mt-0.5">
                          <Package className="h-3 w-3 text-slate-400" />
                          <span>SKU: {prod?.sku || '—'}</span>
                        </div>
                      </Td>

                      {/* Location / Owner */}
                      <Td>
                        <div className="flex items-center gap-2">
                          {isCompany ? (
                            <Building2 className="h-4 w-4 text-brand-600 shrink-0" />
                          ) : (
                            <Store className="h-4 w-4 text-indigo-600 shrink-0" />
                          )}
                          <div>
                            <span className="font-semibold text-slate-900 block">
                              {isCompany ? (
                                'Company Central Warehouse'
                              ) : stock.dealerId ? (
                                <Link to={`/dealers/${stock.dealerId}`} className="hover:underline">
                                  {dealerName || `Dealer #${stock.dealerId}`}
                                </Link>
                              ) : (
                                'Dealer Stock'
                              )}
                            </span>
                            <span className="text-[11px] text-slate-400 font-mono">
                              Stock ID #{stock.id}
                            </span>
                          </div>
                        </div>
                      </Td>

                      {/* Stock Point Type Badge */}
                      <Td>
                        <Badge variant={isCompany ? 'primary' : 'warning'} size="sm">
                          {isCompany ? 'Company Stock' : 'Dealer Stock'}
                        </Badge>
                      </Td>

                      {/* Quantity */}
                      <Td className="text-right">
                        <span
                          className={`font-mono text-sm font-black ${
                            qty === 0 ? 'text-slate-400' : qty < 50 ? 'text-amber-700' : 'text-slate-900'
                          }`}
                        >
                          {qty.toLocaleString()}
                        </span>
                        <span className="text-xs text-slate-400 ml-1.5">{prod?.unit || 'units'}</span>
                      </Td>

                      {/* Last updated */}
                      <Td className="text-xs text-slate-500">{formatDate(stock.updatedAt)}</Td>

                      {/* Actions */}
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1">
                          <Link to={`/inventory/${stock.id}`}>
                            <Button
                              variant="ghost"
                              size="sm"
                              className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                              title="View stock point details"
                            >
                              <Eye className="h-4 w-4" />
                            </Button>
                          </Link>

                          {canManage && (
                            <>
                              {!isIndependentDealer && (
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                                  title="Transfer from this stock point"
                                  onClick={() => openTransferModal(stock)}
                                >
                                  <ArrowRightLeft className="h-4 w-4" />
                                </Button>
                              )}

                              <Button
                                variant="ghost"
                                size="sm"
                                className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                                title="Adjust this stock point"
                                onClick={() => openAdjustmentModal(stock)}
                              >
                                <SlidersHorizontal className="h-4 w-4" />
                              </Button>
                            </>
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

      {/* Modals */}
      <StockPurchaseModal
        isOpen={isPurchaseOpen}
        onClose={() => setIsPurchaseOpen(false)}
        defaultProductId={modalContext.productId}
        defaultStockPoint={modalContext.stockPoint}
        defaultDealerId={modalContext.dealerId}
      />

      <StockTransferModal
        isOpen={isTransferOpen}
        onClose={() => setIsTransferOpen(false)}
        defaultProductId={modalContext.productId}
        defaultFromStockPoint={modalContext.stockPoint}
        defaultFromDealerId={modalContext.dealerId}
      />

      <StockAdjustmentModal
        isOpen={isAdjustmentOpen}
        onClose={() => setIsAdjustmentOpen(false)}
        defaultProductId={modalContext.productId}
        defaultStockPoint={modalContext.stockPoint}
        defaultDealerId={modalContext.dealerId}
      />
    </div>
  );
}

export default InventoryOverviewPage;
