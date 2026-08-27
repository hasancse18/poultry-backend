import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useAuth } from './useAuth';

/**
 * TanStack Query mutation hook for executing user login with server state synchronization
 */
export function useLoginMutation() {
  const { login } = useAuth();
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (credentials) => login(credentials),
    onSuccess: () => {
      // Invalidate any active queries on successful authentication
      queryClient.invalidateQueries();
    },
  });
}

export default useLoginMutation;
