import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { productUpdateSchema } from '../../../schemas/productSchemas';
import { productService } from '../../../services/productService';
import { productCategoryService } from '../../../services/productCategoryService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import {
  Package,
  ArrowLeft,
  Save,
  AlertCircle,
  Tag,
  DollarSign,
  Activity,
  CheckCircle,
} from 'lucide-react';

export function EditProductPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');
  const [saveSuccess, setSaveSuccess] = useState(false);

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

  // Fetch categories
  const { data: categoriesData, isLoading: isCategoriesLoading } = useQuery({
    queryKey: ['product-categories-all'],
    queryFn: () => productCategoryService.list({ size: 100 }),
  });
  const categories = categoriesData?.content || [];

  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors, isDirty, isSubmitting },
  } = useForm({
    resolver: zodResolver(productUpdateSchema),
    defaultValues: {
      categoryId: '',
      name: '',
      sku: '',
      unit: '',
      purchasePrice: '',
      sellingPrice: '',
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (product) {
      reset({
        categoryId: product.categoryId || '',
        name: product.name || '',
        sku: product.sku || '',
        unit: product.unit || '',
        purchasePrice: product.purchasePrice || '',
        sellingPrice: product.sellingPrice || '',
        status: product.status || 'ACTIVE',
      });
    }
  }, [product, reset]);

  const updateMutation = useMutation({
    mutationFn: (payload) => productService.update(id, payload),
    onSuccess: (updatedProduct) => {
      queryClient.setQueryData(['product-detail', id], updatedProduct);
      queryClient.invalidateQueries({ queryKey: ['products-list'] });
      setSaveSuccess(true);
      setTimeout(() => {
        setSaveSuccess(false);
        navigate(`/products/${id}`);
      }, 1200);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to update product. Please check the entered data.');
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    setSaveSuccess(false);
    updateMutation.mutate({
      categoryId: Number(data.categoryId),
      name: data.name.trim(),
      sku: data.sku.trim().toUpperCase(),
      unit: data.unit?.trim() || 'unit',
      purchasePrice: Number(data.purchasePrice),
      sellingPrice: Number(data.sellingPrice),
      status: data.status,
    });
  };

  const currentPurchasePrice = Number(watch('purchasePrice')) || 0;
  const currentSellingPrice = Number(watch('sellingPrice')) || 0;
  const currentMargin = currentSellingPrice - currentPurchasePrice;
  const currentMarginPercent =
    currentPurchasePrice > 0 ? ((currentMargin / currentPurchasePrice) * 100).toFixed(1) : '0';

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

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <Link to={`/products/${id}`}>
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Product Details">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">Edit Product</h1>
            <p className="text-xs text-slate-500 font-mono">
              ID: #{product.id} · SKU: {product.sku}
            </p>
          </div>
        </div>
      </div>

      {serverError && (
        <div className="flex items-start gap-2.5 p-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{serverError}</div>
        </div>
      )}

      {saveSuccess && (
        <div className="flex items-center gap-2.5 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold animate-in fade-in">
          <CheckCircle className="h-4 w-4 text-emerald-600 shrink-0" />
          <span>Product updated successfully!</span>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-5 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <Package className="h-4 w-4 text-brand-600" />
              General Information
            </CardTitle>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              {/* Category */}
              <div>
                <Select
                  label="Product Category"
                  required
                  error={errors.categoryId?.message}
                  disabled={isCategoriesLoading}
                  {...register('categoryId')}
                >
                  <option value="">Select category...</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name} ({c.code})
                    </option>
                  ))}
                </Select>
              </div>

              {/* SKU */}
              <div>
                <Input
                  label="SKU Code"
                  placeholder="e.g. FEED-BROILER-STARTER"
                  leftIcon={Tag}
                  required
                  helperText="Alphanumeric, underscores, or dashes"
                  error={errors.sku?.message}
                  {...register('sku')}
                />
              </div>
            </div>

            {/* Product Name */}
            <div>
              <Input
                label="Product Name"
                placeholder="e.g. Broiler Starter Feed (50kg Bag)"
                required
                error={errors.name?.message}
                {...register('name')}
              />
            </div>

            {/* Unit & Status */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <Input
                  label="Stock Unit / Measure"
                  placeholder="e.g. kg, bag, vial, pc, dose"
                  helperText="Unit of measure"
                  error={errors.unit?.message}
                  {...register('unit')}
                />
              </div>

              <div>
                <Select
                  label="Product Status"
                  required
                  error={errors.status?.message}
                  {...register('status')}
                >
                  <option value="ACTIVE">Active (Available for transactions)</option>
                  <option value="INACTIVE">Inactive (Disabled / Archived)</option>
                </Select>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Pricing Card */}
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-5 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <DollarSign className="h-4 w-4 text-brand-600" />
              Default Pricing &amp; Economics
            </CardTitle>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Default Purchase Price"
                type="number"
                step="0.01"
                min="0"
                placeholder="0.00"
                leftIcon={DollarSign}
                required
                error={errors.purchasePrice?.message}
                {...register('purchasePrice')}
              />

              <Input
                label="Default Selling Price"
                type="number"
                step="0.01"
                min="0"
                placeholder="0.00"
                leftIcon={DollarSign}
                required
                error={errors.sellingPrice?.message}
                {...register('sellingPrice')}
              />
            </div>

            {/* Estimated Margin Preview Box */}
            <div className="p-4 rounded-xl bg-slate-50 border border-slate-200/80 flex items-center justify-between text-xs">
              <div className="space-y-0.5">
                <span className="text-slate-500 font-medium">Estimated Margin Per Unit:</span>
                <p className="text-base font-extrabold text-slate-900 font-mono">
                  {currentMargin >= 0 ? `+${currentMargin.toFixed(2)}` : currentMargin.toFixed(2)}
                </p>
              </div>

              <div className="text-right space-y-0.5">
                <span className="text-slate-500 font-medium">Markup Percentage:</span>
                <p
                  className={`text-base font-extrabold font-mono ${
                    currentMargin >= 0 ? 'text-emerald-700' : 'text-rose-700'
                  }`}
                >
                  {currentMarginPercent}%
                </p>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Actions */}
        <div className="flex items-center justify-end gap-3 pt-2">
          <Link to={`/products/${id}`}>
            <Button type="button" variant="outline" size="md">
              Cancel
            </Button>
          </Link>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={Save}
            isLoading={updateMutation.isPending || isSubmitting}
            disabled={!isDirty}
            className="shadow-sm font-semibold"
          >
            Save Changes
          </Button>
        </div>
      </form>
    </div>
  );
}

export default EditProductPage;
