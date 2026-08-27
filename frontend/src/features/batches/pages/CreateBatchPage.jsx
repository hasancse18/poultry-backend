import React, { useState } from 'react';
import { useNavigate, Link, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { batchCreateSchema } from '../../../schemas/batchSchemas';
import { batchService } from '../../../services/batchService';
import { farmerService } from '../../../services/farmerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import {
  Layers,
  ArrowLeft,
  Save,
  AlertCircle,
  Users,
  Calendar,
  Sparkles,
} from 'lucide-react';

export function CreateBatchPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();
  const { user, isFarmer } = useAuth();
  const [serverError, setServerError] = useState('');

  const paramFarmerId = searchParams.get('farmerId');

  // Fetch Farmers
  const { data: farmersData, isLoading: isFarmersLoading } = useQuery({
    queryKey: ['farmers-all-lookup'],
    queryFn: () => farmerService.list({ size: 200 }),
  });
  const farmers = farmersData?.content || [];

  const todayStr = new Date().toISOString().split('T')[0];

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(batchCreateSchema),
    defaultValues: {
      farmerId: paramFarmerId || (isFarmer && user?.farmerId ? user.farmerId : ''),
      placementDate: todayStr,
      initialQuantity: 1000,
      notes: '',
    },
  });

  const selectedFarmerId = watch('farmerId');
  const selectedFarmer = farmers.find((f) => f.id === Number(selectedFarmerId));

  const createMutation = useMutation({
    mutationFn: (payload) => batchService.create(payload),
    onSuccess: (newBatch) => {
      queryClient.invalidateQueries({ queryKey: ['batches-list'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-batches', String(newBatch.farmerId)] });
      navigate(`/batches/${newBatch.id}`);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to start flock batch. Please check inputs.');
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    createMutation.mutate({
      farmerId: Number(data.farmerId),
      placementDate: data.placementDate,
      initialQuantity: Number(data.initialQuantity),
      notes: data.notes?.trim() || undefined,
    });
  };

  return (
    <div className="max-w-2xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <Link to="/batches">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Batches">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">Start New Flock Batch</h1>
            <p className="text-xs text-slate-500">
              Initialize a new poultry batch for tracking bird growth, daily mortality, and feed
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
        <Card className="border-slate-200/80 shadow-subtle">
          <CardHeader className="p-5 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <Layers className="h-4 w-4 text-brand-600" />
              Batch Details
            </CardTitle>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            {/* Farmer Selection */}
            <div>
              <Select
                label="Assign to Farmer"
                required
                error={errors.farmerId?.message}
                disabled={isFarmersLoading || (isFarmer && !!user?.farmerId)}
                {...register('farmerId')}
              >
                <option value="">Choose farmer...</option>
                {farmers.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} ({f.code || f.phone})
                  </option>
                ))}
              </Select>

              {selectedFarmer && (
                <div className="mt-2 p-3 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-600 space-y-1">
                  <div className="flex justify-between">
                    <span className="text-slate-400">Farm Location:</span>
                    <span className="font-medium text-slate-900">{selectedFarmer.address || '—'}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-400">Assigned Dealer:</span>
                    <span className="font-semibold text-brand-700">Dealer #{selectedFarmer.dealerId}</span>
                  </div>
                </div>
              )}
            </div>

            {/* Placement Date & Initial Birds */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Chicks Placement Date"
                type="date"
                required
                error={errors.placementDate?.message}
                {...register('placementDate')}
              />

              <Input
                label="Initial Day-Old Chicks (Count)"
                type="number"
                min="1"
                step="1"
                placeholder="e.g. 1000"
                required
                error={errors.initialQuantity?.message}
                {...register('initialQuantity')}
              />
            </div>

            {/* Notes */}
            <div>
              <Input
                label="Batch Notes &amp; Flock Breed"
                placeholder="e.g. Cobb 500 Broiler Chicks, Shed 2, Source Hatchery #4"
                error={errors.notes?.message}
                {...register('notes')}
              />
            </div>
          </CardContent>
        </Card>

        {/* Submit Actions */}
        <div className="flex items-center justify-end gap-3 pt-2">
          <Link to="/batches">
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
            Start Flock Batch
          </Button>
        </div>
      </form>
    </div>
  );
}

export default CreateBatchPage;
