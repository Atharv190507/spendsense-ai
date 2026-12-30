import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { InlineConfirm } from '../InlineConfirm';

describe('InlineConfirm', () => {
  it('requires two explicit clicks and supports cancel without firing onConfirm', () => {
    const onConfirm = vi.fn();
    render(
      <InlineConfirm
        prompt="Uses 1 AI call"
        confirmLabel="Confirm"
        onConfirm={onConfirm}
        trigger={<button type="button">Regenerate</button>}
      />,
    );

    fireEvent.click(screen.getByRole('button', { name: 'Regenerate' }));
    expect(onConfirm).not.toHaveBeenCalled();
    expect(screen.getByText('Uses 1 AI call')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(onConfirm).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Regenerate' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirm' }));
    expect(onConfirm).toHaveBeenCalledTimes(1);
  });
});
