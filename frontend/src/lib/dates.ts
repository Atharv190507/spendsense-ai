const IST = 'Asia/Kolkata';

export function todayInKolkata(now: Date = new Date()): string {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: IST,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(now);
  const y = parts.find(p => p.type === 'year')?.value;
  const m = parts.find(p => p.type === 'month')?.value;
  const d = parts.find(p => p.type === 'day')?.value;
  return `${y}-${m}-${d}`;
}

export function currentPeriodInKolkata(now: Date = new Date()): string {
  return todayInKolkata(now).slice(0, 7);
}

export function formatDisplayDate(isoDate: string): string {
  if (!isoDate) return '';
  const date = new Date(`${isoDate}T00:00:00+05:30`);
  return new Intl.DateTimeFormat('en-IN', {
    timeZone: IST,
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(date);
}

export function formatPeriodLabel(period: string): string {
  if (!/^\d{4}-\d{2}$/.test(period)) return period;
  const date = new Date(`${period}-01T00:00:00+05:30`);
  return new Intl.DateTimeFormat('en-IN', {
    timeZone: IST,
    month: 'long',
    year: 'numeric',
  }).format(date);
}
