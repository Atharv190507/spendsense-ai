const INR_FULL = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const INR_COMPACT = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 0,
  maximumFractionDigits: 0,
});

export function formatInr(amount: number | string | null | undefined, compact = false): string {
  const num = typeof amount === 'string' ? Number.parseFloat(amount) : (amount ?? 0);
  const safe = Number.isFinite(num) ? num : 0;
  return compact && Number.isInteger(safe) ? INR_COMPACT.format(safe) : INR_FULL.format(safe);
}

export function formatInrPlain(amount: number | string): number {
  const num = typeof amount === 'string' ? Number.parseFloat(amount) : amount;
  return Number.isFinite(num) ? num : 0;
}
