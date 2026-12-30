import { describe, it, expect } from 'vitest';
import { formatInr } from '../formatInr';

describe('formatInr', () => {
  it('formats Indian digit grouping correctly', () => {
    expect(formatInr(124500, true)).toBe('₹1,24,500');
    expect(formatInr(850.5)).toBe('₹850.50');
    expect(formatInr('46200', true)).toBe('₹46,200');
  });

  it('handles null and invalid inputs safely', () => {
    expect(formatInr(null, true)).toBe('₹0');
    expect(formatInr('not-a-number', true)).toBe('₹0');
  });
});
