import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, Link } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { dealerCreateSchema } from '../../../schemas/dealerSchemas';
import { dealerService } from '../../../services/dealerService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import {
  Building2,
  Phone,
  MapPin,
  CreditCard,
  Store,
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
} from 'lucide-react';

export function CreateDealerPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(dealerCreateSchema),
    defaultValues: {
      name: '',
      username: '',
      password: '',
      email: '',
      phone: '',
      address: '',
      nid: '',
      shopName: '',
      creditLimit: 0.0,
    },
  });

  const createMutation = useMutation({
    mutationFn: (payload) => dealerService.create(payload),
    onSuccess: (newDealer) => {
      queryClient.invalidateQueries({ queryKey: ['dealers-list'] });
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      navigate(`/dealers/${newDealer.id}`);
    },
    onError: (err) => {
      setServerError(
        err.message || 'Failed to create dealer. Please check the information and try again.'
      );
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    const payload = {
      name: data.name.trim(),
      username: data.username.trim(),
      password: data.password,
      email: data.email?.trim() || null,
      phone: data.phone?.trim() || null,
      address: data.address?.trim() || null,
      nid: data.nid?.trim() || null,
      shopName: data.shopName?.trim() || null,
      creditLimit: Number(data.creditLimit || 0),
    };
    createMutation.mutate(payload);
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex items-center gap-3">
        <Link to="/dealers">
          <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Dealers">
            <ArrowLeft className="h-4 w-4" />
          </Button>
        </Link>
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">
            Register New Dealer
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Create an enterprise feed and chick distribution dealer with automatic portal login access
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
              Dealer Business Profile
            </CardTitle>
            <p className="text-xs text-slate-500">
              Enterprise trade details and credit limit allowance
            </p>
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
                helperText="Maximum allowed credit for feed distribution"
                error={errors.creditLimit?.message}
                required
                {...register('creditLimit')}
              />

              <Input
                label="Business Address"
                placeholder="e.g. Thana Road, Kapasia, Gazipur"
                leftIcon={MapPin}
                error={errors.address?.message}
                {...register('address')}
              />
            </div>
          </CardContent>
        </Card>

        {/* Card 2: Login Credentials */}
        <Card className="shadow-md">
          <CardHeader className="p-6 pb-2 border-b border-slate-100">
            <CardTitle className="text-base flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-brand-600" />
              Dealer Portal Login Credentials
            </CardTitle>
            <p className="text-xs text-slate-500">
              The dealer will use these credentials to log in and manage their network
            </p>
          </CardHeader>

          <CardContent className="p-6 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Login Username"
                placeholder="e.g. rahman_dealer"
                leftIcon={User}
                helperText="Unique username for dealer authentication"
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
              placeholder="dealer@example.com"
              leftIcon={Mail}
              error={errors.email?.message}
              {...register('email')}
            />
          </CardContent>

          <div className="p-5 bg-slate-50/70 border-t border-slate-100 flex items-center justify-between">
            <Link to="/dealers">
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
              Register Dealer &amp; Create Login
            </Button>
          </div>
        </Card>
      </form>
    </div>
  );
}

export default CreateDealerPage;
