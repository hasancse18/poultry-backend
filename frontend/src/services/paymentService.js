import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const paymentService = {
  /**
   * Lists payments for a specific farmer
   * @param {number|string} farmerId 
   * @param {{ page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (farmerId, params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.PAYMENTS(farmerId), { params });
    return response.data;
  },

  /**
   * Records a payment from a farmer
   * @param {number|string} farmerId 
   * @param {{ dealerId: number, amount: number, paymentMethod: 'CASH'|'BANK'|'MOBILE_BANKING', referenceNumber?: string, paymentDate: string, notes?: string }} payload 
   * @param {string} [idempotencyKey]
   * @returns {Promise<any>}
   */
  create: async (farmerId, payload, idempotencyKey) => {
    const headers = idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {};
    const response = await apiClient.post(API_ENDPOINTS.FARMERS.PAYMENTS(farmerId), payload, { headers });
    return response.data;
  },

  /**
   * Reverses a posted payment
   * @param {number|string} farmerId 
   * @param {number|string} paymentId 
   * @param {{ reason: string }} payload 
   * @returns {Promise<any>}
   */
  reverse: async (farmerId, paymentId, payload) => {
    const response = await apiClient.post(
      API_ENDPOINTS.FARMERS.REVERSE_PAYMENT(farmerId, paymentId),
      payload
    );
    return response.data;
  },
};

export default paymentService;
