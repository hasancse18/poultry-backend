import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { paymentCreateSchema } from '../../../schemas/paymentSchemas';
import { paymentService } from '../../../services/paymentService';
import { dealerService } from '../../../services/dealerService';
import { farmerService } from '../../../services/farmerService';
import { ledgerService } from '../../../services/ledgerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { formatCurrency } from '../../../utils/formatters';
import {
  CreditCard,
  DollarSign,
  AlertCircle,
  Building2,
  Users,
  CheckCircle,
  Calendar,
} from 'lucide-react';

export function RecordPaymentModal({ isOpen, onClose, defaultFarmerId, defaultDealerId }) {
  const queryClient = useQueryClient();
  const { user, isDealer } = useAuth();
  const [serverError, setServerError] = useState('');

  // Generate an idempotency key for this payment modal instance
  const [idempotencyKey, setIdempotencyKey] = useState(() => `pay-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`);

  // Fetch Farmers
  const { data: farmersData, isLoading: isFarmersLoading } = useQuery({
    queryKey: ['farmers-all-lookup'],
    queryFn: () => farmerService.list({ size: 200 }),
    enabled: isOpen,
  });
  const farmers = farmersData?.content || [];

  // Fetch Dealers
  const { data: dealersData, isLoading: isDealersLoading } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    enabled: isOpen,
  });
  const dealers = dealersData?.content || [];

  const todayStr = new Date().toISOString().split('T')[0];

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(paymentCreateSchema),
    defaultValues: {
      farmerId: defaultFarmerId || '',
      dealerId: defaultDealerId || user?.dealerId || '',
      amount: '',
      paymentMethod: 'CASH',
      referenceNumber: '',
      paymentDate: todayStr,
      notes: '',
    },
  });

  const selectedFarmerId = watch('farmerId');
  const selectedPaymentMethod = watch('paymentMethod');

  // Fetch outstanding balance for selected farmer
  const { data: outstandingData } = useQuery({
    queryKey: ['farmer-outstanding-modal', selectedFarmerId],
    queryFn: () => ledgerService.getOutstanding(selectedFarmerId),
    enabled: isOpen && !!selectedFarmerId,
  });

  useEffect(() => {
    if (defaultFarmerId) {
      setValue('farmerId', Number(defaultFarmerId));
    }
    if (defaultDealerId) {
      setValue('dealerId', Number(defaultDealerId));
    }
  }, [defaultFarmerId, defaultDealerId, setValue]);

  // When farmer is selected, auto-sync dealer if available
  const handleFarmerChange = (e) => {
    const fId = Number(e.target.value);
    setValue('farmerId', fId);
    if (fId) {
      const foundFarmer = farmers.find((f) => f.id === fId);
      if (foundFarmer && foundFarmer.dealerId && !watch('dealerId')) {
        setValue('dealerId', foundFarmer.dealerId);
      }
    }
  };

  const paymentMutation = useMutation({
    mutationFn: (payload) => paymentService.create(payload.farmerId, payload, idempotencyKey),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['farmer-ledger'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-outstanding'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-payments'] });
      queryClient.invalidateQueries({ queryKey: ['vouchers-list'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to record payment.');
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    setIdempotencyKey(`pay-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`);
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    paymentMutation.mutate({
      farmerId: Number(data.farmerId),
      dealerId: Number(data.dealerId),
      amount: Number(data.amount),
      paymentMethod: data.paymentMethod,
      referenceNumber: data.referenceNumber?.trim() || undefined,
      paymentDate: data.paymentDate,
      notes: data.notes?.trim() || undefined,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Record Farmer Payment"
      description="Record a cash, bank, or mobile money collection from a farmer. Credits the farmer's ledger immediately."
      maxWidth="max-w-lg"
    >
      {serverError && (
        <div className="flex items-start gap-2.5 p-3.5 mb-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{serverError}</div>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* Farmer Selection */}
        <div>
          <Select
            label="Select Farmer"
            required
            error={errors.farmerId?.message}
            disabled={isFarmersLoading || !!defaultFarmerId}
            value={watch('farmerId')}
            onChange={handleFarmerChange}
          >
            <option value="">Choose farmer...</option>
            {farmers.map((f) => (
              <option key={f.id} value={f.id}>
                {f.name} ({f.code || f.phone})
              </option>
            ))}
          </Select>
        </div>

        {/* Live Outstanding Balance Indicator */}
        {selectedFarmerId && (
          <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80 flex items-center justify-between text-xs">
            <span className="text-slate-500 font-medium">Current Outstanding Balance:</span>
            <span
              className={`font-mono font-bold text-sm ${
                (outstandingData?.outstandingAmount || 0) > 0 ? 'text-rose-700' : 'text-slate-900'
              }`}
            >
              {formatCurrency(outstandingData?.outstandingAmount || 0)}
            </span>
          </div>
        )}

        {/* Dealer Selection */}
        <div>
          <Select
            label="Collecting Dealer"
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

        {/* Amount & Date */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Payment Amount"
            type="number"
            step="0.01"
            min="0.01"
            placeholder="0.00"
            leftIcon={DollarSign}
            required
            error={errors.amount?.message}
            {...register('amount')}
          />

          <Input
            label="Payment Date"
            type="date"
            required
            error={errors.paymentDate?.message}
            {...register('paymentDate')}
          />
        </div>

        {/* Payment Method & Reference Number */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <Select
              label="Payment Method"
              required
              error={errors.paymentMethod?.message}
              {...register('paymentMethod')}
            >
              <option value="CASH">CASH (Physical Currency)</option>
              <option value="BANK">BANK (Transfer / Cheque)</option>
              <option value="MOBILE_BANKING">MOBILE_BANKING (bKash/Nagad/Rocket)</option>
            </Select>
          </div>

          <div>
            <Input
              label={`Reference / TrxID ${selectedPaymentMethod !== 'CASH' ? '(Required)' : '(Optional)'}`}
              placeholder={selectedPaymentMethod === 'CASH' ? 'Receipt #' : 'e.g. TRX-982314'}
              required={selectedPaymentMethod !== 'CASH'}
              error={errors.referenceNumber?.message}
              {...register('referenceNumber')}
            />
          </div>
        </div>

        {/* Notes */}
        <div>
          <Input
            label="Payment Notes"
            placeholder="e.g. Collected at farm site for feed voucher settlement"
            error={errors.notes?.message}
            {...register('notes')}
          />
        </div>

        <ModalFooter>
          <Button type="button" variant="outline" size="md" onClick={handleClose} disabled={paymentMutation.isPending}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={CreditCard}
            isLoading={paymentMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold bg-emerald-600 hover:bg-emerald-700"
          >
            Record Payment
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default RecordPaymentModal;
