import { z } from 'zod';

export const organizationCreateSchema = z.object({
  // Organization Details
  name: z
    .string()
    .trim()
    .min(1, 'Organization name is required')
    .max(150, 'Name cannot exceed 150 characters'),
  code: z
    .string()
    .trim()
    .min(2, 'Code must be at least 2 characters')
    .max(50, 'Code cannot exceed 50 characters')
    .regex(
      /^[A-Za-z0-9_-]{2,50}$/,
      'Code must contain only letters, numbers, dash or underscore (2-50 chars)'
    ),
  type: z.enum(['POULTRY_COMPANY', 'DEALER'], {
    required_error: 'Organization type is required',
  }),
  contactName: z.string().trim().max(150, 'Contact name cannot exceed 150 characters').optional().or(z.literal('')),
  contactEmail: z.string().trim().email('Invalid contact email').max(150).optional().or(z.literal('')),
  contactPhone: z.string().trim().max(50, 'Contact phone cannot exceed 50 characters').optional().or(z.literal('')),
  address: z.string().trim().optional().or(z.literal('')),

  // Initial Administrator User Details (Atomic creation)
  adminUsername: z
    .string()
    .trim()
    .max(100, 'Admin username cannot exceed 100 characters')
    .optional()
    .or(z.literal('')),
  adminPassword: z
    .string()
    .max(100, 'Password cannot exceed 100 characters')
    .optional()
    .or(z.literal('')),
  adminFullName: z.string().trim().max(150).optional().or(z.literal('')),
  adminEmail: z.string().trim().email('Invalid admin email').max(150).optional().or(z.literal('')),
  adminPhone: z.string().trim().max(50).optional().or(z.literal('')),

  // Dealer specific details if type is DEALER
  dealerPhone: z.string().trim().max(50).optional().or(z.literal('')),
  dealerNid: z.string().trim().max(50).optional().or(z.literal('')),
  dealerShopName: z.string().trim().max(150).optional().or(z.literal('')),
}).refine(
  (data) => {
    // If adminUsername is provided, adminPassword must be at least 8 characters
    if (data.adminUsername && data.adminUsername.length > 0) {
      return data.adminPassword && data.adminPassword.length >= 8;
    }
    return true;
  },
  {
    message: 'Admin password is required (min 8 characters) when creating an initial administrator user',
    path: ['adminPassword'],
  }
);

export const organizationUpdateSchema = z.object({
  name: z
    .string()
    .trim()
    .min(1, 'Organization name is required')
    .max(150, 'Name cannot exceed 150 characters'),
  code: z
    .string()
    .trim()
    .min(2, 'Code must be at least 2 characters')
    .max(50, 'Code cannot exceed 50 characters')
    .regex(
      /^[A-Za-z0-9_-]{2,50}$/,
      'Code must contain only letters, numbers, dash or underscore (2-50 chars)'
    ),
  contactName: z.string().trim().max(150).optional().or(z.literal('')),
  contactEmail: z.string().trim().email('Invalid contact email').max(150).optional().or(z.literal('')),
  contactPhone: z.string().trim().max(50).optional().or(z.literal('')),
  address: z.string().trim().optional().or(z.literal('')),
});
