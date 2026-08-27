import { z } from 'zod';

export const productCreateSchema = z.object({
  categoryId: z.coerce.number().positive('Please select a valid product category'),
  name: z
    .string()
    .trim()
    .min(1, 'Product name is required')
    .max(150, 'Product name cannot exceed 150 characters'),
  sku: z
    .string()
    .trim()
    .min(1, 'SKU is required')
    .max(100, 'SKU cannot exceed 100 characters')
    .regex(
      /^[A-Za-z0-9_-]{1,100}$/,
      'SKU must only contain alphanumeric characters, underscores, or dashes (e.g. FEED-BROILER-01)'
    ),
  unit: z
    .string()
    .trim()
    .max(50, 'Unit cannot exceed 50 characters')
    .optional()
    .or(z.literal('')),
  purchasePrice: z.coerce
    .number({ invalid_type_error: 'Purchase price must be a number' })
    .min(0, 'Purchase price must not be negative'),
  sellingPrice: z.coerce
    .number({ invalid_type_error: 'Selling price must be a number' })
    .min(0, 'Selling price must not be negative'),
});

export const productUpdateSchema = productCreateSchema.extend({
  status: z.enum(['ACTIVE', 'INACTIVE'], {
    required_error: 'Status is required',
  }),
});
