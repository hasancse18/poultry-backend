import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { dealerUpdateSchema } from '../../../schemas/dealerSchemas';
import { dealerService } from '../../../services/dealerService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import {
  Building2,
  Phone,
  MapPin,
  CreditCard,
  Store,
  FileText,
  ArrowLeft,
  Save,
  AlertCircle,
  User,
  Mail,
  Lock,
  Eye,
  EyeOff,
  KeyRound,
} from 'lucide-react';

export function EditDealerPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const {
    data: dealer,
    isLoading,
    isError,
    error,
  } = useQuery({
    queryKey: ['dealer-detail', id],
    queryFn: () => dealerService.get(id),
    enabled: !!id,
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(dealerUpdateSchema),
    defaultValues: {
      name: '',
      email: '',
      newPassword: '',
      phone: '',
      address: '',
      nid: '',
      shopName: '',
      creditLimit: 0.0,
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (dealer) {
      reset({
        name: dealer.name || '',
        email: dealer.email || '',
        newPassword: '',
        phone: dealer.phone || '',
        address: dealer.address || '',
        nid: dealer.nid || '',
        shopName: dealer.shopName || '',
        creditLimit: Number(dealer.creditLimit || 0),
        status: dealer.status || 'ACTIVE',
      });
    }
  }, [dealer, reset]);

  const updateMutation = useMutation({
    mutationFn: (payload) => dealerService.update(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['dealers-list'] });
      queryClient.invalidateQueries({ queryKey: ['dealer-detail', id] });
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      navigate(`/dealers/${id}`);
    },
    onError: (err) => {
      setServerError(
        err.message || 'Failed to update dealer profile. Please check your inputs.'
      );
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    const payload = {
      name: data.name.trim(),
      email: data.email?.trim() || null,
      newPassword: data.newPassword?.trim() || null,
      phone: data.phone?.trim() || null,
      address: data.address?.trim() || null,
      nid: data.nid?.trim() || null,
      shopName: data.shopName?.trim() || null,
      creditLimit: Number(data.creditLimit || 0),
      status: data.status,
    };
    updateMutation.mutate(payload);
  };

  if (isLoading) {
    return <LoadingState message="Loading dealer profile..." />;
  }

  if (isError) {
    return (
      <ErrorState
        title="Failed to Load Dealer"
        message={error?.message || 'Could not fetch dealer details.'}
        onRetry={() => window.location.reload()}
      />
    );
  }

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex items-center gap-3">
        <Link to={`/dealers/${id}`}>
          <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Dealer Details">
            <ArrowLeft className="h-4 w-4" />
          </Button>
        </Link>
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
            Edit Dealer: {dealer?.name}
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Update business profile, contact details, status, and portal login credentials
          </p>
        </div>
      </div>

      {/* Server Error Alert */}
      {serverError && (
        <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1">{serverError}</div>
        </div>
      )}

      {/* Form Card */}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        {/* Card 1: Business Profile */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <Building2 className="h-5 w-5 text-brand-600" />
              Dealer Enterprise Profile
            </CardTitle>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Dealer Full Name"
                placeholder="e.g. M/S Rahman Agro"
                leftIcon={Building2}
                error={errors.name?.message}
                required
                autoFocus
                {...register('name')}
              />

              <Input
                label="Shop / Trade Name"
                placeholder="e.g. Rahman Feed Enterprise"
                leftIcon={Store}
                error={errors.shopName?.message}
                {...register('shopName')}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Contact Phone"
                placeholder="017xxxxxxxx"
                leftIcon={Phone}
                helperText="5-50 digits"
                error={errors.phone?.message}
                {...register('phone')}
              />

              <Input
                label="National ID (NID / Tax ID)"
                placeholder="Unique NID in this organization"
                leftIcon={FileText}
                error={errors.nid?.message}
                {...register('nid')}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Credit Limit (BDT ৳)"
                type="number"
                step="0.01"
                min="0"
                placeholder="0.00"
                leftIcon={CreditCard}
                error={errors.creditLimit?.message}
                required
                {...register('creditLimit')}
              />

              <Select
                label="Account Status"
                error={errors.status?.message}
                required
                {...register('status')}
              >
                <option value="ACTIVE">ACTIVE (Authorized for transactions)</option>
                <option value="INACTIVE">INACTIVE (Deactivated / Suspended)</option>
              </Select>
            </div>

            <Input
              label="Business Address"
              placeholder="e.g. Thana Road, Kapasia, Gazipur"
              leftIcon={MapPin}
              error={errors.address?.message}
              {...register('address')}
            />
          </CardContent>
        </Card>

        {/* Card 2: Login & Security Settings */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-brand-600" />
              Dealer Login &amp; Security
            </CardTitle>
            <p className="text-xs text-slate-500">
              Manage portal login username, email, and password updates
            </p>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Login Username (Read-Only)"
                value={dealer.username ? `@${dealer.username}` : 'No username assigned'}
                leftIcon={User}
                disabled
                helperText="Username is permanently tied to dealer record"
              />

              <Input
                label="Notification Email"
                type="email"
                placeholder="dealer@example.com"
                leftIcon={Mail}
                error={errors.email?.message}
                {...register('email')}
              />
            </div>

            <div className="relative">
              <Input
                label="Reset Password (Leave blank to keep current)"
                type={showPassword ? 'text' : 'password'}
                placeholder="••••••••"
                leftIcon={Lock}
                helperText="Enter a new password (min. 6 characters) to reset"
                error={errors.newPassword?.message}
                {...register('newPassword')}
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                className="absolute right-3 top-8 text-slate-400 hover:text-slate-600 transition-colors p-1"
                tabIndex={-1}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </CardContent>

          <div className="p-5 bg-slate-50/70 border-t border-slate-100 flex items-center justify-between">
            <Link to={`/dealers/${id}`}>
              <Button type="button" variant="outline" size="md">
                Cancel
              </Button>
            </Link>

            <Button
              type="submit"
              variant="primary"
              size="md"
              className="shadow-sm font-semibold"
              isLoading={updateMutation.isPending}
              rightIcon={Save}
            >
              Save Changes
            </Button>
          </div>
        </Card>
      </form>
    </div>
  );
}

export default EditDealerPage;
