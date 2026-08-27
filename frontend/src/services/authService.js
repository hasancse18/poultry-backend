import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const authService = {
  /**
   * Performs user login
   * @param {{ username: string, password: string }} credentials 
   * @returns {Promise<{ accessToken: string, tokenType: string, expiresIn: number }>}
   */
  login: async (credentials) => {
    const response = await apiClient.post(API_ENDPOINTS.AUTH.LOGIN, credentials);
    return response.data;
  },

  /**
   * Fetches current authenticated user profile
   * @returns {Promise<{ id: number, username: string, fullName: string, email: string, phone: string, organizationId: number, dealerId: number|null, farmerId: number|null, roles: string[], status: string }>}
   */
  getMe: async () => {
    const response = await apiClient.get(API_ENDPOINTS.AUTH.ME);
    return response.data;
  },

  /**
   * Updates authenticated user's password
   * @param {{ currentPassword: string, newPassword: string }} payload 
   * @returns {Promise<void>}
   */
  changePassword: async (payload) => {
    const response = await apiClient.put(API_ENDPOINTS.AUTH.CHANGE_PASSWORD, payload);
    return response.data;
  },
};
