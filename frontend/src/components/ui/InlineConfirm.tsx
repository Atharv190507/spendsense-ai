import { useState } from 'react';

interface InlineConfirmProps {
  trigger: React.ReactNode;
  confirmLabel: string;
  prompt?: string;
  tone?: 'danger' | 'primary';
  disabled?: boolean;
  onConfirm: () => void;
}

/** Replaces native window.confirm() with a calm, keyboard-accessible inline two-step action. */
export function InlineConfirm({
  trigger,
  confirmLabel,
  prompt,
  tone = 'danger',
  disabled = false,
  onConfirm,
}: InlineConfirmProps) {
  const [confirming, setConfirming] = useState(false);

  if (!confirming) {
    return (
      <span
        onClick={() => {
          if (!disabled) setConfirming(true);
        }}
        className="inline-flex"
      >
        {trigger}
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 flex-wrap justify-end">
      {prompt && <span className="text-[11px] font-medium text-slate-600">{prompt}</span>}
      <button
        type="button"
        onClick={() => setConfirming(false)}
        className="px-2.5 py-1 rounded-md border border-slate-300 bg-white text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer transition-colors"
      >
        Cancel
      </button>
      <button
        type="button"
        disabled={disabled}
        onClick={() => {
          setConfirming(false);
          onConfirm();
        }}
        className={
          tone === 'danger'
            ? 'btn-danger-ghost'
            : 'inline-flex items-center px-2.5 py-1 rounded-md bg-[#0E7490] hover:bg-[#155E75] text-white text-xs font-semibold cursor-pointer transition-colors'
        }
      >
        {confirmLabel}
      </button>
    </span>
  );
}
