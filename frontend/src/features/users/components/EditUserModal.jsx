import React, { useEffect, useState } from 'react';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { userUpdateSchema } from '../../../schemas/userSchemas';
import { userService } from '../../../services/userService';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { ROLES, ROLE_LABELS } from '../../../constants/roles';
import { Mail, Phone, Shield, AlertCircle, Save } from 'lucide-react';

const ASSIGNABLE_ROLES = [
  ROLES.ORGANIZATION_ADMIN,
  ROLES.MANAGER,
  ROLES.DEALER,
  ROLES.ACCOUNTANT,
  ROLES.FARMER,
];

export function EditUserModal({ isOpen, onClose, user }) {
  const queryClient = useQueryClient();
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(userUpdateSchema),
    defaultValues: {
      fullName: '',
      email: '',
      phone: '',
      roles: [],
      status: 'ACTIVE',
    },
  });

  useEffect(() => {
    if (user) {
      reset({
        fullName: user.fullName || '',
        email: user.email || '',
        phone: user.phone || '',
        roles: Array.from(user.roles || []),
        status: user.status || 'ACTIVE',
      });
      setServerError('');
    }
  }, [user, reset]);

  const updateMutation = useMutation({
    mutationFn: (payload) => userService.update(user.id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      onClose();
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to update user');
    },
  });

  const onSubmit = (data) => {
    setServerError('');
    const payload = {
      fullName: data.fullName.trim(),
      email: data.email?.trim() || null,
      phone: data.phone?.trim() || null,
      roles: data.roles,
      status: data.status,
    };
    updateMutation.mutate(payload);
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={`Edit User: @${user?.username}`}
      description="Update profile details, permissions, and active status."
      maxWidth="max-w-2xl"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {serverError && (
          <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
            <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
            <div className="flex-1">{serverError}</div>
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Input
            label="Full Name"
            error={errors.fullName?.message}
            required
            autoFocus
            {...register('fullName')}
          />

          <Select
            label="Account Status"
            error={errors.status?.message}
            required
            {...register('status')}
          >
            <option value="ACTIVE">ACTIVE (Authorized to log in)</option>
            <option value="INACTIVE">INACTIVE (Access blocked)</option>
          </Select>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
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
            Assigned Permission Roles <span className="text-red-500">*</span>
          </label>
          <Controller
            control={control}
            name="roles"
            render={({ field }) => (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                {ASSIGNABLE_ROLES.map((role) => {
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

        <ModalFooter>
          <Button
            type="button"
            variant="outline"
            size="md"
            onClick={onClose}
            disabled={updateMutation.isPending}
          >
            Cancel
          </Button>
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
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default EditUserModal;
