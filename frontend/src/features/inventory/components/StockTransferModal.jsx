import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { stockTransferSchema } from '../../../schemas/inventorySchemas';
import { inventoryService } from '../../../services/inventoryService';
import { productService } from '../../../services/productService';
import { dealerService } from '../../../services/dealerService';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import {
  ArrowRightLeft,
  AlertCircle,
  Building2,
  Store,
  Boxes,
  ArrowRight,
} from 'lucide-react';

export function StockTransferModal({ isOpen, onClose, defaultProductId, defaultFromStockPoint, defaultFromDealerId }) {
  const queryClient = useQueryClient();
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
    enabled: isOpen,
  });
  const dealers = dealersData?.content || [];

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(stockTransferSchema),
    defaultValues: {
      productId: defaultProductId || '',
      quantity: '',
      fromStockPoint: defaultFromStockPoint || 'COMPANY',
      fromDealerId: defaultFromDealerId || '',
      toStockPoint: 'DEALER',
      toDealerId: '',
      remarks: '',
    },
  });

  const fromStockPoint = watch('fromStockPoint');
  const toStockPoint = watch('toStockPoint');
  const selectedProductId = watch('productId');
  const selectedProduct = products.find((p) => p.id === Number(selectedProductId));

  const transferMutation = useMutation({
    mutationFn: (payload) => inventoryService.transfer(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['inventory-list'] });
      queryClient.invalidateQueries({ queryKey: ['product-inventory-balances'] });
      queryClient.invalidateQueries({ queryKey: ['inventory-transactions'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to execute stock transfer. Check source stock balance.');
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    transferMutation.mutate({
      productId: Number(data.productId),
      quantity: Number(data.quantity),
      fromStockPoint: data.fromStockPoint,
      fromDealerId: data.fromStockPoint === 'DEALER' ? Number(data.fromDealerId) : null,
      toStockPoint: data.toStockPoint,
      toDealerId: data.toStockPoint === 'DEALER' ? Number(data.toDealerId) : null,
      remarks: data.remarks?.trim() || undefined,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Stock Transfer Movement"
      description="Transfer stock items between Company Central Warehouse and Dealer Stock Points."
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
            label="Product to Transfer"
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

        {/* Source Stock Point */}
        <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-3">
          <div className="text-xs font-bold text-slate-700 uppercase tracking-wider flex items-center gap-1.5">
            <Building2 className="h-3.5 w-3.5 text-brand-600" />
            From (Source Stock Point)
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Select required error={errors.fromStockPoint?.message} {...register('fromStockPoint')}>
              <option value="COMPANY">Company Warehouse</option>
              <option value="DEALER">Dealer Stock Point</option>
            </Select>

            {fromStockPoint === 'DEALER' ? (
              <Select
                required
                error={errors.fromDealerId?.message}
                disabled={isDealersLoading}
                {...register('fromDealerId')}
              >
                <option value="">Select source dealer...</option>
                {dealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.shopName || d.code})
                  </option>
                ))}
              </Select>
            ) : (
              <div className="text-xs text-slate-500 flex items-center px-2">Central Warehouse</div>
            )}
          </div>
        </div>

        {/* Destination Stock Point */}
        <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-3">
          <div className="text-xs font-bold text-slate-700 uppercase tracking-wider flex items-center gap-1.5">
            <Store className="h-3.5 w-3.5 text-indigo-600" />
            To (Destination Stock Point)
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Select required error={errors.toStockPoint?.message} {...register('toStockPoint')}>
              <option value="DEALER">Dealer Stock Point</option>
              <option value="COMPANY">Company Warehouse</option>
            </Select>

            {toStockPoint === 'DEALER' ? (
              <Select
                required
                error={errors.toDealerId?.message}
                disabled={isDealersLoading}
                {...register('toDealerId')}
              >
                <option value="">Select destination dealer...</option>
                {dealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.shopName || d.code})
                  </option>
                ))}
              </Select>
            ) : (
              <div className="text-xs text-slate-500 flex items-center px-2">Central Warehouse</div>
            )}
          </div>
        </div>

        {/* Quantity */}
        <div>
          <Input
            label={`Transfer Quantity ${selectedProduct?.unit ? `(${selectedProduct.unit})` : ''}`}
            type="number"
            step="0.01"
            min="0.01"
            placeholder="e.g. 100"
            required
            error={errors.quantity?.message}
            {...register('quantity')}
          />
        </div>

        {/* Remarks */}
        <div>
          <Input
            label="Transfer Notes / Vehicle Ref"
            placeholder="e.g. Delivery Van #4, Dispatched for dealer distribution"
            error={errors.remarks?.message}
            {...register('remarks')}
          />
        </div>

        <ModalFooter>
          <Button type="button" variant="outline" size="md" onClick={handleClose} disabled={transferMutation.isPending}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={ArrowRightLeft}
            isLoading={transferMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold"
          >
            Execute Transfer
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default StockTransferModal;
