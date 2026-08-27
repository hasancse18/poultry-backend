import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const voucherService = {
  /**
   * Fetches paginated vouchers list
   * @param {{ dealerId?: number|string, farmerId?: number|string, status?: string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.VOUCHERS.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single voucher by ID
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.VOUCHERS.BY_ID(id));
    return response.data;
  },

  /**
   * Creates a new voucher (DRAFT status)
   * @param {{ dealerId: number, farmerId: number, voucherDate: string, discount?: number, items: Array<{ productId: number, quantity: number, unitPrice: number }> }} payload 
   * @param {string} [idempotencyKey]
   * @returns {Promise<any>}
   */
  create: async (payload, idempotencyKey) => {
    const headers = idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {};
    const response = await apiClient.post(API_ENDPOINTS.VOUCHERS.BASE, payload, { headers });
    return response.data;
  },

  /**
   * Updates an existing DRAFT voucher
   * @param {number|string} id 
   * @param {{ voucherDate: string, discount?: number, items: Array<{ productId: number, quantity: number, unitPrice: number }> }} payload 
   * @returns {Promise<any>}
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.VOUCHERS.BY_ID(id), payload);
    return response.data;
  },

  /**
   * Confirms a DRAFT voucher -> CONFIRMED
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  confirm: async (id) => {
    const response = await apiClient.post(API_ENDPOINTS.VOUCHERS.CONFIRM(id));
    return response.data;
  },

  /**
   * Posts a CONFIRMED voucher -> POSTED (deducts inventory, posts ledger debit)
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  post: async (id) => {
    const response = await apiClient.post(API_ENDPOINTS.VOUCHERS.POST(id));
    return response.data;
  },

  /**
   * Cancels a DRAFT or CONFIRMED voucher -> CANCELLED
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  cancel: async (id) => {
    const response = await apiClient.post(API_ENDPOINTS.VOUCHERS.CANCEL(id));
    return response.data;
  },
};

export default voucherService;
