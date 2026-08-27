import React, { useState } from 'react';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { userCreateSchema } from '../../../schemas/userSchemas';
import { userService } from '../../../services/userService';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { ROLES, ROLE_LABELS } from '../../../constants/roles';
import {
  User,
  Lock,
  Mail,
  Phone,
  Shield,
  Eye,
  EyeOff,
  AlertCircle,
  UserPlus,
  Info,
} from 'lucide-react';

const TEAM_ASSIGNABLE_ROLES = [
  ROLES.ORGANIZATION_ADMIN,
  ROLES.MANAGER,
  ROLES.ACCOUNTANT,
];

export function CreateUserModal({ isOpen, onClose }) {
  const queryClient = useQueryClient();
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(userCreateSchema),
    defaultValues: {
      username: '',
      password: '',
      fullName: '',
      email: '',
      phone: '',
      roles: [ROLES.MANAGER],
    },
  });

  const createMutation = useMutation({
    mutationFn: (payload) => userService.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      handleClose();
    },
    onError: (err) => {
      setServerError(
        err.message || 'Failed to create team member. Please check inputs and try again.'
      );
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    setShowPassword(false);
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    const payload = {
      username: data.username.trim(),
      password: data.password,
      fullName: data.fullName.trim(),
      email: data.email?.trim() || null,
      phone: data.phone?.trim() || null,
      roles: data.roles,
    };
    createMutation.mutate(payload);
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Add Team Member"
      description="Create an internal organization staff account with role-based access."
      maxWidth="max-w-2xl"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {serverError && (
          <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
            <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
            <div className="flex-1">{serverError}</div>
          </div>
        )}

        {/* Credentials Grid */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Input
            label="Username"
            placeholder="e.g. jdoe_admin"
            leftIcon={User}
            helperText="3-100 alphanumeric characters"
            error={errors.username?.message}
            required
            autoFocus
            {...register('username')}
          />

          <div className="relative">
            <Input
              label="Temporary Password"
              type={showPassword ? 'text' : 'password'}
              placeholder="••••••••"
              leftIcon={Lock}
              helperText="Min. 8 characters"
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

        {/* Profile Information Grid */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
          <Input
            label="Full Name"
            placeholder="John Doe"
            error={errors.fullName?.message}
            required
            {...register('fullName')}
          />

          <Input
            label="Email Address"
            type="email"
            placeholder="johndoe@company.com"
            leftIcon={Mail}
            error={errors.email?.message}
            {...register('email')}
          />

          <Input
            label="Phone Number"
            placeholder="017xxxxxxxx"
            leftIcon={Phone}
            error={errors.phone?.message}
            {...register('phone')}
          />
        </div>

        {/* Roles Selection */}
        <div className="space-y-2 pt-1">
          <label className="text-xs font-semibold text-slate-700 flex items-center gap-1.5">
            <Shield className="h-3.5 w-3.5 text-brand-600" />
            Assigned Team Roles <span className="text-red-500">*</span>
          </label>
          <Controller
            control={control}
            name="roles"
            render={({ field }) => (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                {TEAM_ASSIGNABLE_ROLES.map((role) => {
                  const isChecked = field.value?.includes(role);
                  return (
                    <label
                      key={role}
                      className={`flex items-center gap-2.5 p-3 rounded-xl border text-xs cursor-pointer transition-all ${
                        isChecked
                          ? 'border-brand-500 bg-brand-50/70 font-semibold text-brand-900 ring-2 ring-brand-500/20'
                          : 'border-slate-200 bg-white hover:bg-slate-50 text-slate-700'
                      }`}
                    >
                      <input
                        type="checkbox"
                        checked={isChecked}
                        onChange={(e) => {
                          if (e.target.checked) {
                            field.onChange([...(field.value || []), role]);
                          } else {
                            field.onChange(
                              (field.value || []).filter((r) => r !== role)
                            );
                          }
                        }}
                        className="rounded text-brand-600 focus:ring-brand-500 h-4 w-4 border-slate-300"
                      />
                      <span>{ROLE_LABELS[role] || role}</span>
                    </label>
                  );
                })}
              </div>
            )}
          />
          {errors.roles?.message && (
            <p className="text-[11px] text-red-500 font-medium">{errors.roles.message}</p>
          )}
        </div>

        {/* Informative Banner */}
        <div className="flex items-start gap-2.5 p-3 rounded-xl bg-blue-50/80 border border-blue-100 text-blue-900 text-xs">
          <Info className="h-4 w-4 text-blue-600 shrink-0 mt-0.5" />
          <div>
            <strong>Need to register a Dealer or Farmer?</strong>
            <p className="text-[11px] text-blue-700 mt-0.5">
              Dealers and Farmers must be registered with their business details in the <strong>Dealers</strong> and <strong>Farmers</strong> menus, which automatically creates their login credentials.
            </p>
          </div>
        </div>

        <ModalFooter>
          <Button
            type="button"
            variant="outline"
            size="md"
            onClick={handleClose}
            disabled={createMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            className="shadow-sm font-semibold"
            isLoading={createMutation.isPending}
            rightIcon={UserPlus}
          >
            Add Team Member
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default CreateUserModal;
