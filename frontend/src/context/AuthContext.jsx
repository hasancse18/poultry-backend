import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { storage } from '../utils/storage';
import { authService } from '../services/authService';
import { ROLES } from '../constants/roles';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const queryClient = useQueryClient();
  const [token, setToken] = useState(() => storage.getToken());
  const [user, setUser] = useState(() => storage.getUser());
  const [isLoading, setIsLoading] = useState(true);
  const [authError, setAuthError] = useState(null);

  // Synchronize and validate current user on app launch
  const refreshUser = useCallback(async () => {
    const currentToken = storage.getToken();
    if (!currentToken) {
      setUser(null);
      setIsLoading(false);
      return;
    }

    try {
      setIsLoading(true);
      const userData = await authService.getMe();
      setUser(userData);
      storage.setUser(userData);
      setAuthError(null);
    } catch (err) {
      console.warn('Failed to validate session token:', err);
      storage.clearAuth();
      setToken(null);
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (credentials) => {
    setAuthError(null);
    try {
      queryClient.clear();
      const loginData = await authService.login(credentials);
      const accessToken = loginData.accessToken;

      storage.setToken(accessToken);
      setToken(accessToken);

      // Fetch user profile immediately with valid token
      const profile = await authService.getMe();
      storage.setUser(profile);
      setUser(profile);

      return { success: true, user: profile };
    } catch (err) {
      setAuthError(err.message || 'Login failed');
      throw err;
    }
  };

  const logout = useCallback(() => {
    storage.clearAuth();
    setToken(null);
    setUser(null);
    setAuthError(null);
    queryClient.clear();
  }, [queryClient]);

  // Extract set of user roles
  const userRoles = user?.roles ? Array.from(user.roles) : [];

  const hasRole = useCallback(
    (role) => {
      if (!role) return false;
      return (
        userRoles.includes(role) ||
        userRoles.includes(`ROLE_${role}`) ||
        userRoles.includes(role.replace(/^ROLE_/, ''))
      );
    },
    [userRoles]
  );

  const hasAnyRole = useCallback(
    (rolesToCheck = []) => {
      if (!rolesToCheck || rolesToCheck.length === 0) return true;
      return rolesToCheck.some((r) => hasRole(r));
    },
    [hasRole]
  );

  // Specific role helper booleans
  const isSuperAdmin = hasRole(ROLES.SUPER_ADMIN);
  const isOrgAdmin = hasRole(ROLES.ORGANIZATION_ADMIN);
  const isManager = hasRole(ROLES.MANAGER);
  const isDealer = hasRole(ROLES.DEALER);
  const isAccountant = hasRole(ROLES.ACCOUNTANT);
  const isFarmer = hasRole(ROLES.FARMER);
  const isAdmin = isSuperAdmin || isOrgAdmin;
  const isIndependentDealer = user?.organizationType === 'DEALER';
  const organizationType = user?.organizationType || 'POULTRY_COMPANY';

  const value = {
    token,
    user,
    organizationType,
    isIndependentDealer,
    isAuthenticated: !!token && !!user,
    isLoading,
    authError,
    login,
    logout,
    refreshUser,
    hasRole,
    hasAnyRole,
    isAdmin,
    isSuperAdmin,
    isOrgAdmin,
    isManager,
    isDealer,
    isAccountant,
    isFarmer,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuthContext() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuthContext must be used within an AuthProvider');
  }
  return context;
}
