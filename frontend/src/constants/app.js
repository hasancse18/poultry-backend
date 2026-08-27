export const APP_CONFIG = {
  name: import.meta.env.VITE_APP_NAME || 'PoultrySaas',
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1',
  defaultPageSize: 10,
  pageSizeOptions: [10, 25, 50, 100],
  tokenStorageKey: 'poultry_auth_token',
  userStorageKey: 'poultry_auth_user',
};
