import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { DraftPreview } from '../DraftPreview';

describe('DraftPreview', () => {
  const sampleDraft = {
    amount: 850,
    currency: 'INR',
    category: 'Food',
    date: '2026-01-22',
    merchant: 'Swiggy',
    note: 'dinner with Rahul',
    valid: true,
    promptVersion: 'parse-expense-v1',
    model: 'gpt-4o-mini',
  };

  it('never auto-saves and fires callbacks only on explicit user click', () => {
    const onConfirm = vi.fn();
    const onEdit = vi.fn();
    render(<DraftPreview draft={sampleDraft} categoryColor="#F97316" onConfirm={onConfirm} onEdit={onEdit} />);

    expect(onConfirm).not.toHaveBeenCalled();
    expect(screen.getByText(/review before saving/i)).toBeInTheDocument();
    expect(screen.getByText(/₹850\.00/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /save expense/i }));
    expect(onConfirm).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByRole('button', { name: /edit/i }));
    expect(onEdit).toHaveBeenCalledTimes(1);
  });
});
