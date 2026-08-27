import { z } from 'zod';

export const paymentCreateSchema = z
  .object({
    farmerId: z.coerce.number().positive('Please select a farmer'),
    dealerId: z.coerce.number().positive('Please select a dealer'),
    amount: z.coerce
      .number({ invalid_type_error: 'Payment amount must be a number' })
      .positive('Payment amount must be greater than 0'),
    paymentMethod: z.enum(['CASH', 'BANK', 'MOBILE_BANKING'], {
      required_error: 'Please select a payment method',
    }),
    referenceNumber: z
      .string()
      .trim()
      .max(100, 'Reference number cannot exceed 100 characters')
      .optional()
      .or(z.literal('')),
    paymentDate: z
      .string()
      .min(1, 'Payment date is required')
      .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format'),
    notes: z
      .string()
      .trim()
      .max(1000, 'Notes cannot exceed 1000 characters')
      .optional()
      .or(z.literal('')),
  })
  .refine(
    (data) => {
      if (data.paymentMethod !== 'CASH') {
        return !!data.referenceNumber && data.referenceNumber.trim().length > 0;
      }
      return true;
    },
    {
      message: 'Reference number / transaction ID is required for Bank and Mobile Banking payments',
      path: ['referenceNumber'],
    }
  );
