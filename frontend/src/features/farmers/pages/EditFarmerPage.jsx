import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { farmerUpdateSchema } from '../../../schemas/farmerSchemas';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Badge } from '../../../components/common/Badge';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import {
  Users,
  Building2,
  Phone,
  MapPin,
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
  CheckCircle2,
} from 'lucide-react';

export function EditFarmerPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const [serverError, setServerError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  // Fetch farmer data
  const {
    data: farmer,
    isLoading: isFarmerLoading,
    isError,
    error,
  } = useQuery({
    queryKey: ['farmer-detail', id],
    queryFn: () => farmerService.get(id),
    enabled: !!id,
  });

  // Fetch available dealers
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-for-farmer-edit'],
    queryFn: () => dealerService.list({ size: 100 }),
  });
  const dealers = dealersData?.content || [];

  const lockedDealerId =
    user?.dealerId ||
    (dealers.length === 1 ? Number(dealers[0].id) : null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(farmerUpdateSchema),
    defaultValues: {
      dealerId: '',
      name: '',
      email: '',
      newPassword: '',
      phone: '',
      address: '',
      village: '',
      nid: '',
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (farmer) {
      reset({
        dealerId: Number(farmer.dealerId || lockedDealerId || 0),
        name: farmer.name || '',
        email: farmer.email || '',
        newPassword: '',
        phone: farmer.phone || '',
        address: farmer.address || '',
        village: farmer.village || '',
        nid: farmer.nid || '',
        status: farmer.status || 'ACTIVE',
      });
    }
  }, [farmer, lockedDealerId, reset]);

  const updateMutation = useMutation({
    mutationFn: (payload) => farmerService.update(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['farmers-list'] });
      queryClient.invalidateQueries({ queryKey: ['farmer-detail', id] });
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      navigate(`/farmers/${id}`);
    },
    onError: (err) => {
      setServerError(
        err.message || 'Failed to update farmer profile. Please check inputs and try again.'
      );
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    const effectiveDealerId = Number(data.dealerId || farmer?.dealerId || lockedDealerId);
    const payload = {
      dealerId: effectiveDealerId,
      name: data.name.trim(),
      email: data.email?.trim() || null,
      newPassword: data.newPassword?.trim() || null,
      phone: data.phone?.trim() || null,
      address: data.address?.trim() || null,
      village: data.village?.trim() || null,
      nid: data.nid?.trim() || null,
      status: data.status,
    };
    updateMutation.mutate(payload);
  };

  if (isFarmerLoading) {
    return <LoadingState message="Loading farmer profile..." />;
  }

  if (isError) {
    return (
      <ErrorState
        title="Failed to Load Farmer"
        message={error?.message || 'Could not fetch farmer details.'}
        onRetry={() => window.location.reload()}
      />
    );
  }

  const selectedDealerObj = dealers.find(
    (d) => Number(d.id) === Number(farmer?.dealerId || lockedDealerId)
  );

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex items-center gap-3">
        <Link to={`/farmers/${id}`}>
          <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Farmer Details">
            <ArrowLeft className="h-4 w-4" />
          </Button>
        </Link>
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
            Edit Farmer: {farmer?.name}
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Update farm details, village location, assigned dealer, status, and login credentials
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

      {/* Form Cards */}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        {/* Card 1: Farm & Dealer Profile */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <Users className="h-5 w-5 text-brand-600" />
              Farmer Information
            </CardTitle>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              {lockedDealerId && selectedDealerObj ? (
                <div className="p-3.5 rounded-xl bg-brand-50/60 border border-brand-200 space-y-1">
                  <div className="flex items-center justify-between">
                    <label className="text-xs font-semibold text-brand-900 flex items-center gap-1.5">
                      <Building2 className="h-3.5 w-3.5 text-brand-600" />
                      Assigned Dealer Enterprise
                    </label>
                    <Badge variant="primary" size="sm" className="bg-brand-600 text-white font-medium flex items-center gap-1">
                      <CheckCircle2 className="h-3 w-3" />
                      Assigned
                    </Badge>
                  </div>
                  <div className="font-bold text-slate-900 text-sm">
                    {selectedDealerObj.name} {selectedDealerObj.shopName ? `(${selectedDealerObj.shopName})` : ''}
                  </div>
                  <input type="hidden" value={selectedDealerObj.id} {...register('dealerId')} />
                </div>
              ) : (
                <Select
                  label="Assigned Dealer Enterprise"
                  error={errors.dealerId?.message}
                  required
                  {...register('dealerId')}
                >
                  <option value="">-- Select Dealer --</option>
                  {dealers.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name} {d.shopName ? `(${d.shopName})` : ''}
                    </option>
                  ))}
                </Select>
              )}

              <Select
                label="Account Status"
                error={errors.status?.message}
                required
                {...register('status')}
              >
                <option value="ACTIVE">ACTIVE (Authorized for feed vouchers)</option>
                <option value="INACTIVE">INACTIVE (Deactivated / Suspended)</option>
              </Select>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Farmer Full Name"
                placeholder="e.g. Md. Rafiqul Islam"
                leftIcon={Users}
                error={errors.name?.message}
                required
                autoFocus
                {...register('name')}
              />

              <Input
                label="Contact Phone"
                placeholder="017xxxxxxxx"
                leftIcon={Phone}
                helperText="5-50 digits"
                error={errors.phone?.message}
                {...register('phone')}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Village / Farm Location"
                placeholder="e.g. Borobari, Kapasia"
                leftIcon={MapPin}
                error={errors.village?.message}
                {...register('village')}
              />

              <Input
                label="National ID (NID / Tax ID)"
                placeholder="Unique NID in this organization"
                leftIcon={FileText}
                error={errors.nid?.message}
                {...register('nid')}
              />
            </div>

            <Input
              label="Full Postal / Delivery Address"
              placeholder="House, Road, Union, Upazila, District"
              leftIcon={MapPin}
              error={errors.address?.message}
              {...register('address')}
            />
          </CardContent>
        </Card>

        {/* Card 2: Login & Security */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-brand-600" />
              Farmer Login &amp; Security
            </CardTitle>
            <p className="text-xs text-slate-500">
              Manage portal login username, email, and password updates
            </p>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Login Username (Read-Only)"
                value={farmer.username ? `@${farmer.username}` : 'No username assigned'}
                leftIcon={User}
                disabled
                helperText="Username is permanently tied to farmer profile"
              />

              <Input
                label="Notification Email"
                type="email"
                placeholder="farmer@example.com"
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
            <Link to={`/farmers/${id}`}>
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

export default EditFarmerPage;
