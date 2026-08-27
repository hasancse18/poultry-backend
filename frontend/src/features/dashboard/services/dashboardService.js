import apiClient from '../../../api/client';
import { API_ENDPOINTS } from '../../../api/endpoints';

export const dashboardService = {
  /**
   * Fetches total dealers count via page metadata
   */
  getDealersSummary: async () => {
    const response = await apiClient.get(API_ENDPOINTS.DEALERS.BASE, {
      params: { page: 0, size: 1 },
    });
    return response.data; // PageResponse<DealerResponse>
  },

  /**
   * Fetches total farmers count via page metadata
   */
  getFarmersSummary: async () => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.BASE, {
      params: { page: 0, size: 1 },
    });
    return response.data; // PageResponse<FarmerResponse>
  },

  /**
   * Fetches total products count via page metadata
   */
  getProductsSummary: async () => {
    const response = await apiClient.get(API_ENDPOINTS.PRODUCTS.BASE, {
      params: { page: 0, size: 1 },
    });
    return response.data; // PageResponse<ProductResponse>
  },

  /**
   * Fetches active batches with current quantities & mortality rate
   */
  getActiveBatches: async (params = { page: 0, size: 5 }) => {
    const response = await apiClient.get(API_ENDPOINTS.BATCHES.BASE, {
      params: { status: 'ACTIVE', ...params },
    });
    return response.data; // PageResponse<BatchResponse>
  },

  /**
   * Fetches recent distribution vouchers
   */
  getRecentVouchers: async (params = { page: 0, size: 5 }) => {
    const response = await apiClient.get(API_ENDPOINTS.VOUCHERS.BASE, {
      params,
    });
    return response.data; // PageResponse<VoucherResponse>
  },

  /**
   * Fetches recent poultry sale lots
   */
  getRecentSales: async (params = { page: 0, size: 5 }) => {
    const response = await apiClient.get(API_ENDPOINTS.SALE_LOTS.BASE, {
      params,
    });
    return response.data; // PageResponse<SaleLotResponse>
  },

  /**
   * Fetches current stock balances across Company & Dealer stock points
   */
  getInventoryStock: async (params = { page: 0, size: 10 }) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.BASE, {
      params,
    });
    return response.data; // PageResponse<InventoryResponse>
  },

  /**
   * Fetches recent inventory movements (purchases, transfers, adjustments, returns)
   */
  getInventoryTransactions: async (params = { page: 0, size: 5 }) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.TRANSACTIONS, {
      params,
    });
    return response.data; // PageResponse<InventoryTransactionResponse>
  },

  /**
   * Fetches authoritative outstanding balance for a specific farmer
   */
  getFarmerOutstanding: async (farmerId) => {
    if (!farmerId) return null;
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.OUTSTANDING(farmerId));
    return response.data; // OutstandingResponse { farmerId, outstandingAmount }
  },

  /**
   * Fetches recent payments for a specific farmer
   */
  getFarmerPayments: async (farmerId, params = { page: 0, size: 5 }) => {
    if (!farmerId) return null;
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.PAYMENTS(farmerId), {
      params,
    });
    return response.data; // PageResponse<PaymentResponse>
  },

  /**
   * Fetches list of farmers for context selection in widgets
   */
  getFarmerList: async (params = { page: 0, size: 10 }) => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.BASE, {
      params,
    });
    return response.data; // PageResponse<FarmerResponse>
  },
};
