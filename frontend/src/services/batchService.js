import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const batchService = {
  /**
   * Lists batches with optional filters
   * @param {{ dealerId?: number|string, farmerId?: number|string, status?: string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.BATCHES.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single batch by ID with aggregated summary metrics
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.BATCHES.BY_ID(id));
    return response.data;
  },

  /**
   * Creates a new flock batch for a farmer
   * @param {{ farmerId: number, placementDate: string, initialQuantity: number, notes?: string }} payload 
   * @returns {Promise<any>}
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.BATCHES.BASE, payload);
    return response.data;
  },

  /**
   * Updates batch status or notes
   * @param {number|string} id 
   * @param {{ status: 'ACTIVE'|'SOLD'|'CLOSED'|'CANCELLED', notes?: string }} payload 
   * @returns {Promise<any>}
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.BATCHES.BY_ID(id), payload);
    return response.data;
  },

  /**
   * Creates a daily farm log record for a batch
   * @param {number|string} batchId 
   * @param {{ recordDate: string, mortality?: number, feedRequired?: number, feedConsumed?: number, medicineUsage?: number, vaccineUsage?: number, averageWeight?: number, notes?: string }} payload 
   * @returns {Promise<any>}
   */
  createDailyRecord: async (batchId, payload) => {
    const response = await apiClient.post(API_ENDPOINTS.BATCHES.ENTRIES(batchId), payload);
    return response.data;
  },

  /**
   * Lists daily farm log records for a batch
   * @param {number|string} batchId 
   * @param {{ page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  listDailyRecords: async (batchId, params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.BATCHES.ENTRIES(batchId), { params });
    return response.data;
  },

  /**
   * Updates an existing daily farm record
   * @param {number|string} batchId 
   * @param {number|string} entryId 
   * @param {{ recordDate: string, mortality?: number, feedRequired?: number, feedConsumed?: number, medicineUsage?: number, vaccineUsage?: number, averageWeight?: number, notes?: string }} payload 
   * @returns {Promise<any>}
   */
  updateDailyRecord: async (batchId, entryId, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.BATCHES.ENTRY_BY_ID(batchId, entryId), payload);
    return response.data;
  },
};

export default batchService;
