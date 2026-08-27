import { useAuthContext } from '../../../context/AuthContext';

/**
 * Hook to access current authentication state, user profile, and role helpers
 */
export function useAuth() {
  return useAuthContext();
}

export default useAuth;
