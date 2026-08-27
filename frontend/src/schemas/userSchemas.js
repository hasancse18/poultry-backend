import { z } from 'zod';
import { ROLES } from '../constants/roles';

export const userCreateSchema = z.object({
  username: z
    .string()
    .trim()
    .min(3, 'Username must be at least 3 characters')
    .max(100, 'Username cannot exceed 100 characters')
    .regex(
      /^[a-zA-Z0-9._-]+$/,
      'Username must contain only letters, digits, dot, dash, or underscore'
    ),
  password: z
    .string()
    .min(8, 'Password must be at least 8 characters')
    .max(100, 'Password cannot exceed 100 characters'),
  fullName: z
    .string()
    .trim()
    .min(1, 'Full name is required')
    .max(150, 'Full name cannot exceed 150 characters'),
  email: z.string().trim().email('Invalid email address').max(150).optional().or(z.literal('')),
  phone: z.string().trim().max(50, 'Phone cannot exceed 50 characters').optional().or(z.literal('')),
  roles: z
    .array(z.string())
    .min(1, 'At least one role must be assigned')
    .refine(
      (roles) => !roles.includes(ROLES.SUPER_ADMIN),
      'SUPER_ADMIN role cannot be assigned to tenant users'
    )
    .refine(
      (roles) => !roles.includes(ROLES.DEALER),
      'Dealers must be created with their business profile from the Dealers menu'
    )
    .refine(
      (roles) => !roles.includes(ROLES.FARMER),
      'Farmers must be created with their farm profile from the Farmers menu'
    ),
});

export const userUpdateSchema = z.object({
  fullName: z
    .string()
    .trim()
    .min(1, 'Full name is required')
    .max(150, 'Full name cannot exceed 150 characters'),
  email: z.string().trim().email('Invalid email address').max(150).optional().or(z.literal('')),
  phone: z.string().trim().max(50, 'Phone cannot exceed 50 characters').optional().or(z.literal('')),
  roles: z
    .array(z.string())
    .min(1, 'At least one role must be assigned')
    .refine(
      (roles) => !roles.includes(ROLES.SUPER_ADMIN),
      'SUPER_ADMIN role cannot be assigned to tenant users'
    ),
  status: z.enum(['ACTIVE', 'INACTIVE'], {
    required_error: 'Status is required',
  }),
});

export const passwordResetSchema = z.object({
  newPassword: z
    .string()
    .min(8, 'New password must be at least 8 characters')
    .max(100, 'New password cannot exceed 100 characters'),
  confirmPassword: z.string().min(8, 'Please confirm the new password'),
}).refine((data) => data.newPassword === data.confirmPassword, {
  message: 'Passwords do not match',
  path: ['confirmPassword'],
});
