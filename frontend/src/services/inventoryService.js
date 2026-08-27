import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const inventoryService = {
  /**
   * Lists inventory stock point balances
   * @param {{ productId?: number|string, stockPoint?: 'COMPANY'|'DEALER', dealerId?: number|string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.BASE, { params });
    return response.data;
  },

  /**
   * Gets single inventory balance by ID
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.BY_ID(id));
    return response.data;
  },

  /**
   * Records a stock purchase/inward
   * @param {{ productId: number, quantity: number, unitCost?: number, stockPoint?: 'COMPANY'|'DEALER', dealerId?: number, remarks?: string }} payload 
   * @returns {Promise<any>}
   */
  purchase: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.INVENTORY.PURCHASE, payload);
    return response.data;
  },

  /**
   * Transfers stock between stock points
   * @param {{ productId: number, quantity: number, fromStockPoint?: 'COMPANY'|'DEALER', fromDealerId?: number, toStockPoint: 'COMPANY'|'DEALER', toDealerId?: number, remarks?: string }} payload 
   * @returns {Promise<{ from: any, to: any }>}
   */
  transfer: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.INVENTORY.TRANSFER, payload);
    return response.data;
  },

  /**
   * Adjusts stock balance (damage, count discrepancy, expiry)
   * @param {{ productId: number, quantity: number, stockPoint?: 'COMPANY'|'DEALER', dealerId?: number, reason?: string, remarks?: string }} payload 
   * @returns {Promise<any>}
   */
  adjust: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.INVENTORY.ADJUSTMENT, payload);
    return response.data;
  },

  /**
   * Returns stock
   * @param {{ productId: number, quantity: number, stockPoint?: 'COMPANY'|'DEALER', dealerId?: number, remarks?: string }} payload 
   * @returns {Promise<any>}
   */
  returnStock: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.INVENTORY.RETURN, payload);
    return response.data;
  },

  /**
   * Lists inventory transaction audit history
   * @param {{ productId?: number|string, type?: string, inventoryId?: number|string, dealerId?: number|string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  transactions: async (params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.TRANSACTIONS, { params });
    return response.data;
  },

  /**
   * Gets a single transaction record by ID
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  getTransaction: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.INVENTORY.TRANSACTION_BY_ID(id));
    return response.data;
  },
};

export default inventoryService;
