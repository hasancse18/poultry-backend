import { z } from 'zod';

export const batchCreateSchema = z.object({
  farmerId: z.coerce.number().positive('Please select a farmer'),
  placementDate: z
    .string()
    .min(1, 'Placement date is required')
    .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format'),
  initialQuantity: z.coerce
    .number({ invalid_type_error: 'Initial bird quantity must be a number' })
    .positive('Initial bird quantity must be greater than zero'),
  notes: z
    .string()
    .max(1000, 'Notes cannot exceed 1000 characters')
    .optional()
    .or(z.literal('')),
});

export const batchUpdateSchema = z.object({
  status: z.enum(['ACTIVE', 'SOLD', 'CLOSED', 'CANCELLED'], {
    required_error: 'Status is required',
  }),
  notes: z
    .string()
    .max(1000, 'Notes cannot exceed 1000 characters')
    .optional()
    .or(z.literal('')),
});

export const dailyRecordSchema = z.object({
  recordDate: z
    .string()
    .min(1, 'Record date is required')
    .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format'),
  mortality: z.coerce
    .number({ invalid_type_error: 'Mortality must be a number' })
    .min(0, 'Mortality cannot be negative')
    .default(0),
  feedRequired: z.coerce
    .number({ invalid_type_error: 'Feed required must be a number' })
    .min(0, 'Feed required cannot be negative')
    .default(0),
  feedConsumed: z.coerce
    .number({ invalid_type_error: 'Feed consumed must be a number' })
    .min(0, 'Feed consumed cannot be negative')
    .default(0),
  medicineUsage: z.coerce
    .number({ invalid_type_error: 'Medicine usage must be a number' })
    .min(0, 'Medicine usage cannot be negative')
    .default(0),
  vaccineUsage: z.coerce
    .number({ invalid_type_error: 'Vaccine usage must be a number' })
    .min(0, 'Vaccine usage cannot be negative')
    .default(0),
  averageWeight: z.coerce
    .number({ invalid_type_error: 'Average weight must be a number' })
    .min(0, 'Average weight cannot be negative')
    .optional()
    .or(z.literal('')),
  notes: z
    .string()
    .max(1000, 'Notes cannot exceed 1000 characters')
    .optional()
    .or(z.literal('')),
});
