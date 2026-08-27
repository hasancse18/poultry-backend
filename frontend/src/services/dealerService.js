import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const dealerService = {
  /**
   * List dealers within the authenticated organization tenant
   * Supports: search, status, page, size, sort
   */
  list: async (params = {}) => {
    const { search, status, page = 0, size = 20, sort } = params;
    const query = new URLSearchParams();

    if (search && search.trim()) query.append('search', search.trim());
    if (status && status !== 'ALL') query.append('status', status);
    query.append('page', page);
    query.append('size', size);
    if (sort) query.append('sort', sort);

    const response = await apiClient.get(`${API_ENDPOINTS.DEALERS.BASE}?${query.toString()}`);
    return response.data;
  },

  /**
   * Get single dealer by ID
   */
  get: async (id) => {
    const response = await apiClient.get(`${API_ENDPOINTS.DEALERS.BASE}/${id}`);
    return response.data;
  },

  /**
   * Create a new dealer in the caller's organization
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.DEALERS.BASE, payload);
    return response.data;
  },

  /**
   * Update existing dealer
   */
  update: async (id, payload) => {
    const response = await apiClient.put(`${API_ENDPOINTS.DEALERS.BASE}/${id}`, payload);
    return response.data;
  },

  /**
   * Deactivate dealer (sets status to INACTIVE)
   */
  delete: async (id) => {
    const response = await apiClient.delete(`${API_ENDPOINTS.DEALERS.BASE}/${id}`);
    return response.data;
  },
};

export default dealerService;
