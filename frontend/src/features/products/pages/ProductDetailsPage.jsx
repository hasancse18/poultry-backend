import React, { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { productService } from '../../../services/productService';
import { productCategoryService } from '../../../services/productCategoryService';
import { inventoryService } from '../../../services/inventoryService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Badge } from '../../../components/common/Badge';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { formatCurrency, formatDate } from '../../../utils/formatters';
import {
  Package,
  ArrowLeft,
  Edit2,
  Tag,
  Boxes,
  DollarSign,
  TrendingUp,
  Building2,
  Calendar,
  Store,
  ArrowRight,
  Plus,
  RefreshCw,
} from 'lucide-react';

export function ProductDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isOrgAdmin, isManager } = useAuth();
  const canManage = isOrgAdmin || isManager;

  // Fetch product
  const {
    data: product,
    isLoading: isProductLoading,
    isError: isProductError,
    error: productError,
    refetch: refetchProduct,
  } = useQuery({
    queryKey: ['product-detail', id],
    queryFn: () => productService.get(id),
    enabled: !!id,
  });

  // Fetch category
  const { data: category } = useQuery({
    queryKey: ['product-category', product?.categoryId],
    queryFn: () => productCategoryService.get(product.categoryId),
    enabled: !!product?.categoryId,
  });

  // Fetch inventory balances for this product
  const {
    data: inventoryData,
    isLoading: isInventoryLoading,
    refetch: refetchInventory,
  } = useQuery({
    queryKey: ['product-inventory-balances', id],
    queryFn: () => inventoryService.list({ productId: id, size: 50 }),
    enabled: !!id,
  });

  // Fetch dealers to resolve dealer names in stock points
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];
  const dealerMap = new Map(dealers.map((d) => [d.id, d.name]));

  if (isProductLoading) {
    return <LoadingState message="Loading product information..." />;
  }

  if (isProductError) {
    return (
      <ErrorState
        title="Failed to load product"
        message={productError?.message || 'Product not found or accessible.'}
        onRetry={refetchProduct}
      />
    );
  }

  const pPrice = Number(product.purchasePrice) || 0;
  const sPrice = Number(product.sellingPrice) || 0;
  const margin = sPrice - pPrice;
  const marginPercent = pPrice > 0 ? ((margin / pPrice) * 100).toFixed(1) : '0';

  const inventoryStockPoints = inventoryData?.content || [];
  const totalStockQuantity = inventoryStockPoints.reduce(
    (sum, item) => sum + (Number(item.quantity) || 0),
    0
  );

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/products">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Products">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">{product.name}</h1>
              <Badge variant={product.status === 'ACTIVE' ? 'success' : 'danger'}>
                {product.status}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 font-mono mt-0.5">
              SKU: {product.sku} · ID: #{product.id}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <Link to={`/inventory?productId=${product.id}`}>
            <Button variant="outline" size="md" leftIcon={Boxes} className="font-semibold text-slate-700">
              Inventory Ledger
            </Button>
          </Link>

          {canManage && (
            <Link to={`/products/${product.id}/edit`}>
              <Button variant="primary" size="md" leftIcon={Edit2} className="shadow-sm font-semibold">
                Edit Product
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Top Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Total Stock in System */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Stock Quantity
            </span>
            <div className="p-2 rounded-lg bg-brand-50 text-brand-700">
              <Boxes className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-2xl font-black text-slate-900 font-mono">
              {totalStockQuantity.toLocaleString()}
            </span>
            <span className="text-xs font-medium text-slate-500">{product.unit || 'units'}</span>
          </div>
        </Card>

        {/* Purchase Price */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Purchase Price
            </span>
            <div className="p-2 rounded-lg bg-slate-100 text-slate-700">
              <DollarSign className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-2xl font-black text-slate-900 font-mono">
              {formatCurrency(product.purchasePrice)}
            </span>
            <span className="text-xs text-slate-400 block mt-0.5">procurement rate</span>
          </div>
        </Card>

        {/* Selling Price */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Selling Price
            </span>
            <div className="p-2 rounded-lg bg-emerald-50 text-emerald-700">
              <DollarSign className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3">
            <span className="text-2xl font-black text-emerald-800 font-mono">
              {formatCurrency(product.sellingPrice)}
            </span>
            <span className="text-xs text-emerald-600 block mt-0.5">standard selling rate</span>
          </div>
        </Card>

        {/* Margin */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Profit Markup
            </span>
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-700">
              <TrendingUp className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-2xl font-black text-indigo-900 font-mono">+{marginPercent}%</span>
            <span className="text-xs text-slate-500 font-mono">({formatCurrency(margin)}/unit)</span>
          </div>
        </Card>
      </div>

      {/* Main Grid: Left Specs & Right Stock Points */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Product Specifications */}
        <div className="lg:col-span-1 space-y-6">
          <Card className="border-slate-200/80 shadow-subtle">
            <CardHeader className="p-5 border-b border-slate-100">
              <CardTitle className="text-base flex items-center gap-2">
                <Package className="h-4 w-4 text-brand-600" />
                Product Details
              </CardTitle>
            </CardHeader>
            <CardContent className="p-5 space-y-3.5 text-xs text-slate-600">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Category</span>
                <span className="font-semibold text-slate-900">
                  {category?.name || `Category #${product.categoryId}`}
                </span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">SKU Code</span>
                <span className="font-mono font-bold text-brand-700">{product.sku}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Unit of Measure</span>
                <span className="font-mono font-medium text-slate-800">{product.unit || 'unit'}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Organization Tenant</span>
                <span className="font-medium text-slate-800">Org #{product.organizationId}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-100">
                <span className="text-slate-400">Created Date</span>
                <span className="font-medium text-slate-800">{formatDate(product.createdAt)}</span>
              </div>

              <div className="flex items-center justify-between">
                <span className="text-slate-400">Last Modified</span>
                <span className="font-medium text-slate-800">{formatDate(product.updatedAt)}</span>
              </div>
            </CardContent>
          </Card>
        </div>

        {/* Right Column: Live Stock Point Balances */}
        <div className="lg:col-span-2 space-y-6">
          <Card className="border-slate-200/80 shadow-subtle">
            <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
              <CardTitle className="text-base flex items-center gap-2">
                <Boxes className="h-4 w-4 text-brand-600" />
                Current Stock by Location ({inventoryStockPoints.length})
              </CardTitle>
              <Button
                variant="ghost"
                size="sm"
                className="h-8 w-8 p-0"
                onClick={() => refetchInventory()}
                title="Refresh balances"
              >
                <RefreshCw className="h-3.5 w-3.5" />
              </Button>
            </CardHeader>

            {isInventoryLoading ? (
              <div className="p-8 text-center text-xs text-slate-500">
                Loading stock point balances...
              </div>
            ) : inventoryStockPoints.length === 0 ? (
              <div className="p-8 text-center space-y-3">
                <Boxes className="h-8 w-8 text-slate-300 mx-auto" />
                <p className="text-xs text-slate-500">
                  No inventory records exist for this product yet. Stock will appear when purchased or inwarded.
                </p>
                {canManage && (
                  <Link to="/inventory">
                    <Button variant="outline" size="sm" leftIcon={Plus}>
                      Go to Inventory Inward
                    </Button>
                  </Link>
                )}
              </div>
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <Thead>
                    <Tr>
                      <Th>Stock Location / Owner</Th>
                      <Th>Stock Type</Th>
                      <Th className="text-right">Available Quantity</Th>
                      <Th>Last Updated</Th>
                      <Th className="text-right">Action</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {inventoryStockPoints.map((stock) => {
                      const isCompany = stock.stockPoint === 'COMPANY';
                      const dealerName = stock.dealerId ? dealerMap.get(stock.dealerId) : null;

                      return (
                        <Tr key={stock.id} className="hover:bg-slate-50/70">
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
                                  {isCompany ? 'Company Central Warehouse' : dealerName || `Dealer #${stock.dealerId}`}
                                </span>
                                <span className="text-[11px] text-slate-400 font-mono">
                                  Stock ID #{stock.id}
                                </span>
                              </div>
                            </div>
                          </Td>

                          {/* Stock Type */}
                          <Td>
                            <Badge variant={isCompany ? 'primary' : 'warning'} size="sm">
                              {isCompany ? 'Company Stock' : 'Dealer Stock'}
                            </Badge>
                          </Td>

                          {/* Quantity */}
                          <Td className="text-right">
                            <span className="font-mono text-sm font-bold text-slate-900">
                              {Number(stock.quantity).toLocaleString()}
                            </span>
                            <span className="text-xs text-slate-400 ml-1.5">{product.unit || 'units'}</span>
                          </Td>

                          {/* Last updated */}
                          <Td className="text-xs text-slate-500">
                            {formatDate(stock.updatedAt)}
                          </Td>

                          {/* Action */}
                          <Td className="text-right">
                            <Link to={`/inventory/${stock.id}`}>
                              <Button
                                variant="ghost"
                                size="sm"
                                className="text-xs text-brand-700 hover:text-brand-800 font-semibold"
                                rightIcon={ArrowRight}
                              >
                                View Stock
                              </Button>
                            </Link>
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
    </div>
  );
}

export default ProductDetailsPage;
