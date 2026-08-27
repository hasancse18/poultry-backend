import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { passwordResetSchema } from '../../../schemas/userSchemas';
import { userService } from '../../../services/userService';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Lock, Eye, EyeOff, CheckCircle, AlertCircle, KeyRound } from 'lucide-react';

export function ResetPasswordModal({ isOpen, onClose, user }) {
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState('');
  const [success, setSuccess] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(passwordResetSchema),
    defaultValues: {
      newPassword: '',
      confirmPassword: '',
    },
  });

  const resetMutation = useMutation({
    mutationFn: (payload) => userService.resetPassword(user.id, payload),
    onSuccess: () => {
      setSuccess(true);
      setTimeout(() => {
        handleClose();
      }, 1500);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to reset password');
    },
  });

  const handleClose = () => {
    reset();
    setServerError('');
    setSuccess(false);
    onClose();
  };

  const onSubmit = (data) => {
    setServerError('');
    resetMutation.mutate({ newPassword: data.newPassword });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title={`Reset Password: @${user?.username}`}
      description="Enter a new secure password for this user account."
      maxWidth="max-w-md"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {success && (
          <div className="flex items-center gap-2.5 p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium animate-in fade-in">
            <CheckCircle className="h-4 w-4 text-emerald-600 shrink-0" />
            Password updated successfully.
          </div>
        )}

        {serverError && (
          <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium animate-in fade-in">
            <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
            <div className="flex-1">{serverError}</div>
          </div>
        )}

        <div className="relative">
          <Input
            label="New Password"
            type={showPassword ? 'text' : 'password'}
            placeholder="••••••••"
            leftIcon={Lock}
            helperText="Must be at least 8 characters"
            error={errors.newPassword?.message}
            required
            autoFocus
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

        <Input
          label="Confirm New Password"
          type={showPassword ? 'text' : 'password'}
          placeholder="••••••••"
          leftIcon={Lock}
          error={errors.confirmPassword?.message}
          required
          {...register('confirmPassword')}
        />

        <ModalFooter>
          <Button
            type="button"
            variant="outline"
            size="md"
            onClick={handleClose}
            disabled={resetMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            size="md"
            className="shadow-sm font-semibold"
            isLoading={resetMutation.isPending}
            disabled={success}
            rightIcon={KeyRound}
          >
            Reset Password
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
}

export default ResetPasswordModal;
