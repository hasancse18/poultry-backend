import React, { useState, useEffect, useId } from 'react';
import { useNavigate, Link, useSearchParams } from 'react-router-dom';
import { useForm, useFieldArray } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { voucherCreateSchema } from '../../../schemas/voucherSchemas';
import { voucherService } from '../../../services/voucherService';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { productService } from '../../../services/productService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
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
  Building2,
  Users,
  DollarSign,
} from 'lucide-react';

export function CreateVoucherPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();
  const { user, isDealer } = useAuth();
  const [serverError, setServerError] = useState('');

  // Generate an idempotency key for this session
  const [idempotencyKey] = useState(() => `vch-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`);

  const paramFarmerId = searchParams.get('farmerId');
  const paramDealerId = searchParams.get('dealerId');

  // Fetch Dealers
  const { data: dealersData, isLoading: isDealersLoading } = useQuery({
    queryKey: ['dealers-for-voucher'],
    queryFn: () => dealerService.list({ size: 100 }),
  });
  const dealers = dealersData?.content || [];

  // Fetch Farmers
  const { data: farmersData, isLoading: isFarmersLoading } = useQuery({
    queryKey: ['farmers-for-voucher'],
    queryFn: () => farmerService.list({ size: 200 }),
  });
  const farmers = farmersData?.content || [];

  // Fetch Active Products
  const { data: productsData, isLoading: isProductsLoading } = useQuery({
    queryKey: ['products-for-voucher'],
    queryFn: () => productService.list({ status: 'ACTIVE', size: 100 }),
  });
  const products = productsData?.content || [];
  const productMap = new Map(products.map((p) => [p.id, p]));

  const todayStr = new Date().toISOString().split('T')[0];

  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(voucherCreateSchema),
    defaultValues: {
      dealerId: paramDealerId || user?.dealerId || '',
      farmerId: paramFarmerId || '',
      voucherDate: todayStr,
      discount: 0,
      items: [
        {
          productId: '',
          quantity: 1,
          unitPrice: 0,
        },
      ],
    },
  });

  const { fields, append, remove } = useFieldArray({
    control,
    name: 'items',
  });

  const selectedDealerId = watch('dealerId');
  const watchedItems = watch('items') || [];
  const watchedDiscount = Number(watch('discount')) || 0;

  // Filter farmers if dealer is selected
  const availableFarmers = selectedDealerId
    ? farmers.filter((f) => !f.dealerId || String(f.dealerId) === String(selectedDealerId))
    : farmers;

  // Auto-sync dealer when farmer is chosen
  const handleFarmerChange = (e) => {
    const fId = Number(e.target.value);
    setValue('farmerId', fId);
    if (fId) {
      const foundFarmer = farmers.find((f) => f.id === fId);
      if (foundFarmer && foundFarmer.dealerId && !selectedDealerId) {
        setValue('dealerId', foundFarmer.dealerId);
      }
    }
  };

  const handleProductSelect = (index, prodId) => {
    const idNum = Number(prodId);
    setValue(`items.${index}.productId`, idNum);
    const prod = productMap.get(idNum);
    if (prod && prod.sellingPrice) {
      setValue(`items.${index}.unitPrice`, Number(prod.sellingPrice));
    }
  };

  // Calculations
  const calculatedSubtotal = watchedItems.reduce((sum, item) => {
    const q = Number(item.quantity) || 0;
    const p = Number(item.unitPrice) || 0;
    return sum + q * p;
  }, 0);

  const calculatedTotal = Math.max(0, calculatedSubtotal - watchedDiscount);

  const createMutation = useMutation({
    mutationFn: (payload) => voucherService.create(payload, idempotencyKey),
    onSuccess: (newVoucher) => {
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-ledger'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-outstanding'] });
      navigate(`/vouchers/${newVoucher.id}`);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to create voucher. Please verify product selections and stock.');
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    createMutation.mutate({
      dealerId: Number(data.dealerId),
      farmerId: Number(data.farmerId),
      voucherDate: data.voucherDate,
      discount: Number(data.discount) || 0,
      items: data.items.map((it) => ({
        productId: Number(it.productId),
        quantity: Number(it.quantity),
        unitPrice: Number(it.unitPrice),
      })),
    });
  };

  return (
    <div className="max-w-5xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <Link to="/vouchers">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Vouchers">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">Create Distribution Voucher</h1>
            <p className="text-xs text-slate-500">
              Issue feed, medicine, vaccines, or chicks to a registered farmer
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
        {/* Voucher Header Card */}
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
                <Select
                  label="Dispatching Dealer"
                  required
                  error={errors.dealerId?.message}
                  disabled={isDealersLoading || (isDealer && !!user?.dealerId)}
                  {...register('dealerId')}
                >
                  <option value="">Choose dealer...</option>
                  {dealers.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name} ({d.shopName || d.code})
                    </option>
                  ))}
                </Select>
              </div>

              {/* Farmer */}
              <div>
                <Select
                  label="Recipient Farmer"
                  required
                  error={errors.farmerId?.message}
                  disabled={isFarmersLoading}
                  onChange={handleFarmerChange}
                  value={watch('farmerId')}
                >
                  <option value="">Choose farmer...</option>
                  {availableFarmers.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.name} ({f.code || f.phone})
                    </option>
                  ))}
                </Select>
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

        {/* Voucher Items Card */}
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
            {errors.items?.root && (
              <p className="text-xs text-red-600 font-medium">{errors.items.root.message}</p>
            )}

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

        {/* Financial Summary Box */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6 p-6 rounded-2xl bg-slate-900 text-white shadow-xl">
          <div>
            <span className="text-xs uppercase tracking-widest text-slate-400 font-semibold">
              Voucher Financial Breakdown
            </span>
            <div className="mt-2 space-y-1 text-xs text-slate-300">
              <div className="flex items-center gap-2">
                <span>Subtotal Items:</span>
                <span className="font-mono font-bold text-white">{formatCurrency(calculatedSubtotal)}</span>
              </div>
              <div className="flex items-center gap-2">
                <span>Total Items Count:</span>
                <span className="font-mono text-white">{watchedItems.length} line items</span>
              </div>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row sm:items-center gap-4">
            {/* Discount */}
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

            {/* Net Total */}
            <div className="sm:text-right pl-4 sm:border-l border-slate-800">
              <span className="text-xs text-brand-400 font-semibold uppercase tracking-wider block">
                Net Voucher Amount
              </span>
              <span className="text-3xl font-black font-mono text-white">
                {formatCurrency(calculatedTotal)}
              </span>
            </div>
          </div>
        </div>

        {/* Submit Actions */}
        <div className="flex items-center justify-end gap-3 pt-2">
          <Link to="/vouchers">
            <Button type="button" variant="outline" size="md">
              Cancel
            </Button>
          </Link>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={Save}
            isLoading={createMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold"
          >
            Save Draft Voucher
          </Button>
        </div>
      </form>
    </div>
  );
}

export default CreateVoucherPage;
