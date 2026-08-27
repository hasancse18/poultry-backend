import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, useSearchParams, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { farmerCreateSchema } from '../../../schemas/farmerSchemas';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Badge } from '../../../components/common/Badge';
import {
  Users,
  Building2,
  Phone,
  MapPin,
  FileText,
  ArrowLeft,
  UserPlus,
  AlertCircle,
  User,
  Lock,
  Mail,
  Eye,
  EyeOff,
  KeyRound,
  CheckCircle2,
} from 'lucide-react';

export function CreateFarmerPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();
  const { user, isDealer } = useAuth();
  const [serverError, setServerError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const preselectedDealerId = searchParams.get('dealerId') || '';

  // Fetch available active dealers
  const { data: dealersData, isLoading: isDealersLoading } = useQuery({
    queryKey: ['dealers-for-farmer-creation'],
    queryFn: () => dealerService.list({ status: 'ACTIVE', size: 100 }),
  });
  const dealers = dealersData?.content || [];

  // Determine if there is a forced / single dealer context (e.g. independent dealer org or logged in dealer)
  const lockedDealerId =
    user?.dealerId ||
    (dealers.length === 1 ? Number(dealers[0].id) : null) ||
    (preselectedDealerId ? Number(preselectedDealerId) : null);

  const {
    register,
    handleSubmit,
    setValue,
    watch,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(farmerCreateSchema),
    defaultValues: {
      dealerId: lockedDealerId || '',
      name: '',
      username: '',
      password: '',
      email: '',
      phone: '',
      address: '',
      village: '',
      nid: '',
    },
  });

  const selectedDealerId = watch('dealerId');

  // Automatically default select dealer for independent dealer organization or logged in dealer
  useEffect(() => {
    if (lockedDealerId) {
      setValue('dealerId', Number(lockedDealerId));
    } else if (dealers.length === 1) {
      setValue('dealerId', Number(dealers[0].id));
    }
  }, [lockedDealerId, dealers, setValue]);

  const createMutation = useMutation({
    mutationFn: (payload) => farmerService.create(payload),
    onSuccess: (newFarmer) => {
      queryClient.invalidateQueries({ queryKey: ['farmers-list'] });
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      navigate(`/farmers/${newFarmer.id}`);
    },
    onError: (err) => {
      setServerError(
        err.message || 'Failed to create farmer profile. Please check the inputs and try again.'
      );
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    const effectiveDealerId =
      lockedDealerId ||
      Number(data.dealerId || (dealers.length === 1 ? dealers[0].id : preselectedDealerId));

    const payload = {
      dealerId: Number(effectiveDealerId),
      name: data.name.trim(),
      username: data.username.trim(),
      password: data.password,
      email: data.email?.trim() || null,
      phone: data.phone?.trim() || null,
      address: data.address?.trim() || null,
      village: data.village?.trim() || null,
      nid: data.nid?.trim() || null,
    };
    createMutation.mutate(payload);
  };

  const selectedDealerObj = dealers.find((d) => Number(d.id) === Number(selectedDealerId || lockedDealerId));

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex items-center gap-3">
        <Link to="/farmers">
          <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Farmers">
            <ArrowLeft className="h-4 w-4" />
          </Button>
        </Link>
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
            Register New Farmer
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Create a farmer profile and provision portal login credentials tied to their assigned dealer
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
              Farmer Details &amp; Dealer Assignment
            </CardTitle>
            <p className="text-xs text-slate-500">
              Every farmer is mapped to a registered dealer for distribution vouchers &amp; feed intake
            </p>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            {/* Dealer Selector with Auto-Default Selection for Independent Dealer Orgs */}
            {lockedDealerId && selectedDealerObj ? (
              <div className="p-4 rounded-xl bg-brand-50/60 border border-brand-200 space-y-1.5">
                <div className="flex items-center justify-between">
                  <label className="text-xs font-semibold text-brand-900 flex items-center gap-1.5">
                    <Building2 className="h-4 w-4 text-brand-600" />
                    Assigned Dealer Enterprise
                  </label>
                  <Badge variant="primary" size="sm" className="bg-brand-600 text-white font-medium flex items-center gap-1">
                    <CheckCircle2 className="h-3 w-3" />
                    Auto-Selected Enterprise
                  </Badge>
                </div>
                <div className="font-bold text-slate-900 text-sm">
                  {selectedDealerObj.name} {selectedDealerObj.shopName ? `(${selectedDealerObj.shopName})` : ''}
                </div>
                <p className="text-xs text-slate-500">
                  {user?.dealerId
                    ? 'Defaulted to your dealer enterprise account.'
                    : 'Defaulted to the organization’s primary dealer enterprise.'}
                </p>
                <input type="hidden" value={selectedDealerObj.id} {...register('dealerId')} />
              </div>
            ) : (
              <Select
                label="Assigned Dealer Enterprise"
                error={errors.dealerId?.message}
                required
                disabled={isDealersLoading}
                {...register('dealerId')}
              >
                <option value="">
                  {isDealersLoading ? 'Loading dealers...' : '-- Select Dealer Enterprise --'}
                </option>
                {dealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} {d.shopName ? `(${d.shopName})` : ''} - Credit ৳{Number(d.creditLimit || 0).toLocaleString()}
                  </option>
                ))}
              </Select>
            )}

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

        {/* Card 2: Login Credentials */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-brand-600" />
              Farmer Portal Login Credentials
            </CardTitle>
            <p className="text-xs text-slate-500">
              The farmer can log in to view batches, feed receipts, and running ledger balances
            </p>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Login Username"
                placeholder="e.g. rafiqul_farm"
                leftIcon={User}
                helperText="Unique username for farmer authentication"
                error={errors.username?.message}
                required
                {...register('username')}
              />

              <div className="relative">
                <Input
                  label="Initial Password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="••••••••"
                  leftIcon={Lock}
                  helperText="At least 6 characters"
                  error={errors.password?.message}
                  required
                  {...register('password')}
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
            </div>

            <Input
              label="Email Address (Optional)"
              type="email"
              placeholder="farmer@example.com"
              leftIcon={Mail}
              error={errors.email?.message}
              {...register('email')}
            />
          </CardContent>

          <div className="p-5 bg-slate-50/70 border-t border-slate-100 flex items-center justify-between">
            <Link to="/farmers">
              <Button type="button" variant="outline" size="md">
                Cancel
              </Button>
            </Link>

            <Button
              type="submit"
              variant="primary"
              size="md"
              className="shadow-sm font-semibold"
              isLoading={createMutation.isPending}
              rightIcon={UserPlus}
            >
              Register Farmer &amp; Create Login
            </Button>
          </div>
        </Card>
      </form>
    </div>
  );
}

export default CreateFarmerPage;
