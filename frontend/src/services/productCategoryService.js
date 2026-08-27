import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const productCategoryService = {
  /**
   * Fetches product categories
   * @param {{ search?: string, status?: string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (params = { size: 50 }) => {
    const response = await apiClient.get(API_ENDPOINTS.PRODUCT_CATEGORIES.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single product category
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.PRODUCT_CATEGORIES.BY_ID(id));
    return response.data;
  },

  /**
   * Creates a product category
   * @param {{ name: string, code: string }} payload 
   * @returns {Promise<any>}
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.PRODUCT_CATEGORIES.BASE, payload);
    return response.data;
  },

  /**
   * Updates a product category
   * @param {number|string} id 
   * @param {{ name: string, code: string, status: string }} payload 
   * @returns {Promise<any>}
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.PRODUCT_CATEGORIES.BY_ID(id), payload);
    return response.data;
  },
};

export default productCategoryService;
