/**
 * Exact roles defined in PostgreSQL V2__roles_users.sql
 */
export const ROLES = {
  SUPER_ADMIN: 'SUPER_ADMIN',
  ORGANIZATION_ADMIN: 'ORGANIZATION_ADMIN',
  MANAGER: 'MANAGER',
  DEALER: 'DEALER',
  ACCOUNTANT: 'ACCOUNTANT',
  FARMER: 'FARMER',
};

export const ROLE_LABELS = {
  [ROLES.SUPER_ADMIN]: 'Super Administrator',
  [ROLES.ORGANIZATION_ADMIN]: 'Organization Admin',
  [ROLES.MANAGER]: 'Operations Manager',
  [ROLES.DEALER]: 'Poultry Dealer',
  [ROLES.ACCOUNTANT]: 'Accountant',
  [ROLES.FARMER]: 'Poultry Farmer',
};
