import { describe, it, expect } from 'vitest';
import { todayInKolkata, currentPeriodInKolkata } from '../dates';

describe('Kolkata date helpers', () => {
  it('rolls over to next day at 19:00 UTC (00:30 IST)', () => {
    const utcNight = new Date('2026-01-22T19:00:00Z');
    expect(todayInKolkata(utcNight)).toBe('2026-01-23');
    expect(currentPeriodInKolkata(utcNight)).toBe('2026-01');
  });

  it('rolls over month correctly on Jan 31 19:30 UTC (Feb 1 01:00 IST)', () => {
    const utcMonthEnd = new Date('2026-01-31T19:30:00Z');
    expect(todayInKolkata(utcMonthEnd)).toBe('2026-02-01');
    expect(currentPeriodInKolkata(utcMonthEnd)).toBe('2026-02');
  });
});
