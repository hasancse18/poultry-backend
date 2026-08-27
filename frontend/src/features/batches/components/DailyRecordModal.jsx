import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { dailyRecordSchema } from '../../../schemas/batchSchemas';
import { batchService } from '../../../services/batchService';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import {
  Calendar,
  AlertCircle,
  TrendingDown,
  Wheat,
  Scale,
  Pill,
  ShieldAlert,
  Save,
} from 'lucide-react';

export function DailyRecordModal({ isOpen, onClose, batchId, initialData, currentLiveBirds }) {
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');
  const isEditing = !!initialData?.id;

  const todayStr = new Date().toISOString().split('T')[0];

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(dailyRecordSchema),
    defaultValues: {
      recordDate: todayStr,
      mortality: 0,
      feedRequired: 0,
      feedConsumed: 0,
      medicineUsage: 0,
      vaccineUsage: 0,
      averageWeight: '',
      notes: '',
    },
  });

  useEffect(() => {
    if (initialData) {
      reset({
        recordDate: initialData.recordDate || todayStr,
        mortality: Number(initialData.mortality) || 0,
        feedRequired: Number(initialData.feedRequired) || 0,
        feedConsumed: Number(initialData.feedConsumed) || 0,
        medicineUsage: Number(initialData.medicineUsage) || 0,
        vaccineUsage: Number(initialData.vaccineUsage) || 0,
        averageWeight: initialData.averageWeight !== null && initialData.averageWeight !== undefined ? Number(initialData.averageWeight) : '',
        notes: initialData.notes || '',
      });
    } else {
      reset({
        recordDate: todayStr,
        mortality: 0,
        feedRequired: 0,
        feedConsumed: 0,
        medicineUsage: 0,
        vaccineUsage: 0,
        averageWeight: '',
        notes: '',
      });
    }
  }, [initialData, reset, todayStr]);

  const recordMutation = useMutation({
    mutationFn: (payload) => {
      if (isEditing) {
        return batchService.updateDailyRecord(batchId, initialData.id, payload);
      }
      return batchService.createDailyRecord(batchId, payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['batch-detail', String(batchId)] });
      queryClient.invalidateQueries({ queryKey: ['batch-daily-records', String(batchId)] });
      queryClient.invalidateQueries({ queryKey: ['batches-list'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to save daily farm log record.');
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    recordMutation.mutate({
      recordDate: data.recordDate,
      mortality: Number(data.mortality) || 0,
      feedRequired: Number(data.feedRequired) || 0,
      feedConsumed: Number(data.feedConsumed) || 0,
      medicineUsage: Number(data.medicineUsage) || 0,
      vaccineUsage: Number(data.vaccineUsage) || 0,
      averageWeight: data.averageWeight !== '' && data.averageWeight !== undefined ? Number(data.averageWeight) : undefined,
      notes: data.notes?.trim() || undefined,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title={isEditing ? 'Edit Daily Farm Log' : 'Record Daily Farm Entry'}
      description="Track daily flock mortality, feed consumed, medication, and bird weights."
      maxWidth="max-w-lg"
    >
      {serverError && (
        <div className="flex items-start gap-2.5 p-3.5 mb-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{serverError}</div>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* Date & Mortality */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Log Record Date"
            type="date"
            required
            error={errors.recordDate?.message}
            {...register('recordDate')}
          />

          <Input
            label="Daily Mortality (Birds)"
            type="number"
            min="0"
            step="1"
            placeholder="0"
            helperText={currentLiveBirds ? `Available live birds: ${currentLiveBirds}` : ''}
            error={errors.mortality?.message}
            {...register('mortality')}
          />
        </div>

        {/* Feed Consumed & Feed Required */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Feed Consumed (kg/bags)"
            type="number"
            step="0.01"
            min="0"
            placeholder="0.00"
            leftIcon={Wheat}
            error={errors.feedConsumed?.message}
            {...register('feedConsumed')}
          />

          <Input
            label="Feed Required / Target (kg)"
            type="number"
            step="0.01"
            min="0"
            placeholder="0.00"
            error={errors.feedRequired?.message}
            {...register('feedRequired')}
          />
        </div>

        {/* Average Weight & Medication */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <Input
            label="Avg Bird Weight (kg)"
            type="number"
            step="0.001"
            min="0"
            placeholder="e.g. 1.450"
            leftIcon={Scale}
            error={errors.averageWeight?.message}
            {...register('averageWeight')}
          />

          <Input
            label="Medicine Usage (unit)"
            type="number"
            step="0.01"
            min="0"
            placeholder="0"
            leftIcon={Pill}
            error={errors.medicineUsage?.message}
            {...register('medicineUsage')}
          />

          <Input
            label="Vaccine Usage (dose)"
            type="number"
            step="0.01"
            min="0"
            placeholder="0"
            error={errors.vaccineUsage?.message}
            {...register('vaccineUsage')}
          />
        </div>

        {/* Notes */}
        <div>
          <Input
            label="Daily Observations / Farm Notes"
            placeholder="e.g. Flock active, good water intake, temperature normal"
            error={errors.notes?.message}
            {...register('notes')}
          />
        </div>

        <ModalFooter>
          <Button type="button" variant="outline" size="md" onClick={handleClose} disabled={recordMutation.isPending}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            leftIcon={Save}
            isLoading={recordMutation.isPending || isSubmitting}
            className="shadow-sm font-semibold"
          >
            {isEditing ? 'Save Record Changes' : 'Save Daily Log'}
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default DailyRecordModal;
