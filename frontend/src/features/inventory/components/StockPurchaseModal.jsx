import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { stockPurchaseSchema } from '../../../schemas/inventorySchemas';
import { inventoryService } from '../../../services/inventoryService';
import { productService } from '../../../services/productService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import {
  Boxes,
  PlusCircle,
  AlertCircle,
  Building2,
  Store,
  DollarSign,
  Tag,
} from 'lucide-react';

export function StockPurchaseModal({ isOpen, onClose, defaultProductId, defaultStockPoint, defaultDealerId }) {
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
    resolver: zodResolver(stockPurchaseSchema),
    defaultValues: {
      productId: defaultProductId || '',
      quantity: '',
      unitCost: '',
      stockPoint: initialStockPoint,
      dealerId: initialDealerId,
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

  // Automatically update unitCost when product is selected
  useEffect(() => {
    if (selectedProduct && selectedProduct.purchasePrice) {
      setValue('unitCost', selectedProduct.purchasePrice);
    }
  }, [selectedProduct, setValue]);

  const purchaseMutation = useMutation({
    mutationFn: (payload) => inventoryService.purchase(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['inventory-list'] });
      queryClient.invalidateQueries({ queryKey: ['product-inventory-balances'] });
      queryClient.invalidateQueries({ queryKey: ['inventory-transactions'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to record stock purchase. Please check inputs.');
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

    purchaseMutation.mutate({
      productId: Number(data.productId),
      quantity: Number(data.quantity),
      unitCost: data.unitCost !== '' && data.unitCost !== undefined ? Number(data.unitCost) : undefined,
      stockPoint: isIndependentDealer ? 'DEALER' : data.stockPoint,
      dealerId: resolvedDealerId,
      remarks: data.remarks?.trim() || undefined,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Stock Inward / Procurement"
      description={
        isIndependentDealer
          ? 'Purchase stock directly from company/supplier into your dealership inventory.'
          : 'Record newly purchased or procured items directly into Company or Dealer inventory.'
      }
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

        {/* Stock Point Destination Selection */}
        {isIndependentDealer ? (
          <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-900 flex items-center gap-2.5">
            <Store className="h-4 w-4 text-emerald-600 shrink-0" />
            <div>
              <span className="font-bold block">Independent Dealer Stock</span>
              <span className="text-slate-600">Stock will be received directly into your dealer inventory.</span>
            </div>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <Select
                label="Stock Destination"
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

        {/* Quantity & Unit Cost */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label={`Inward Quantity ${selectedProduct?.unit ? `(${selectedProduct.unit})` : ''}`}
            type="number"
            step="0.01"
            min="0.01"
            placeholder="0.00"
            required
            error={errors.quantity?.message}
            {...register('quantity')}
          />

          <Input
            label="Unit Purchase Cost (৳)"
            type="number"
            step="0.01"
            min="0"
            placeholder="0.00"
            leftIcon={DollarSign}
            helperText={selectedProduct?.purchasePrice ? `Standard: ৳${selectedProduct.purchasePrice}` : ''}
            error={errors.unitCost?.message}
            {...register('unitCost')}
          />
        </div>

        {/* Remarks */}
        <div>
          <Input
            label="Purchase Reference / Supplier Notes"
            placeholder="e.g. Invoice #PO-9042 from Kazi Farms / CP Feed"
            error={errors.remarks?.message}
            {...register('remarks')}
          />
        </div>

        <ModalFooter>
          <Button type="button" variant="outline" size="md" onClick={handleClose} disabled={purchaseMutation.isPending}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={PlusCircle}
            isLoading={purchaseMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold"
          >
            Inward Stock
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default StockPurchaseModal;
