import apiClient from '../api/client';
import { API_ENDPOINTS } from '../api/endpoints';

export const productService = {
  /**
   * Fetches paginated products list with optional filters
   * @param {{ categoryId?: number|string, search?: string, status?: string, page?: number, size?: number, sort?: string }} params 
   * @returns {Promise<{ content: Array<any>, totalElements: number, totalPages: number, page: number, size: number }>}
   */
  list: async (params = {}) => {
    const response = await apiClient.get(API_ENDPOINTS.PRODUCTS.BASE, { params });
    return response.data;
  },

  /**
   * Gets a single product by ID
   * @param {number|string} id 
   * @returns {Promise<any>}
   */
  get: async (id) => {
    const response = await apiClient.get(API_ENDPOINTS.PRODUCTS.BY_ID(id));
    return response.data;
  },

  /**
   * Creates a new product in the organization
   * @param {{ categoryId: number, name: string, sku: string, unit?: string, purchasePrice: number|string, sellingPrice: number|string }} payload 
   * @returns {Promise<any>}
   */
  create: async (payload) => {
    const response = await apiClient.post(API_ENDPOINTS.PRODUCTS.BASE, payload);
    return response.data;
  },

  /**
   * Updates an existing product
   * @param {number|string} id 
   * @param {{ categoryId: number, name: string, sku: string, unit?: string, purchasePrice: number|string, sellingPrice: number|string, status: string }} payload 
   * @returns {Promise<any>}
   */
  update: async (id, payload) => {
    const response = await apiClient.put(API_ENDPOINTS.PRODUCTS.BY_ID(id), payload);
    return response.data;
  },

  /**
   * Deactivates a product (sets status to INACTIVE)
   * @param {number|string} id 
   * @returns {Promise<void>}
   */
  delete: async (id) => {
    const response = await apiClient.delete(API_ENDPOINTS.PRODUCTS.BY_ID(id));
    return response.data;
  },
};

export default productService;
