/**
 * Formats a number or string into currency display (e.g., $1,234.50 or local currency)
 * @param {number|string} amount 
 * @param {string} currency 
 * @returns {string}
 */
export function formatCurrency(amount, currency = 'USD') {
  if (amount === null || amount === undefined || isNaN(Number(amount))) {
    return '$0.00';
  }
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(amount));
}

/**
 * Formats an ISO date string into readable local format (e.g., Aug 27, 2026, 04:58 AM)
 * @param {string|Date} dateStr 
 * @param {boolean} includeTime 
 * @returns {string}
 */
export function formatDate(dateStr, includeTime = false) {
  if (!dateStr) return '—';
  try {
    const date = new Date(dateStr);
    if (isNaN(date.getTime())) return String(dateStr);
    
    const options = {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    };
    
    if (includeTime) {
      options.hour = '2-digit';
      options.minute = '2-digit';
    }
    
    return new Intl.DateTimeFormat('en-US', options).format(date);
  } catch {
    return String(dateStr);
  }
}

/**
 * Formats numeric quantities with decimal places and unit suffix
 * @param {number} qty 
 * @param {string} unit 
 * @returns {string}
 */
export function formatQuantity(qty, unit = '') {
  if (qty === null || qty === undefined) return '0';
  const formatted = new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
  }).format(Number(qty));
  return unit ? `${formatted} ${unit}` : formatted;
}

/**
 * Returns user-friendly status text and color theme mapping
 * @param {string} status 
 * @returns {{ label: string, variant: 'success' | 'warning' | 'danger' | 'info' | 'default' }}
 */
export function getStatusBadgeConfig(status) {
  if (!status) return { label: 'Unknown', variant: 'default' };

  const s = String(status).toUpperCase();
  switch (s) {
    case 'ACTIVE':
    case 'CONFIRMED':
    case 'POSTED':
    case 'COMPLETED':
    case 'APPROVED':
      return { label: s, variant: 'success' };
    case 'PENDING':
    case 'DRAFT':
    case 'IN_PROGRESS':
      return { label: s, variant: 'warning' };
    case 'CANCELLED':
    case 'REJECTED':
    case 'INACTIVE':
      return { label: s, variant: 'danger' };
    case 'REVERSED':
      return { label: s, variant: 'info' };
    default:
      return { label: s, variant: 'default' };
  }
}
