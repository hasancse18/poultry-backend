import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { loginSchema } from '../../schemas/authSchemas';
import { useLoginMutation } from '../../features/auth/hooks/useLoginMutation';
import { Button } from '../../components/common/Button';
import { Input } from '../../components/common/Input';
import { ROLES } from '../../constants/roles';
import { User, Lock, Eye, EyeOff, AlertCircle, ArrowRight, ShieldCheck, Building2 } from 'lucide-react';

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState({ message: '', code: '' });

  const loginMutation = useLoginMutation();

  const from = location.state?.from?.pathname || '/';

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      username: '',
      password: '',
    },
  });

  const onSubmit = async (data) => {
    setServerError({ message: '', code: '' });
    try {
      const result = await loginMutation.mutateAsync(data);
      const userRoles = result.user?.roles ? Array.from(result.user.roles) : [];
      const isSuper = userRoles.includes(ROLES.SUPER_ADMIN);

      let target = isSuper ? '/super-admin' : '/dashboard';
      if (
        !isSuper &&
        from &&
        from !== '/' &&
        from !== '/403' &&
        from !== '/404' &&
        from !== '/login' &&
        !from.startsWith('/super-admin')
      ) {
        target = from;
      }

      navigate(target, { replace: true });
    } catch (err) {
      let message = err.message || 'Login failed. Please check your credentials.';
      if (err.code === 'UNAUTHORIZED') {
        message = 'Invalid username or password. Please verify your credentials.';
      } else if (err.code === 'FORBIDDEN') {
        message = err.message || 'Access restricted or account disabled.';
      }

      setServerError({
        message,
        code: err.code || 'AUTH_ERROR',
      });
    }
  };

  return (
    <div className="space-y-6">
      <div className="text-left">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Sign In to Workspace
        </h1>
        <p className="mt-1 text-xs sm:text-sm text-slate-500">
          Enter your username and password to access your poultry operations
        </p>
      </div>

      {/* Server Error Alert Banner */}
      {serverError.message && (
        <div className="flex items-start gap-3 p-3.5 rounded-xl bg-red-50 border border-red-200/90 text-red-800 text-xs animate-in fade-in">
          <AlertCircle className="h-4 w-4 shrink-0 text-red-600 mt-0.5" />
          <div className="flex-1">
            <p className="font-medium">{serverError.message}</p>
            {serverError.code && (
              <span className="inline-block mt-1 font-mono text-[10px] text-red-600 bg-red-100/60 px-1.5 py-0.5 rounded">
                Code: {serverError.code}
              </span>
            )}
          </div>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {/* Username Field */}
        <Input
          label="Username"
          placeholder="e.g. admin, sonali_admin, dealer_east"
          leftIcon={User}
          error={errors.username?.message}
          required
          autoComplete="username"
          autoFocus
          {...register('username')}
        />

        {/* Password Field with Show/Hide Toggle */}
        <div className="relative">
          <Input
            label="Password"
            type={showPassword ? 'text' : 'password'}
            placeholder="••••••••"
            leftIcon={Lock}
            error={errors.password?.message}
            required
            autoComplete="current-password"
            {...register('password')}
          />
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            className="absolute right-3 top-8 text-slate-400 hover:text-slate-600 transition-colors p-1"
            tabIndex={-1}
            aria-label={showPassword ? 'Hide password' : 'Show password'}
          >
            {showPassword ? (
              <EyeOff className="h-4 w-4" />
            ) : (
              <Eye className="h-4 w-4" />
            )}
          </button>
        </div>

        {/* Submit Button */}
        <Button
          type="submit"
          variant="primary"
          size="lg"
          className="w-full mt-2 font-semibold shadow-md"
          isLoading={loginMutation.isPending}
          rightIcon={ArrowRight}
        >
          {loginMutation.isPending ? 'Authenticating...' : 'Sign In'}
        </Button>
      </form>

      {/* Self-Service Register Organization Link */}
      <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80 text-center space-y-1">
        <p className="text-xs text-slate-600">
          Need a workspace for your poultry business?
        </p>
        <Link
          to="/register"
          className="inline-flex items-center gap-1.5 text-xs font-bold text-brand-600 hover:text-brand-700 transition-colors"
        >
          <Building2 className="h-3.5 w-3.5" />
          Create New Organization
        </Link>
      </div>

      {/* Backend Protocol Badge */}
      <div className="pt-1 flex items-center justify-center gap-1.5 text-[11px] text-slate-400">
        <ShieldCheck className="h-3.5 w-3.5 text-brand-500" />
        <span>Spring Boot Security &amp; JWT Bearer Token</span>
      </div>
    </div>
  );
}

export default LoginPage;
