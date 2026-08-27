import { z } from 'zod';

export const farmerCreateSchema = z.object({
  dealerId: z
    .union([z.string(), z.number()])
    .transform((val) => (typeof val === 'string' ? parseInt(val, 10) : val))
    .refine((val) => !isNaN(val) && val > 0, {
      message: 'Assigned dealer is required',
    }),
  name: z
    .string()
    .trim()
    .min(1, 'Farmer full name is required')
    .max(150, 'Name cannot exceed 150 characters'),
  username: z
    .string()
    .trim()
    .min(3, 'Username must be at least 3 characters')
    .max(100, 'Username cannot exceed 100 characters')
    .regex(/^[a-zA-Z0-9_.-]+$/, 'Username can only contain letters, numbers, _, ., -'),
  password: z
    .string()
    .min(6, 'Password must be at least 6 characters'),
  email: z
    .string()
    .trim()
    .email('Invalid email address')
    .optional()
    .or(z.literal('')),
  phone: z
    .string()
    .trim()
    .regex(
      /^[0-9+()\- ]{5,50}$/,
      'Phone must be 5-50 valid digits/symbols (0-9, +, -, (), spaces)'
    )
    .optional()
    .or(z.literal('')),
  address: z.string().trim().optional().or(z.literal('')),
  village: z
    .string()
    .trim()
    .max(150, 'Village cannot exceed 150 characters')
    .optional()
    .or(z.literal('')),
  nid: z
    .string()
    .trim()
    .max(50, 'NID cannot exceed 50 characters')
    .optional()
    .or(z.literal('')),
});

export const farmerUpdateSchema = z.object({
  dealerId: z
    .union([z.string(), z.number()])
    .transform((val) => (typeof val === 'string' ? parseInt(val, 10) : val))
    .refine((val) => !isNaN(val) && val > 0, {
      message: 'Assigned dealer is required',
    }),
  name: z
    .string()
    .trim()
    .min(1, 'Farmer full name is required')
    .max(150, 'Name cannot exceed 150 characters'),
  email: z
    .string()
    .trim()
    .email('Invalid email address')
    .optional()
    .or(z.literal('')),
  newPassword: z
    .string()
    .min(6, 'New password must be at least 6 characters')
    .optional()
    .or(z.literal('')),
  phone: z
    .string()
    .trim()
    .regex(
      /^[0-9+()\- ]{5,50}$/,
      'Phone must be 5-50 valid digits/symbols (0-9, +, -, (), spaces)'
    )
    .optional()
    .or(z.literal('')),
  address: z.string().trim().optional().or(z.literal('')),
  village: z
    .string()
    .trim()
    .max(150, 'Village cannot exceed 150 characters')
    .optional()
    .or(z.literal('')),
  nid: z
    .string()
    .trim()
    .max(50, 'NID cannot exceed 50 characters')
    .optional()
    .or(z.literal('')),
  status: z.enum(['ACTIVE', 'INACTIVE'], {
    required_error: 'Status is required',
  }),
});
