import { z } from 'zod';

export const stockPurchaseSchema = z
  .object({
    productId: z.coerce.number().positive('Please select a product'),
    quantity: z.coerce
      .number({ invalid_type_error: 'Quantity must be a valid number' })
      .positive('Quantity must be greater than zero'),
    unitCost: z.coerce
      .number({ invalid_type_error: 'Unit cost must be a valid number' })
      .min(0, 'Unit cost cannot be negative')
      .optional()
      .or(z.literal('')),
    stockPoint: z.enum(['COMPANY', 'DEALER']),
    dealerId: z.coerce.number().optional().nullable(),
    remarks: z.string().max(1000, 'Remarks cannot exceed 1000 characters').optional().or(z.literal('')),
  })
  .refine(
    (data) => {
      if (data.stockPoint === 'DEALER') {
        return !!data.dealerId && data.dealerId > 0;
      }
      return true;
    },
    {
      message: 'Please select the target dealer for dealer stock inward',
      path: ['dealerId'],
    }
  );

export const stockTransferSchema = z
  .object({
    productId: z.coerce.number().positive('Please select a product'),
    quantity: z.coerce
      .number({ invalid_type_error: 'Quantity must be a valid number' })
      .positive('Quantity must be greater than zero'),
    fromStockPoint: z.enum(['COMPANY', 'DEALER']),
    fromDealerId: z.coerce.number().optional().nullable(),
    toStockPoint: z.enum(['COMPANY', 'DEALER']),
    toDealerId: z.coerce.number().optional().nullable(),
    remarks: z.string().max(1000, 'Remarks cannot exceed 1000 characters').optional().or(z.literal('')),
  })
  .refine(
    (data) => {
      if (data.fromStockPoint === 'DEALER') {
        return !!data.fromDealerId && data.fromDealerId > 0;
      }
      return true;
    },
    {
      message: 'Please select the source dealer',
      path: ['fromDealerId'],
    }
  )
  .refine(
    (data) => {
      if (data.toStockPoint === 'DEALER') {
        return !!data.toDealerId && data.toDealerId > 0;
      }
      return true;
    },
    {
      message: 'Please select the destination dealer',
      path: ['toDealerId'],
    }
  )
  .refine(
    (data) => {
      if (data.fromStockPoint === data.toStockPoint) {
        if (data.fromStockPoint === 'COMPANY') {
          return false; // Cannot transfer from Company to Company
        }
        return data.fromDealerId !== data.toDealerId;
      }
      return true;
    },
    {
      message: 'Source and destination stock points must be different',
      path: ['toStockPoint'],
    }
  );

export const stockAdjustmentSchema = z
  .object({
    productId: z.coerce.number().positive('Please select a product'),
    quantity: z.coerce
      .number({ invalid_type_error: 'Adjustment quantity must be a number' })
      .refine((val) => val !== 0, 'Adjustment quantity cannot be 0 (use positive to add, negative to deduct)'),
    stockPoint: z.enum(['COMPANY', 'DEALER']),
    dealerId: z.coerce.number().optional().nullable(),
    reason: z.string().max(500, 'Reason cannot exceed 500 characters').optional().or(z.literal('')),
    remarks: z.string().max(1000, 'Remarks cannot exceed 1000 characters').optional().or(z.literal('')),
  })
  .refine(
    (data) => {
      if (data.stockPoint === 'DEALER') {
        return !!data.dealerId && data.dealerId > 0;
      }
      return true;
    },
    {
      message: 'Please select the dealer for dealer stock adjustment',
      path: ['dealerId'],
    }
  );
