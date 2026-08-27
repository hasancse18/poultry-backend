import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const ledgerService = {
  /**
   * Fetches paginated ledger entries for a farmer
   * @param {number|string} farmerId 
   * @param {{ page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  getLedger: async (farmerId, params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.LEDGER(farmerId), { params });
    return response.data;
  },

  /**
   * Fetches complete statement of ledger entries for running balance calculation
   * @param {number|string} farmerId 
   * @returns {Promise<Array<any>>}
   */
  getStatement: async (farmerId) => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.STATEMENT(farmerId));
    return response.data;
  },

  /**
   * Fetches current authoritative outstanding balance for a farmer
   * @param {number|string} farmerId 
   * @returns {Promise<{ farmerId: number, outstandingAmount: number }>}
   */
  getOutstanding: async (farmerId) => {
    const response = await apiClient.get(API_ENDPOINTS.FARMERS.OUTSTANDING(farmerId));
    return response.data;
  },
};

export default ledgerService;
