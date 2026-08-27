/**
 * Parses and normalizes API errors returned by the Spring Boot backend
 * @param {any} error 
 * @returns {{ message: string, code: string, status: number, raw: any }}
 */
export function parseApiError(error) {
  if (!error) {
    return {
      message: 'An unexpected error occurred. Please try again.',
      code: 'UNKNOWN_ERROR',
      status: 500,
      raw: null,
    };
  }

  // Axios response error
  if (error.response) {
    const data = error.response.data;
    const status = error.response.status;

    // Backend custom ErrorResponse format: { success: false, message: '...', code: '...', path: '...' }
    if (data && typeof data === 'object') {
      return {
        message: data.message || `Request failed with status ${status}`,
        code: data.code || `HTTP_${status}`,
        status,
        path: data.path || '',
        raw: data,
      };
    }

    return {
      message: error.response.statusText || `Request failed with status ${status}`,
      code: `HTTP_${status}`,
      status,
      raw: data,
    };
  }

  // Network / Connection Error
  if (error.request) {
    return {
      message: 'Unable to connect to the backend server. Please check your internet or server status.',
      code: 'NETWORK_ERROR',
      status: 0,
      raw: error,
    };
  }

  // Other runtime error
  return {
    message: error.message || 'An unexpected error occurred.',
    code: 'CLIENT_ERROR',
    status: 500,
    raw: error,
  };
}
