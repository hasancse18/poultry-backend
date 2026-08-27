import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const farmerService = {
  /**
   * List farmers within the authenticated organization tenant
   * Supports: dealerId, search, status, page, size, sort
   */
  list: async (params = {}) => {
    const { dealerId, search, status, page = 0, size = 20, sort } = params;
    const query = new URLSearchParams();

    if (dealerId) query.append('dealerId', dealerId);
    if (search && search.trim()) query.append('search', search.trim());
    if (status && status !== 'ALL') query.append('status', status);
    query.append('page', page);
    query.append('size', size);
    if (sort) query.append('sort', sort);

    const response = await apiClient.get(`${API_ENDPOINTS.FARMERS.BASE}?${query.toString()}`);
    return response.data;
  },

  /**
   * Get single farmer by ID
   */
  get: async (id) => {
    const response = await apiClient.get(`${API_ENDPOINTS.FARMERS.BASE}/${id}`);
    return response.data;
  },

  /**
   * Create a new farmer profile assigned to a dealer
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.FARMERS.BASE, payload);
    return response.data;
  },

  /**
   * Update existing farmer profile
   */
  update: async (id, payload) => {
    const response = await apiClient.put(`${API_ENDPOINTS.FARMERS.BASE}/${id}`, payload);
    return response.data;
  },

  /**
   * Deactivate farmer (sets status to INACTIVE)
   */
  delete: async (id) => {
    const response = await apiClient.delete(`${API_ENDPOINTS.FARMERS.BASE}/${id}`);
    return response.data;
  },

  /**
   * Get authoritative outstanding balance for a farmer
   */
  getOutstanding: async (farmerId) => {
    const response = await apiClient.get(`${API_ENDPOINTS.FARMERS.BASE}/${farmerId}/outstanding`);
    return response.data;
  },

  /**
   * Get paginated ledger entries for a farmer
   */
  getLedger: async (farmerId, params = {}) => {
    const { page = 0, size = 20, sort } = params;
    const query = new URLSearchParams();
    query.append('page', page);
    query.append('size', size);
    if (sort) query.append('sort', sort);

    const response = await apiClient.get(`${API_ENDPOINTS.FARMERS.BASE}/${farmerId}/ledger?${query.toString()}`);
    return response.data;
  },
};

export default farmerService;
