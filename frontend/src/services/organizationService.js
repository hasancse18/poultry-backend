import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const organizationService = {
  /**
   * Creates an organization and its initial administrator user atomically
   * @param {import('../schemas/organizationSchemas').OrganizationCreatePayload} payload 
   * @returns {Promise<import('../schemas/organizationSchemas').OrganizationResponse>}
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.ORGANIZATIONS.BASE, payload);
    return response.data;
  },

  /**
   * Lists organizations with pagination and search
   * @param {{ search?: string, status?: string, page?: number, size?: number, sort?: string }} params 
   */
  list: async (params = { search: '', page: 0, size: 20 }) => {
    const response = await apiClient.get(API_ENDPOINTS.ORGANIZATIONS.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single organization by ID
   * @param {number|string} id 
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.ORGANIZATIONS.BY_ID(id));
    return response.data;
  },

  /**
   * Updates an existing organization
   * @param {number|string} id 
   * @param {object} payload 
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.ORGANIZATIONS.BY_ID(id), payload);
    return response.data;
  },

  /**
   * Deactivates an organization
   * @param {number|string} id 
   */
  delete: async (id) => {
    const response = await apiClient.delete(API_ENDPOINTS.ORGANIZATIONS.BY_ID(id));
    return response.data;
  },
};

export default organizationService;
