import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, Link } from 'react-router-dom';
import { organizationCreateSchema } from '../../../schemas/organizationSchemas';
import { organizationService } from '../../../services/organizationService';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Badge } from '../../../components/common/Badge';
import {
  Building2,
  User,
  Check,
  ArrowRight,
  ArrowLeft,
  ShieldCheck,
  AlertCircle,
  Eye,
  EyeOff,
  Sparkles,
  Lock,
  Phone,
  Mail,
  MapPin,
  CheckCircle2,
} from 'lucide-react';

export function CreateOrganizationWizardPage() {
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

  // Validate step 1 fields before proceeding to step 2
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
      // Clean empty strings to null or omit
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
        err.message || 'Failed to create organization. Please verify data and try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <Link
            to="/super-admin/organizations"
            className="text-xs text-brand-600 hover:text-brand-700 flex items-center gap-1 font-medium mb-1"
          >
            <ArrowLeft className="h-3.5 w-3.5" /> Back to Organizations
          </Link>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
            Create New Organization
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Provision an isolated tenant environment and its initial administrator account atomically
          </p>
        </div>
      </div>

      {/* Wizard Progress Bar */}
      <div className="grid grid-cols-3 gap-2">
        {[
          { step: 1, title: '1. Organization Details', desc: 'Type, Code & Contact' },
          { step: 2, title: '2. Initial Admin User', desc: 'Credentials & Profile' },
          { step: 3, title: '3. Review & Provision', desc: 'Verification' },
        ].map((s) => (
          <div
            key={s.step}
            className={`p-3 rounded-xl border text-left transition-all ${
              currentStep === s.step
                ? 'border-brand-500 bg-brand-50/50 ring-2 ring-brand-500/20'
                : currentStep > s.step
                ? 'border-emerald-300 bg-emerald-50/30'
                : 'border-slate-200 bg-white opacity-60'
            }`}
          >
            <div className="flex items-center justify-between">
              <span
                className={`text-xs font-bold ${
                  currentStep === s.step
                    ? 'text-brand-700'
                    : currentStep > s.step
                    ? 'text-emerald-700'
                    : 'text-slate-500'
                }`}
              >
                {s.title}
              </span>
              {currentStep > s.step && (
                <Check className="h-4 w-4 text-emerald-600 shrink-0" />
              )}
            </div>
            <p className="text-[11px] text-slate-400 mt-0.5">{s.desc}</p>
          </div>
        ))}
      </div>

      {/* Server Error Alert */}
      {serverError && (
        <div className="flex items-start gap-3 p-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
          <div className="flex-1 font-medium">{serverError}</div>
        </div>
      )}

      {/* Step 4: Success Result Screen */}
      {currentStep === 4 && createdOrg ? (
        <Card className="border-emerald-200 shadow-lg">
          <CardContent className="p-8 text-center space-y-6">
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-700 mx-auto ring-8 ring-emerald-50">
              <CheckCircle2 className="h-9 w-9" />
            </div>

            <div className="space-y-1">
              <h2 className="text-2xl font-bold text-slate-900">
                Organization Provisioned Successfully!
              </h2>
              <p className="text-sm text-slate-500">
                The multi-tenant workspace and initial administrator account have been initialized.
              </p>
            </div>

            {/* Created Entity Details Card */}
            <div className="max-w-lg mx-auto rounded-xl bg-slate-50 border border-slate-200 p-5 text-left space-y-3 text-xs">
              <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                <span className="text-slate-500 font-medium">Organization Name</span>
                <span className="font-bold text-slate-900">{createdOrg.name}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                <span className="text-slate-500 font-medium">Tenant Code</span>
                <span className="font-mono font-bold text-brand-700">{createdOrg.code}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                <span className="text-slate-500 font-medium">Organization ID</span>
                <span className="font-mono font-semibold text-slate-800">#{createdOrg.id}</span>
              </div>

              <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                <span className="text-slate-500 font-medium">Organization Type</span>
                <Badge variant={createdOrg.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}>
                  {createdOrg.type === 'POULTRY_COMPANY' ? 'Poultry Company' : 'Dealer Workspace'}
                </Badge>
              </div>

              {createdOrg.adminUsername && (
                <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                  <span className="text-slate-500 font-medium">Initial Admin Username</span>
                  <span className="font-mono font-bold text-slate-900">
                    @{createdOrg.adminUsername} (ID: #{createdOrg.adminUserId})
                  </span>
                </div>
              )}

              {createdOrg.dealerId && (
                <div className="flex items-center justify-between">
                  <span className="text-slate-500 font-medium">Linked Dealer ID</span>
                  <span className="font-mono font-semibold text-slate-900">#{createdOrg.dealerId}</span>
                </div>
              )}
            </div>

            <div className="flex items-center justify-center gap-3 pt-4">
              <Link to="/super-admin/organizations">
                <Button variant="primary" size="md">
                  View in Organization Registry
                </Button>
              </Link>
              <Button
                variant="outline"
                size="md"
                onClick={() => {
                  setCreatedOrg(null);
                  setCurrentStep(1);
                }}
              >
                Create Another Organization
              </Button>
            </div>
          </CardContent>
        </Card>
      ) : (
        <form onSubmit={handleSubmit(onSubmit)}>
          <Card>
            {/* STEP 1: ORGANIZATION DETAILS */}
            {currentStep === 1 && (
              <>
                <CardHeader>
                  <CardTitle className="flex items-center gap-2">
                    <Building2 className="h-5 w-5 text-brand-600" />
                    Organization Profile
                  </CardTitle>
                  <p className="text-xs text-slate-500">
                    Define the business entity name, unique code, and operational type
                  </p>
                </CardHeader>

                <CardContent className="space-y-4">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <Input
                      label="Organization Name"
                      placeholder="e.g. Sonali Poultry Ltd."
                      error={errors.name?.message}
                      required
                      {...register('name')}
                    />

                    <Input
                      label="Organization Code (Unique)"
                      placeholder="e.g. SONALI-AGRO"
                      helperText="2-50 alphanumeric characters (uppercase recommended)"
                      error={errors.code?.message}
                      required
                      {...register('code')}
                    />
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <Select
                      label="Organization Business Model"
                      error={errors.type?.message}
                      required
                      {...register('type')}
                    >
                      <option value="POULTRY_COMPANY">
                        Poultry Company (Multi-dealer &amp; integrated farming operations)
                      </option>
                      <option value="DEALER">
                        Independent Dealer (Standalone dealer managing assigned farmers)
                      </option>
                    </Select>

                    <Input
                      label="Contact Person Name"
                      placeholder="Primary business representative"
                      leftIcon={User}
                      error={errors.contactName?.message}
                      {...register('contactName')}
                    />
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <Input
                      label="Contact Email"
                      type="email"
                      placeholder="contact@company.com"
                      leftIcon={Mail}
                      error={errors.contactEmail?.message}
                      {...register('contactEmail')}
                    />

                    <Input
                      label="Contact Phone"
                      placeholder="+8801700000000"
                      leftIcon={Phone}
                      error={errors.contactPhone?.message}
                      {...register('contactPhone')}
                    />
                  </div>

                  <Input
                    label="Physical Office / Farm Address"
                    placeholder="Road, Village, District, Country"
                    leftIcon={MapPin}
                    error={errors.address?.message}
                    {...register('address')}
                  />
                </CardContent>

                <div className="p-5 border-t border-slate-100 flex justify-end">
                  <Button
                    type="button"
                    variant="primary"
                    size="md"
                    onClick={handleNextStep}
                    rightIcon={ArrowRight}
                  >
                    Continue to Admin User Setup
                  </Button>
                </div>
              </>
            )}

            {/* STEP 2: INITIAL ADMIN USER & DEALER INFO */}
            {currentStep === 2 && (
              <>
                <CardHeader>
                  <CardTitle className="flex items-center gap-2">
                    <ShieldCheck className="h-5 w-5 text-brand-600" />
                    Initial Administrator Credentials
                  </CardTitle>
                  <p className="text-xs text-slate-500">
                    The backend will atomically create this user and grant them the <code className="font-mono text-brand-700">ORGANIZATION_ADMIN</code> role.
                  </p>
                </CardHeader>

                <CardContent className="space-y-4">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <Input
                      label="Administrator Username"
                      placeholder="e.g. sonali_admin"
                      leftIcon={User}
                      error={errors.adminUsername?.message}
                      {...register('adminUsername')}
                    />

                    <div className="relative">
                      <Input
                        label="Administrator Password"
                        type={showPassword ? 'text' : 'password'}
                        placeholder="••••••••"
                        leftIcon={Lock}
                        helperText="Min 8 characters required"
                        error={errors.adminPassword?.message}
                        {...register('adminPassword')}
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword((prev) => !prev)}
                        className="absolute right-3 top-8 text-slate-400 hover:text-slate-600 transition-colors p-1"
                        tabIndex={-1}
                      >
                        {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                    <Input
                      label="Admin Full Name"
                      placeholder="e.g. John Doe"
                      error={errors.adminFullName?.message}
                      {...register('adminFullName')}
                    />

                    <Input
                      label="Admin Email"
                      type="email"
                      placeholder="admin@tenant.com"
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

                  {/* Dealer specific fields if type is DEALER */}
                  {formValues.type === 'DEALER' && (
                    <div className="mt-4 p-4 rounded-xl bg-amber-50/70 border border-amber-200/80 space-y-3">
                      <div className="flex items-center gap-2 text-xs font-semibold text-amber-800">
                        <Sparkles className="h-4 w-4" />
                        <span>Dealer Entity Custom Information</span>
                      </div>
                      <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                        <Input
                          label="Dealer Shop Name"
                          placeholder="Shop / Enterprise name"
                          error={errors.dealerShopName?.message}
                          {...register('dealerShopName')}
                        />
                        <Input
                          label="Dealer NID / Tax ID"
                          placeholder="National ID"
                          error={errors.dealerNid?.message}
                          {...register('dealerNid')}
                        />
                        <Input
                          label="Dealer Phone"
                          placeholder="Dealer contact phone"
                          error={errors.dealerPhone?.message}
                          {...register('dealerPhone')}
                        />
                      </div>
                    </div>
                  )}
                </CardContent>

                <div className="p-5 border-t border-slate-100 flex items-center justify-between">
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
                    Review Details
                  </Button>
                </div>
              </>
            )}

            {/* STEP 3: REVIEW & CONFIRM */}
            {currentStep === 3 && (
              <>
                <CardHeader>
                  <CardTitle className="flex items-center gap-2">
                    <CheckCircle2 className="h-5 w-5 text-brand-600" />
                    Review &amp; Submit Organization
                  </CardTitle>
                  <p className="text-xs text-slate-500">
                    Verify all parameters before executing atomic provisioning on PostgreSQL
                  </p>
                </CardHeader>

                <CardContent className="space-y-4">
                  <div className="rounded-xl bg-slate-50 border border-slate-200 p-5 space-y-4 text-xs">
                    <div>
                      <h4 className="font-bold text-slate-900 uppercase tracking-wider text-[11px] mb-2 text-brand-700">
                        1. Organization Information
                      </h4>
                      <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                        <div>
                          <span className="text-slate-400 block">Name:</span>
                          <span className="font-semibold text-slate-900">{formValues.name}</span>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Code:</span>
                          <span className="font-mono font-bold text-brand-700">{formValues.code}</span>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Model:</span>
                          <Badge variant={formValues.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}>
                            {formValues.type}
                          </Badge>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Contact:</span>
                          <span className="text-slate-800">{formValues.contactName || '—'}</span>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Email:</span>
                          <span className="text-slate-800">{formValues.contactEmail || '—'}</span>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Phone:</span>
                          <span className="text-slate-800">{formValues.contactPhone || '—'}</span>
                        </div>
                      </div>
                    </div>

                    <div className="pt-3 border-t border-slate-200">
                      <h4 className="font-bold text-slate-900 uppercase tracking-wider text-[11px] mb-2 text-brand-700">
                        2. Initial Admin User Provisioning
                      </h4>
                      <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                        <div>
                          <span className="text-slate-400 block">Admin Username:</span>
                          <span className="font-mono font-bold text-slate-900">
                            {formValues.adminUsername ? `@${formValues.adminUsername}` : 'None'}
                          </span>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Assigned Role:</span>
                          <Badge variant="brand">ORGANIZATION_ADMIN</Badge>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Password:</span>
                          <span className="font-mono text-slate-500">•••••••• (Secure Hash)</span>
                        </div>
                      </div>
                    </div>
                  </div>

                  <div className="p-3.5 rounded-xl bg-brand-50 border border-brand-200 text-xs text-brand-900 space-y-1">
                    <p className="font-semibold">Backend Automation Guarantee:</p>
                    <p className="text-brand-700">
                      Standard product categories will be seeded automatically. If type is <code className="font-mono">DEALER</code>, a corresponding default Dealer entity is linked to the initial user.
                    </p>
                  </div>
                </CardContent>

                <div className="p-5 border-t border-slate-100 flex items-center justify-between">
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
                    isLoading={isSubmitting}
                    rightIcon={Check}
                  >
                    {isSubmitting ? 'Provisioning Organization...' : 'Provision Organization'}
                  </Button>
                </div>
              </>
            )}
          </Card>
        </form>
      )}
    </div>
  );
}

export default CreateOrganizationWizardPage;
