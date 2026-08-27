import { useQuery } from '@tanstack/react-query';
import { dashboardService } from '../services/dashboardService';
import { useAuth } from '../../auth/hooks/useAuth';
import { ROLES } from '../../../constants/roles';

export function useDashboardSummary() {
  const { hasAnyRole } = useAuth();

  const canReadDealers = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
  ]);

  const canReadFarmers = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
    ROLES.FARMER,
  ]);

  const canReadProducts = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
    ROLES.FARMER,
  ]);

  const canReadBatches = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
    ROLES.FARMER,
  ]);

  const dealersQuery = useQuery({
    queryKey: ['dashboard', 'dealers-count'],
    queryFn: dashboardService.getDealersSummary,
    enabled: canReadDealers,
  });

  const farmersQuery = useQuery({
    queryKey: ['dashboard', 'farmers-count'],
    queryFn: dashboardService.getFarmersSummary,
    enabled: canReadFarmers,
  });

  const productsQuery = useQuery({
    queryKey: ['dashboard', 'products-count'],
    queryFn: dashboardService.getProductsSummary,
    enabled: canReadProducts,
  });

  const batchesQuery = useQuery({
    queryKey: ['dashboard', 'active-batches-count'],
    queryFn: () => dashboardService.getActiveBatches({ page: 0, size: 1 }),
    enabled: canReadBatches,
  });

  return {
    dealers: {
      count: dealersQuery.data?.totalElements ?? null,
      isLoading: dealersQuery.isLoading,
      isError: dealersQuery.isError,
      error: dealersQuery.error,
      refetch: dealersQuery.refetch,
    },
    farmers: {
      count: farmersQuery.data?.totalElements ?? null,
      isLoading: farmersQuery.isLoading,
      isError: farmersQuery.isError,
      error: farmersQuery.error,
      refetch: farmersQuery.refetch,
    },
    products: {
      count: productsQuery.data?.totalElements ?? null,
      isLoading: productsQuery.isLoading,
      isError: productsQuery.isError,
      error: productsQuery.error,
      refetch: productsQuery.refetch,
    },
    activeBatches: {
      count: batchesQuery.data?.totalElements ?? null,
      isLoading: batchesQuery.isLoading,
      isError: batchesQuery.isError,
      error: batchesQuery.error,
      refetch: batchesQuery.refetch,
    },
  };
}

export function useRecentTransactions() {
  const { hasAnyRole } = useAuth();
  const canRead = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
    ROLES.FARMER,
  ]);

  return useQuery({
    queryKey: ['dashboard', 'recent-vouchers'],
    queryFn: () => dashboardService.getRecentVouchers({ page: 0, size: 5 }),
    enabled: canRead,
  });
}

export function useRecentSales() {
  const { hasAnyRole } = useAuth();
  const canRead = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
    ROLES.FARMER,
  ]);

  return useQuery({
    queryKey: ['dashboard', 'recent-sales'],
    queryFn: () => dashboardService.getRecentSales({ page: 0, size: 5 }),
    enabled: canRead,
  });
}

export function useInventorySummary() {
  const { hasAnyRole } = useAuth();
  const canRead = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
  ]);

  const stockQuery = useQuery({
    queryKey: ['dashboard', 'inventory-stock'],
    queryFn: () => dashboardService.getInventoryStock({ page: 0, size: 5 }),
    enabled: canRead,
  });

  const movementsQuery = useQuery({
    queryKey: ['dashboard', 'inventory-movements'],
    queryFn: () => dashboardService.getInventoryTransactions({ page: 0, size: 5 }),
    enabled: canRead,
  });

  return {
    stock: stockQuery,
    movements: movementsQuery,
  };
}

export function useFarmerOutstanding(farmerId) {
  return useQuery({
    queryKey: ['dashboard', 'farmer-outstanding', farmerId],
    queryFn: () => dashboardService.getFarmerOutstanding(farmerId),
    enabled: !!farmerId,
  });
}

export function useFarmerPayments(farmerId) {
  return useQuery({
    queryKey: ['dashboard', 'farmer-payments', farmerId],
    queryFn: () => dashboardService.getFarmerPayments(farmerId, { page: 0, size: 5 }),
    enabled: !!farmerId,
  });
}

export function useFarmerList() {
  const { hasAnyRole } = useAuth();
  const canRead = hasAnyRole([
    ROLES.SUPER_ADMIN,
    ROLES.ORGANIZATION_ADMIN,
    ROLES.MANAGER,
    ROLES.ACCOUNTANT,
    ROLES.DEALER,
  ]);

  return useQuery({
    queryKey: ['dashboard', 'farmers-selector-list'],
    queryFn: () => dashboardService.getFarmerList({ page: 0, size: 20 }),
    enabled: canRead,
  });
}
