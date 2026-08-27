import React from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../features/auth/hooks/useAuth';
import { LoadingScreen } from '../components/feedback/LoadingState';

export function ProtectedRoute({ allowedRoles = [] }) {
  const { isAuthenticated, isLoading, hasAnyRole } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return <LoadingScreen message="Checking authentication..." />;
  }

  if (!isAuthenticated) {
    const isSpecialRoute =
      location.pathname === '/' ||
      location.pathname === '/403' ||
      location.pathname === '/404' ||
      location.pathname.startsWith('/super-admin');

    return (
      <Navigate
        to="/login"
        state={isSpecialRoute ? undefined : { from: location }}
        replace
      />
    );
  }

  if (allowedRoles.length > 0 && !hasAnyRole(allowedRoles)) {
    return <Navigate to="/403" replace />;
  }

  return <Outlet />;
}

export default ProtectedRoute;
