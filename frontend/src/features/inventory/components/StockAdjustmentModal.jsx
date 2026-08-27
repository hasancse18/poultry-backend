import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { stockAdjustmentSchema } from '../../../schemas/inventorySchemas';
import { inventoryService } from '../../../services/inventoryService';
import { productService } from '../../../services/productService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import {
  SlidersHorizontal,
  AlertCircle,
  Building2,
  Store,
  HelpCircle,
} from 'lucide-react';

export function StockAdjustmentModal({ isOpen, onClose, defaultProductId, defaultStockPoint, defaultDealerId }) {
  const queryClient = useQueryClient();
  const { isIndependentDealer, user } = useAuth();
  const [serverError, setServerError] = useState('');

  // Fetch active products
  const { data: productsData, isLoading: isProductsLoading } = useQuery({
    queryKey: ['products-for-inventory'],
    queryFn: () => productService.list({ status: 'ACTIVE', size: 100 }),
    enabled: isOpen,
  });
  const products = productsData?.content || [];

  // Fetch active dealers
  const { data: dealersData, isLoading: isDealersLoading } = useQuery({
    queryKey: ['dealers-for-inventory'],
    queryFn: () => dealerService.list({ size: 100 }),
    enabled: isOpen && !isIndependentDealer,
  });
  const dealers = dealersData?.content || [];

  const initialStockPoint = isIndependentDealer ? 'DEALER' : (defaultStockPoint || 'COMPANY');
  const initialDealerId = isIndependentDealer
    ? (user?.dealerId ? String(user.dealerId) : (defaultDealerId || ''))
    : (defaultDealerId || '');

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(stockAdjustmentSchema),
    defaultValues: {
      productId: defaultProductId || '',
      quantity: '',
      stockPoint: initialStockPoint,
      dealerId: initialDealerId,
      reason: '',
      remarks: '',
    },
  });

  const selectedStockPoint = watch('stockPoint');
  const selectedProductId = watch('productId');
  const selectedProduct = products.find((p) => p.id === Number(selectedProductId));

  useEffect(() => {
    if (isOpen) {
      const sp = isIndependentDealer ? 'DEALER' : (defaultStockPoint || 'COMPANY');
      const dId = isIndependentDealer
        ? (user?.dealerId ? String(user.dealerId) : (defaultDealerId || ''))
        : (defaultDealerId || '');
      setValue('stockPoint', sp);
      setValue('dealerId', dId);
    }
  }, [isOpen, isIndependentDealer, user?.dealerId, defaultStockPoint, defaultDealerId, setValue]);

  const adjustmentMutation = useMutation({
    mutationFn: (payload) => inventoryService.adjust(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['inventory-list'] });
      queryClient.invalidateQueries({ queryKey: ['product-inventory-balances'] });
      queryClient.invalidateQueries({ queryKey: ['inventory-transactions'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to adjust stock. Check that stock does not fall below zero.');
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    const resolvedDealerId = isIndependentDealer
      ? (user?.dealerId || Number(data.dealerId) || null)
      : (data.stockPoint === 'DEALER' ? Number(data.dealerId) : null);

    adjustmentMutation.mutate({
      productId: Number(data.productId),
      quantity: Number(data.quantity),
      stockPoint: isIndependentDealer ? 'DEALER' : data.stockPoint,
      dealerId: resolvedDealerId,
      reason: data.reason?.trim() || undefined,
      remarks: data.remarks?.trim() || undefined,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Stock Balance Adjustment"
      description="Adjust inventory balance for physical audit reconciliation, damaged stock, or count variances."
      maxWidth="max-w-lg"
    >
      {serverError && (
        <div className="flex items-start gap-2.5 p-3.5 mb-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{serverError}</div>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* Product Selection */}
        <div>
          <Select
            label="Select Product"
            required
            error={errors.productId?.message}
            disabled={isProductsLoading}
            {...register('productId')}
          >
            <option value="">Choose product...</option>
            {products.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name} ({p.sku}) — {p.unit || 'unit'}
              </option>
            ))}
          </Select>
        </div>

        {/* Stock Point Selection */}
        {isIndependentDealer ? (
          <div className="p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-800 flex items-center gap-2.5">
            <Store className="h-4 w-4 text-brand-600 shrink-0" />
            <div>
              <span className="font-bold block">Independent Dealer Stock</span>
              <span className="text-slate-500">Adjusting dealership stock point.</span>
            </div>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <Select
                label="Stock Location"
                required
                error={errors.stockPoint?.message}
                {...register('stockPoint')}
              >
                <option value="COMPANY">Company Warehouse</option>
                <option value="DEALER">Dealer Stock Point</option>
              </Select>
            </div>

            {selectedStockPoint === 'DEALER' ? (
              <div>
                <Select
                  label="Target Dealer"
                  required
                  error={errors.dealerId?.message}
                  disabled={isDealersLoading}
                  {...register('dealerId')}
                >
                  <option value="">Select dealer...</option>
                  {dealers.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name} ({d.shopName || d.code})
                    </option>
                  ))}
                </Select>
              </div>
            ) : (
              <div className="flex items-center text-xs text-slate-500 bg-slate-50 border border-slate-200 rounded-lg p-2.5 mt-5">
                <Building2 className="h-4 w-4 text-brand-600 mr-2 shrink-0" />
                Central Organization Stock
              </div>
            )}
          </div>
        )}

        {/* Quantity (Positive or Negative) */}
        <div>
          <Input
            label={`Adjustment Quantity ${selectedProduct?.unit ? `(${selectedProduct.unit})` : ''}`}
            type="number"
            step="0.01"
            placeholder="e.g. +10 or -5"
            required
            helperText="Enter a positive number to add stock (e.g. +50), or negative to write off (e.g. -10)"
            error={errors.quantity?.message}
            {...register('quantity')}
          />
        </div>

        {/* Reason */}
        <div>
          <Select
            label="Adjustment Reason"
            required
            error={errors.reason?.message}
            {...register('reason')}
          >
            <option value="">Select reason...</option>
            <option value="PHYSICAL_AUDIT">Physical Stock Count Audit</option>
            <option value="DAMAGED_EXPIRED">Damaged / Expired Goods</option>
            <option value="SPILLAGE_LOSS">Spillage / Transit Loss</option>
            <option value="CORRECTION">Manual Count Correction</option>
            <option value="OTHER">Other Reason</option>
          </Select>
        </div>

        {/* Remarks */}
        <div>
          <Input
            label="Audit Notes / Remarks"
            placeholder="e.g. Broken packaging write-off approved by manager"
            error={errors.remarks?.message}
            {...register('remarks')}
          />
        </div>

        <ModalFooter>
          <Button type="button" variant="outline" size="md" onClick={handleClose} disabled={adjustmentMutation.isPending}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={SlidersHorizontal}
            isLoading={adjustmentMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold"
          >
            Apply Adjustment
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default StockAdjustmentModal;
