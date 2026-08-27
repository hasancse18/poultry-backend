import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate } from 'react-router-dom';
import { organizationCreateSchema } from '../../schemas/organizationSchemas';
import { organizationService } from '../../services/organizationService';
import { Button } from '../../components/common/Button';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { Badge } from '../../components/common/Badge';
import {
  Building2,
  ShieldCheck,
  CheckCircle2,
  ArrowRight,
  ArrowLeft,
  Lock,
  User,
  Mail,
  Phone,
  MapPin,
  Sparkles,
  Eye,
  EyeOff,
  AlertCircle,
  LogIn,
  Check,
} from 'lucide-react';

export function RegisterOrganizationPage() {
  const navigate = useNavigate();
  const [currentStep, setCurrentStep] = useState(1);
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [createdOrg, setCreatedOrg] = useState(null);

  const {
    register,
    handleSubmit,
    watch,
    trigger,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(organizationCreateSchema),
    mode: 'onChange',
    defaultValues: {
      name: '',
      code: '',
      type: 'POULTRY_COMPANY',
      contactName: '',
      contactEmail: '',
      contactPhone: '',
      address: '',
      adminUsername: '',
      adminPassword: '',
      adminFullName: '',
      adminEmail: '',
      adminPhone: '',
      dealerPhone: '',
      dealerNid: '',
      dealerShopName: '',
    },
  });

  const formValues = watch();

  const handleNextStep = async () => {
    setServerError('');
    if (currentStep === 1) {
      const isStep1Valid = await trigger([
        'name',
        'code',
        'type',
        'contactName',
        'contactEmail',
        'contactPhone',
        'address',
      ]);
      if (isStep1Valid) setCurrentStep(2);
    } else if (currentStep === 2) {
      const isStep2Valid = await trigger([
        'adminUsername',
        'adminPassword',
        'adminFullName',
        'adminEmail',
        'adminPhone',
        'dealerPhone',
        'dealerNid',
        'dealerShopName',
      ]);
      if (isStep2Valid) setCurrentStep(3);
    }
  };

  const onSubmit = async (data) => {
    setServerError('');
    setIsSubmitting(true);
    try {
      const payload = {
        name: data.name.trim(),
        code: data.code.trim().toUpperCase(),
        type: data.type,
        contactName: data.contactName?.trim() || null,
        contactEmail: data.contactEmail?.trim() || null,
        contactPhone: data.contactPhone?.trim() || null,
        address: data.address?.trim() || null,
        adminUsername: data.adminUsername?.trim() || null,
        adminPassword: data.adminPassword || null,
        adminFullName: data.adminFullName?.trim() || null,
        adminEmail: data.adminEmail?.trim() || null,
        adminPhone: data.adminPhone?.trim() || null,
        dealerPhone: data.dealerPhone?.trim() || null,
        dealerNid: data.dealerNid?.trim() || null,
        dealerShopName: data.dealerShopName?.trim() || null,
      };

      const response = await organizationService.create(payload);
      setCreatedOrg(response);
      setCurrentStep(4);
    } catch (err) {
      setServerError(
        err.message || 'Failed to create organization. Please verify the information and try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  // STEP 4: REGISTRATION SUCCESS SCREEN
  if (currentStep === 4 && createdOrg) {
    return (
      <div className="text-center space-y-6 animate-in fade-in duration-300">
        <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-700 mx-auto ring-8 ring-emerald-50">
          <CheckCircle2 className="h-9 w-9" />
        </div>

        <div className="space-y-1">
          <h2 className="text-2xl font-bold text-slate-900 tracking-tight">
            Organization Created Successfully!
          </h2>
          <p className="text-xs sm:text-sm text-slate-500 max-w-md mx-auto">
            Your tenant workspace is ready. You can now sign in with your new administrator account.
          </p>
        </div>

        <div className="rounded-xl bg-slate-50 border border-slate-200/90 p-5 text-left space-y-3 text-xs">
          <div className="flex items-center justify-between pb-2 border-b border-slate-200">
            <span className="text-slate-500">Organization Name</span>
            <span className="font-bold text-slate-900">{createdOrg.name}</span>
          </div>
          <div className="flex items-center justify-between pb-2 border-b border-slate-200">
            <span className="text-slate-500">Tenant Code</span>
            <span className="font-mono font-bold text-brand-700">{createdOrg.code}</span>
          </div>
          <div className="flex items-center justify-between pb-2 border-b border-slate-200">
            <span className="text-slate-500">Organization Type</span>
            <Badge variant={createdOrg.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}>
              {createdOrg.type === 'POULTRY_COMPANY' ? 'Poultry Company' : 'Independent Dealer'}
            </Badge>
          </div>
          {createdOrg.adminUsername && (
            <div className="flex items-center justify-between">
              <span className="text-slate-500">Admin Username</span>
              <span className="font-mono font-bold text-slate-900">
                @{createdOrg.adminUsername}
              </span>
            </div>
          )}
        </div>

        <div className="pt-2">
          <Link to="/login">
            <Button variant="primary" size="lg" className="w-full shadow-md font-semibold" rightIcon={LogIn}>
              Proceed to Sign In
            </Button>
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Title */}
      <div className="text-left">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Create Your Organization
        </h1>
        <p className="mt-1 text-xs sm:text-sm text-slate-500">
          Register your business and set up your initial administrator account
        </p>
      </div>

      {/* Step Progress Pill */}
      <div className="grid grid-cols-3 gap-2">
        {[
          { step: 1, label: '1. Organization' },
          { step: 2, label: '2. Admin Account' },
          { step: 3, label: '3. Confirmation' },
        ].map((s) => (
          <div
            key={s.step}
            className={`py-2 px-3 rounded-xl border text-center text-xs font-semibold transition-all ${
              currentStep === s.step
                ? 'border-brand-500 bg-brand-50 text-brand-800 ring-2 ring-brand-500/20'
                : currentStep > s.step
                ? 'border-emerald-300 bg-emerald-50 text-emerald-800'
                : 'border-slate-200 bg-slate-50 text-slate-400'
            }`}
          >
            <div className="flex items-center justify-center gap-1">
              {currentStep > s.step ? (
                <Check className="h-3.5 w-3.5 text-emerald-600" />
              ) : null}
              <span>{s.label}</span>
            </div>
          </div>
        ))}
      </div>

      {/* Server Error Alert */}
      {serverError && (
        <div className="flex items-start gap-3 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1 font-medium">{serverError}</div>
        </div>
      )}

      {/* Form Content */}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* STEP 1: ORGANIZATION DETAILS */}
        {currentStep === 1 && (
          <div className="space-y-4 animate-in fade-in">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Organization Name"
                placeholder="e.g. Sonali Poultry Ltd."
                error={errors.name?.message}
                required
                autoFocus
                {...register('name')}
              />

              <Input
                label="Organization Code (Unique)"
                placeholder="e.g. SONALI-AGRO"
                helperText="2-50 letters, digits, dash or underscore"
                error={errors.code?.message}
                required
                {...register('code')}
              />
            </div>

            <Select
              label="Business Model / Organization Type"
              error={errors.type?.message}
              required
              {...register('type')}
            >
              <option value="POULTRY_COMPANY">
                Poultry Company (Manages multiple dealers &amp; farmer batches)
              </option>
              <option value="DEALER">
                Independent Dealer (Standalone dealer managing assigned farmers)
              </option>
            </Select>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Primary Contact Person"
                placeholder="Manager / Owner name"
                leftIcon={User}
                error={errors.contactName?.message}
                {...register('contactName')}
              />

              <Input
                label="Contact Email"
                type="email"
                placeholder="contact@company.com"
                leftIcon={Mail}
                error={errors.contactEmail?.message}
                {...register('contactEmail')}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Contact Phone"
                placeholder="017xxxxxxxx"
                leftIcon={Phone}
                error={errors.contactPhone?.message}
                {...register('contactPhone')}
              />

              <Input
                label="Business Address"
                placeholder="District, Country"
                leftIcon={MapPin}
                error={errors.address?.message}
                {...register('address')}
              />
            </div>

            <div className="pt-4 border-t border-slate-100 flex items-center justify-between">
              <Link
                to="/login"
                className="text-xs font-semibold text-slate-500 hover:text-brand-600 transition-colors"
              >
                Already have an account? Sign In
              </Link>

              <Button
                type="button"
                variant="primary"
                size="md"
                onClick={handleNextStep}
                rightIcon={ArrowRight}
              >
                Next: Admin Account
              </Button>
            </div>
          </div>
        )}

        {/* STEP 2: INITIAL ADMIN USER ACCOUNT */}
        {currentStep === 2 && (
          <div className="space-y-4 animate-in fade-in">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Admin Username"
                placeholder="e.g. sonali_admin"
                leftIcon={User}
                helperText="3-100 characters"
                error={errors.adminUsername?.message}
                required
                autoFocus
                {...register('adminUsername')}
              />

              <div className="relative">
                <Input
                  label="Admin Password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="••••••••"
                  leftIcon={Lock}
                  helperText="Min 8 characters"
                  error={errors.adminPassword?.message}
                  required
                  {...register('adminPassword')}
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

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Input
                label="Admin Full Name"
                placeholder="e.g. John Doe"
                error={errors.adminFullName?.message}
                {...register('adminFullName')}
              />

              <Input
                label="Admin Email"
                type="email"
                placeholder="admin@company.com"
                leftIcon={Mail}
                error={errors.adminEmail?.message}
                {...register('adminEmail')}
              />

              <Input
                label="Admin Phone"
                placeholder="017xxxxxxxx"
                leftIcon={Phone}
                error={errors.adminPhone?.message}
                {...register('adminPhone')}
              />
            </div>

            {formValues.type === 'DEALER' && (
              <div className="p-4 rounded-xl bg-amber-50/70 border border-amber-200/80 space-y-3">
                <span className="text-xs font-bold text-amber-900 flex items-center gap-1.5">
                  <Sparkles className="h-4 w-4" /> Dealer Shop Details
                </span>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <Input
                    label="Shop Name"
                    placeholder="Enterprise name"
                    error={errors.dealerShopName?.message}
                    {...register('dealerShopName')}
                  />
                  <Input
                    label="NID / Tax ID"
                    placeholder="National ID"
                    error={errors.dealerNid?.message}
                    {...register('dealerNid')}
                  />
                  <Input
                    label="Dealer Phone"
                    placeholder="Contact phone"
                    error={errors.dealerPhone?.message}
                    {...register('dealerPhone')}
                  />
                </div>
              </div>
            )}

            <div className="pt-4 border-t border-slate-100 flex items-center justify-between">
              <Button
                type="button"
                variant="outline"
                size="md"
                onClick={() => setCurrentStep(1)}
                leftIcon={ArrowLeft}
              >
                Back
              </Button>

              <Button
                type="button"
                variant="primary"
                size="md"
                onClick={handleNextStep}
                rightIcon={ArrowRight}
              >
                Review &amp; Confirm
              </Button>
            </div>
          </div>
        )}

        {/* STEP 3: REVIEW & CREATE */}
        {currentStep === 3 && (
          <div className="space-y-4 animate-in fade-in">
            <div className="rounded-xl bg-slate-50 border border-slate-200/80 p-4 space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <span className="text-slate-400 block">Organization Name:</span>
                  <span className="font-bold text-slate-900">{formValues.name}</span>
                </div>
                <div>
                  <span className="text-slate-400 block">Tenant Code:</span>
                  <span className="font-mono font-bold text-brand-700">{formValues.code}</span>
                </div>
                <div>
                  <span className="text-slate-400 block">Business Type:</span>
                  <Badge variant={formValues.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}>
                    {formValues.type === 'POULTRY_COMPANY' ? 'Poultry Company' : 'Independent Dealer'}
                  </Badge>
                </div>
                <div>
                  <span className="text-slate-400 block">Admin Username:</span>
                  <span className="font-mono font-bold text-slate-900">
                    @{formValues.adminUsername}
                  </span>
                </div>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-brand-50 border border-brand-200/70 text-xs text-brand-900">
              <p className="font-semibold">Ready to Create:</p>
              <p className="text-brand-700 text-[11px] mt-0.5">
                Standard product categories will be configured and your administrator account will be activated immediately.
              </p>
            </div>

            <div className="pt-4 border-t border-slate-100 flex items-center justify-between">
              <Button
                type="button"
                variant="outline"
                size="md"
                onClick={() => setCurrentStep(2)}
                disabled={isSubmitting}
                leftIcon={ArrowLeft}
              >
                Back
              </Button>

              <Button
                type="submit"
                variant="primary"
                size="lg"
                className="shadow-md font-semibold"
                isLoading={isSubmitting}
              >
                {isSubmitting ? 'Creating Organization...' : 'Create My Organization'}
              </Button>
            </div>
          </div>
        )}
      </form>
    </div>
  );
}

export default RegisterOrganizationPage;
