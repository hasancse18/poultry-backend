import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useForm, useFieldArray } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { voucherUpdateSchema } from '../../../schemas/voucherSchemas';
import { voucherService } from '../../../services/voucherService';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { productService } from '../../../services/productService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { formatCurrency } from '../../../utils/formatters';
import {
  FileText,
  ArrowLeft,
  Plus,
  Trash2,
  Save,
  AlertCircle,
  Package,
  Calendar,
  Lock,
} from 'lucide-react';

export function EditVoucherPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');

  // Fetch existing voucher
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

  // Fetch Products
  const { data: productsData } = useQuery({
    queryKey: ['products-for-voucher'],
    queryFn: () => productService.list({ size: 100 }),
  });
  const products = productsData?.content || [];
  const productMap = new Map(products.map((p) => [p.id, p]));

  // Fetch Dealer & Farmer names for header display
  const { data: dealer } = useQuery({
    queryKey: ['dealer-detail', voucher?.dealerId],
    queryFn: () => dealerService.get(voucher.dealerId),
    enabled: !!voucher?.dealerId,
  });

  const { data: farmer } = useQuery({
    queryKey: ['farmer-detail', voucher?.farmerId],
    queryFn: () => farmerService.get(voucher.farmerId),
    enabled: !!voucher?.farmerId,
  });

  const {
    register,
    control,
    handleSubmit,
    watch,
    reset,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(voucherUpdateSchema),
    defaultValues: {
      voucherDate: '',
      discount: 0,
      items: [],
    },
  });

  const { fields, append, remove } = useFieldArray({
    control,
    name: 'items',
  });

  useEffect(() => {
    if (voucher) {
      reset({
        voucherDate: voucher.voucherDate || '',
        discount: Number(voucher.discount) || 0,
        items: (voucher.items || []).map((it) => ({
          productId: it.productId,
          quantity: Number(it.quantity) || 1,
          unitPrice: Number(it.unitPrice) || 0,
        })),
      });
    }
  }, [voucher, reset]);

  const watchedItems = watch('items') || [];
  const watchedDiscount = Number(watch('discount')) || 0;

  const handleProductSelect = (index, prodId) => {
    const idNum = Number(prodId);
    setValue(`items.${index}.productId`, idNum);
    const prod = productMap.get(idNum);
    if (prod && prod.sellingPrice) {
      setValue(`items.${index}.unitPrice`, Number(prod.sellingPrice));
    }
  };

  const calculatedSubtotal = watchedItems.reduce((sum, item) => {
    const q = Number(item.quantity) || 0;
    const p = Number(item.unitPrice) || 0;
    return sum + q * p;
  }, 0);

  const calculatedTotal = Math.max(0, calculatedSubtotal - watchedDiscount);

  const updateMutation = useMutation({
    mutationFn: (payload) => voucherService.update(id, payload),
    onSuccess: (updatedVoucher) => {
      queryClient.setQueryData(['voucher-detail', id], updatedVoucher);
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      navigate(`/vouchers/${id}`);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to update voucher. Please check input values.');
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    updateMutation.mutate({
      voucherDate: data.voucherDate,
      discount: Number(data.discount) || 0,
      items: data.items.map((it) => ({
        productId: Number(it.productId),
        quantity: Number(it.quantity),
        unitPrice: Number(it.unitPrice),
      })),
    });
  };

  if (isVoucherLoading) {
    return <LoadingState message="Loading voucher..." />;
  }

  if (isVoucherError) {
    return (
      <ErrorState
        title="Failed to load voucher"
        message={voucherError?.message || 'Voucher not found or accessible.'}
        onRetry={refetchVoucher}
      />
    );
  }

  // If voucher is NOT in DRAFT status, block editing (Posted transactions are immutable)
  if (voucher.status !== 'DRAFT') {
    return (
      <div className="max-w-xl mx-auto p-8 rounded-2xl bg-amber-50 border border-amber-200 text-center space-y-4 animate-in fade-in">
        <Lock className="h-12 w-12 text-amber-600 mx-auto" />
        <h2 className="text-xl font-bold text-amber-900">Voucher Cannot Be Modified</h2>
        <p className="text-xs text-amber-700 leading-relaxed">
          This voucher is currently in <strong>{voucher.status}</strong> status. Only vouchers in DRAFT status can be modified. Confirmed and posted financial transactions are immutable.
        </p>
        <Link to={`/vouchers/${id}`}>
          <Button variant="primary" size="md">
            Return to Voucher Details
          </Button>
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <Link to={`/vouchers/${id}`}>
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Voucher Details">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">Edit Draft Voucher</h1>
            <p className="text-xs text-slate-500 font-mono">
              Voucher #{voucher.voucherNumber} · ID: #{voucher.id}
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

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        {/* Voucher Info Summary Card */}
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-5 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <FileText className="h-4 w-4 text-brand-600" />
              General Voucher Information
            </CardTitle>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              {/* Dealer */}
              <div>
                <label className="text-xs font-medium text-slate-500 block mb-1">Dispatching Dealer</label>
                <div className="p-2.5 rounded-lg bg-slate-100 text-slate-800 font-semibold text-xs border border-slate-200">
                  {dealer?.name || `Dealer #${voucher.dealerId}`}
                </div>
              </div>

              {/* Farmer */}
              <div>
                <label className="text-xs font-medium text-slate-500 block mb-1">Recipient Farmer</label>
                <div className="p-2.5 rounded-lg bg-slate-100 text-slate-800 font-semibold text-xs border border-slate-200">
                  {farmer?.name || `Farmer #${voucher.farmerId}`}
                </div>
              </div>

              {/* Voucher Date */}
              <div>
                <Input
                  label="Voucher Date"
                  type="date"
                  required
                  error={errors.voucherDate?.message}
                  {...register('voucherDate')}
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Items Card */}
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
            <CardTitle className="text-base flex items-center gap-2">
              <Package className="h-4 w-4 text-brand-600" />
              Distribution Items ({fields.length})
            </CardTitle>
            <Button
              type="button"
              variant="outline"
              size="sm"
              leftIcon={Plus}
              onClick={() => append({ productId: '', quantity: 1, unitPrice: 0 })}
            >
              Add Item
            </Button>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="overflow-x-auto">
              <Table>
                <Thead>
                  <Tr>
                    <Th className="w-1/2">Product Item</Th>
                    <Th className="w-1/6 text-right">Quantity</Th>
                    <Th className="w-1/6 text-right">Unit Rate</Th>
                    <Th className="w-1/6 text-right">Line Total</Th>
                    <Th className="w-10"></Th>
                  </Tr>
                </Thead>
                <Tbody>
                  {fields.map((field, idx) => {
                    const currentProdId = watchedItems[idx]?.productId;
                    const currentProd = productMap.get(Number(currentProdId));
                    const currentQty = Number(watchedItems[idx]?.quantity) || 0;
                    const currentPrice = Number(watchedItems[idx]?.unitPrice) || 0;
                    const lineTotal = currentQty * currentPrice;

                    return (
                      <Tr key={field.id}>
                        {/* Product */}
                        <Td>
                          <Select
                            required
                            error={errors.items?.[idx]?.productId?.message}
                            value={currentProdId || ''}
                            onChange={(e) => handleProductSelect(idx, e.target.value)}
                          >
                            <option value="">Select product...</option>
                            {products.map((p) => (
                              <option key={p.id} value={p.id}>
                                {p.name} ({p.sku}) — {p.unit || 'unit'}
                              </option>
                            ))}
                          </Select>
                          {currentProd && (
                            <span className="text-[11px] text-slate-400 mt-1 block">
                              Unit: {currentProd.unit || 'units'} · SKU: {currentProd.sku}
                            </span>
                          )}
                        </Td>

                        {/* Quantity */}
                        <Td className="text-right">
                          <Input
                            type="number"
                            step="0.01"
                            min="0.01"
                            placeholder="Qty"
                            className="text-right font-mono"
                            required
                            error={errors.items?.[idx]?.quantity?.message}
                            {...register(`items.${idx}.quantity`)}
                          />
                        </Td>

                        {/* Unit Price */}
                        <Td className="text-right">
                          <Input
                            type="number"
                            step="0.01"
                            min="0.00"
                            placeholder="Rate"
                            className="text-right font-mono"
                            required
                            error={errors.items?.[idx]?.unitPrice?.message}
                            {...register(`items.${idx}.unitPrice`)}
                          />
                        </Td>

                        {/* Line Total */}
                        <Td className="text-right font-mono text-sm font-bold text-slate-900">
                          {formatCurrency(lineTotal)}
                        </Td>

                        {/* Delete Row */}
                        <Td className="text-center">
                          {fields.length > 1 && (
                            <Button
                              type="button"
                              variant="ghost"
                              size="sm"
                              className="h-8 w-8 p-0 text-slate-400 hover:text-red-600"
                              onClick={() => remove(idx)}
                              title="Remove item"
                            >
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          )}
                        </Td>
                      </Tr>
                    );
                  })}
                </Tbody>
              </Table>
            </div>
          </CardContent>
        </Card>

        {/* Financial Summary */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6 p-6 rounded-2xl bg-slate-900 text-white shadow-xl">
          <div>
            <span className="text-xs uppercase tracking-widest text-slate-400 font-semibold">
              Financial Breakdown
            </span>
            <div className="mt-2 space-y-1 text-xs text-slate-300">
              <div className="flex items-center gap-2">
                <span>Subtotal Items:</span>
                <span className="font-mono font-bold text-white">{formatCurrency(calculatedSubtotal)}</span>
              </div>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row sm:items-center gap-4">
            <div className="w-40">
              <label className="text-[11px] text-slate-400 font-medium block mb-1">
                Discount (Optional)
              </label>
              <Input
                type="number"
                step="0.01"
                min="0"
                placeholder="0.00"
                className="bg-slate-800 border-slate-700 text-white font-mono text-right"
                {...register('discount')}
              />
            </div>

            <div className="sm:text-right pl-4 sm:border-l border-slate-800">
              <span className="text-xs text-brand-400 font-semibold uppercase tracking-wider block">
                Net Total
              </span>
              <span className="text-3xl font-black font-mono text-white">
                {formatCurrency(calculatedTotal)}
              </span>
            </div>
          </div>
        </div>

        {/* Actions */}
        <div className="flex items-center justify-end gap-3 pt-2">
          <Link to={`/vouchers/${id}`}>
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
            className="shadow-sm font-semibold"
          >
            Save Changes
          </Button>
        </div>
      </form>
    </div>
  );
}

export default EditVoucherPage;
