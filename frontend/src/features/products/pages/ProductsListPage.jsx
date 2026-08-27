import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { productService } from '../../../services/productService';
import { productCategoryService } from '../../../services/productCategoryService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Card, CardContent } from '../../../components/common/Card';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { formatCurrency } from '../../../utils/formatters';
import {
  Package,
  Plus,
  Search,
  Filter,
  Eye,
  Edit2,
  Trash2,
  Boxes,
  Tag,
  AlertCircle,
  TrendingUp,
} from 'lucide-react';

export function ProductsListPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { isOrgAdmin, isManager } = useAuth();
  const canManage = isOrgAdmin || isManager;

  const [search, setSearch] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [selectedStatus, setSelectedStatus] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 15;

  const [productToDeactivate, setProductToDeactivate] = useState(null);

  // Fetch Product Categories for filter
  const { data: categoriesData } = useQuery({
    queryKey: ['product-categories-all'],
    queryFn: () => productCategoryService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const categories = categoriesData?.content || [];
  const categoryMap = new Map(categories.map((c) => [c.id, c.name]));

  // Fetch Products
  const {
    data: productsData,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: ['products-list', { search, categoryId: selectedCategory, status: selectedStatus, page, size: pageSize }],
    queryFn: () =>
      productService.list({
        search: search.trim() || undefined,
        categoryId: selectedCategory || undefined,
        status: selectedStatus || undefined,
        page,
        size: pageSize,
      }),
  });

  // Deactivate mutation
  const deleteMutation = useMutation({
    mutationFn: (id) => productService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['products-list'] });
      setProductToDeactivate(null);
    },
  });

  const products = productsData?.content || [];
  const totalElements = productsData?.totalElements || 0;
  const totalPages = productsData?.totalPages || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 tracking-tight">Products &amp; Items</h1>
            <Badge variant="primary" size="md">
              {totalElements} {totalElements === 1 ? 'item' : 'items'}
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Standard product definitions, feeds, medicines, and chicks across your tenant
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Link to="/inventory">
            <Button variant="outline" size="md" leftIcon={Boxes} className="font-semibold text-slate-700">
              Stock Points
            </Button>
          </Link>

          {canManage && (
            <Link to="/products/new">
              <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
                Create Product
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Filter & Search Bar */}
      <Card className="border-slate-200/80 shadow-subtle">
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-12 gap-3">
            {/* Search Input */}
            <div className="sm:col-span-6 lg:col-span-5">
              <Input
                placeholder="Search products by name or SKU..."
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                leftIcon={Search}
              />
            </div>

            {/* Category Filter */}
            <div className="sm:col-span-3 lg:col-span-4">
              <Select
                value={selectedCategory}
                onChange={(e) => {
                  setSelectedCategory(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Product Categories</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.code})
                  </option>
                ))}
              </Select>
            </div>

            {/* Status Filter */}
            <div className="sm:col-span-3 lg:col-span-3">
              <Select
                value={selectedStatus}
                onChange={(e) => {
                  setSelectedStatus(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Statuses</option>
                <option value="ACTIVE">Active Only</option>
                <option value="INACTIVE">Inactive Only</option>
              </Select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Table Data View */}
      {isLoading ? (
        <LoadingState message="Loading organization products..." />
      ) : isError ? (
        <ErrorState
          title="Failed to load products"
          message={error?.message || 'There was an error communicating with the backend.'}
          onRetry={refetch}
        />
      ) : products.length === 0 ? (
        <EmptyState
          icon={Package}
          title="No products found"
          message={
            search || selectedCategory || selectedStatus
              ? 'No products matched your search filters. Try adjusting your filter parameters.'
              : 'No products have been registered in this organization yet.'
          }
          action={
            canManage && !search && !selectedCategory && !selectedStatus ? (
              <Button variant="primary" size="md" leftIcon={Plus} onClick={() => navigate('/products/new')}>
                Create First Product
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
                  <Th>Product Details</Th>
                  <Th>Category</Th>
                  <Th>Unit</Th>
                  <Th className="text-right">Purchase Price</Th>
                  <Th className="text-right">Selling Price</Th>
                  <Th className="text-right">Est. Margin</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Actions</Th>
                </Tr>
              </Thead>
              <Tbody>
                {products.map((p) => {
                  const pPrice = Number(p.purchasePrice) || 0;
                  const sPrice = Number(p.sellingPrice) || 0;
                  const margin = sPrice - pPrice;
                  const marginPercent = pPrice > 0 ? ((margin / pPrice) * 100).toFixed(1) : '0';

                  return (
                    <Tr key={p.id} className="hover:bg-slate-50/70 transition-colors">
                      {/* Name & SKU */}
                      <Td>
                        <div className="font-bold text-slate-900 hover:text-brand-700 transition-colors">
                          <Link to={`/products/${p.id}`}>{p.name}</Link>
                        </div>
                        <div className="text-[11px] font-mono text-slate-500 flex items-center gap-1.5 mt-0.5">
                          <Tag className="h-3 w-3 text-slate-400" />
                          <span>SKU: {p.sku}</span>
                        </div>
                      </Td>

                      {/* Category */}
                      <Td>
                        <Badge variant="primary" size="sm">
                          {categoryMap.get(p.categoryId) || `Category #${p.categoryId}`}
                        </Badge>
                      </Td>

                      {/* Unit */}
                      <Td>
                        <span className="font-mono text-xs font-semibold text-slate-700 bg-slate-100 px-2 py-0.5 rounded">
                          {p.unit || 'unit'}
                        </span>
                      </Td>

                      {/* Purchase Price */}
                      <Td className="text-right font-mono text-xs text-slate-700">
                        {formatCurrency(p.purchasePrice)}
                      </Td>

                      {/* Selling Price */}
                      <Td className="text-right font-mono text-xs font-bold text-slate-900">
                        {formatCurrency(p.sellingPrice)}
                      </Td>

                      {/* Margin */}
                      <Td className="text-right">
                        <div
                          className={`text-xs font-semibold font-mono flex items-center justify-end gap-1 ${
                            margin >= 0 ? 'text-emerald-700' : 'text-rose-700'
                          }`}
                        >
                          <TrendingUp className="h-3 w-3" />
                          <span>{marginPercent}%</span>
                        </div>
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge variant={p.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                          {p.status}
                        </Badge>
                      </Td>

                      {/* Actions */}
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1">
                          <Link to={`/products/${p.id}`}>
                            <Button
                              variant="ghost"
                              size="sm"
                              className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                              title="View details"
                            >
                              <Eye className="h-4 w-4" />
                            </Button>
                          </Link>

                          {canManage && (
                            <>
                              <Link to={`/products/${p.id}/edit`}>
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                                  title="Edit product"
                                >
                                  <Edit2 className="h-4 w-4" />
                                </Button>
                              </Link>

                              {p.status === 'ACTIVE' && (
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-8 w-8 p-0 text-slate-400 hover:text-red-600"
                                  title="Deactivate product"
                                  onClick={() => setProductToDeactivate(p)}
                                >
                                  <Trash2 className="h-4 w-4" />
                                </Button>
                              )}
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

      {/* Deactivate Confirmation Modal */}
      {productToDeactivate && (
        <Modal
          isOpen={!!productToDeactivate}
          onClose={() => setProductToDeactivate(null)}
          title={`Deactivate Product: ${productToDeactivate.name}`}
          description="Are you sure you want to deactivate this product? Inactive products cannot be selected in new vouchers or sales."
        >
          <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1.5">
            <div className="flex justify-between">
              <span className="text-slate-500">Product Name:</span>
              <span className="font-semibold text-slate-900">{productToDeactivate.name}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">SKU Code:</span>
              <span className="font-mono text-slate-900">{productToDeactivate.sku}</span>
            </div>
          </div>

          <ModalFooter>
            <Button
              variant="outline"
              size="md"
              onClick={() => setProductToDeactivate(null)}
              disabled={deleteMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              variant="danger"
              size="md"
              onClick={() => deleteMutation.mutate(productToDeactivate.id)}
              isLoading={deleteMutation.isPending}
            >
              Confirm Deactivation
            </Button>
          </ModalFooter>
        </Modal>
      )}
    </div>
  );
}

export default ProductsListPage;
