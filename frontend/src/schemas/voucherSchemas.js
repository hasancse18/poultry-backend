import { z } from 'zod';

export const voucherItemSchema = z.object({
  productId: z.coerce.number().positive('Please select a product'),
  quantity: z.coerce
    .number({ invalid_type_error: 'Quantity must be a number' })
    .positive('Quantity must be greater than 0'),
  unitPrice: z.coerce
    .number({ invalid_type_error: 'Unit price must be a number' })
    .min(0, 'Unit price cannot be negative'),
});

export const voucherCreateSchema = z.object({
  dealerId: z.coerce.number().positive('Please select a dealer'),
  farmerId: z.coerce.number().positive('Please select a farmer'),
  voucherDate: z
    .string()
    .min(1, 'Voucher date is required')
    .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format'),
  discount: z.coerce
    .number({ invalid_type_error: 'Discount must be a number' })
    .min(0, 'Discount cannot be negative')
    .default(0),
  items: z
    .array(voucherItemSchema)
    .min(1, 'At least one product item is required in the voucher'),
});

export const voucherUpdateSchema = z.object({
  voucherDate: z
    .string()
    .min(1, 'Voucher date is required')
    .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format'),
  discount: z.coerce
    .number({ invalid_type_error: 'Discount must be a number' })
    .min(0, 'Discount cannot be negative')
    .default(0),
  items: z
    .array(voucherItemSchema)
    .min(1, 'At least one product item is required in the voucher'),
});
