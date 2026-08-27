import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const userService = {
  /**
   * Creates a new user in current tenant organization
   * @param {object} payload 
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.USERS.BASE, payload);
    return response.data;
  },

  /**
   * Lists users in current tenant organization
   * @param {{ search?: string, page?: number, size?: number, sort?: string }} params 
   */
  list: async (params = { search: '', page: 0, size: 20 }) => {
    const response = await apiClient.get(API_ENDPOINTS.USERS.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single user by ID within current tenant organization
   * @param {number|string} id 
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.USERS.BY_ID(id));
    return response.data;
  },

  /**
   * Updates user profile, roles, and status
   * @param {number|string} id 
   * @param {object} payload 
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.USERS.BY_ID(id), payload);
    return response.data;
  },

  /**
   * Deactivates user (sets status to INACTIVE)
   * @param {number|string} id 
   */
  delete: async (id) => {
    const response = await apiClient.delete(API_ENDPOINTS.USERS.BY_ID(id));
    return response.data;
  },

  /**
   * Resets password for user
   * @param {number|string} id 
   * @param {{ newPassword: string }} payload 
   */
  resetPassword: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.USERS.PASSWORD(id), payload);
    return response.data;
  },
};

export default userService;
