import { z } from 'zod';

export const expenseFormSchema = z.object({
  categoryId: z.coerce.number().int().positive('Please select a category'),
  amount: z.coerce
    .number()
    .finite('Enter a valid amount')
    .positive('Amount must be greater than ₹0')
    .refine(v => Math.round(v * 100) === v * 100 || /^\d+(\.\d{1,2})?$/.test(String(v)), {
      message: 'Use at most 2 decimal places',
    }),
  merchant: z.string().max(120).optional().default(''),
  note: z.string().max(1000).optional().default(''),
  expenseDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Choose a valid date'),
});

export type ExpenseFormValues = z.infer<typeof expenseFormSchema>;
