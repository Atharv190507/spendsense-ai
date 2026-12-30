import { Check, Pencil, Sparkles, ShieldAlert } from 'lucide-react';
import type { ExpenseDraft } from '../api/finance';
import { formatInr } from '../lib/formatInr';
import { formatDisplayDate } from '../lib/dates';
import { CategoryChip } from './CategoryChip';
import BorderGlow from './reactbits/BorderGlow';

interface DraftPreviewProps {
  draft: ExpenseDraft;
  categoryColor?: string;
  saving?: boolean;
  onConfirm: () => void;
  onEdit: () => void;
}

/** Non-negotiable UX rule: AI drafts are ALWAYS previewed and NEVER auto-saved. */
export function DraftPreview({ draft, categoryColor, saving = false, onConfirm, onEdit }: DraftPreviewProps) {
  return (
    <BorderGlow
      backgroundColor="#ffffff"
      glowColor="192 85% 42%"
      borderRadius={16}
      glowIntensity={0.38}
      colors={['#0e7490', '#06b6d4', '#10b981']}
      className="card-surface border-cyan-200/80"
    >
      <div className="p-5 space-y-4">
        <div className="flex items-center justify-between gap-2 flex-wrap">
          <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#0E7490]">
            <Sparkles className="w-3.5 h-3.5" />
            <span>AI Draft — review before saving</span>
          </div>
          <span className="inline-flex items-center gap-1 text-[11px] text-slate-500">
            <ShieldAlert className="w-3 h-3" />
            {draft.promptVersion} · {draft.model}
          </span>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-sm">
          <div>
            <div className="text-[11px] text-slate-500">Amount</div>
            <div className="text-lg font-bold text-slate-900 tabular-nums">{formatInr(draft.amount)}</div>
          </div>
          <div>
            <div className="text-[11px] text-slate-500 mb-1">Category</div>
            <CategoryChip name={draft.category} color={categoryColor} />
          </div>
          <div>
            <div className="text-[11px] text-slate-500">Date</div>
            <div className="font-medium text-slate-900">{formatDisplayDate(draft.date)}</div>
          </div>
          <div>
            <div className="text-[11px] text-slate-500">Merchant</div>
            <div className="font-medium text-slate-900 truncate">{draft.merchant || '—'}</div>
          </div>
        </div>

        {draft.note && (
          <div className="text-xs text-slate-600 bg-slate-50 border border-slate-200/70 rounded-lg px-3 py-2">
            Note: {draft.note}
          </div>
        )}

        <div className="flex items-center justify-end gap-2 pt-1">
          <button type="button" onClick={onEdit} className="btn-secondary">
            <Pencil className="w-3.5 h-3.5" />
            Edit
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={saving}
            className="btn-primary"
          >
            <Check className="w-4 h-4" />
            {saving ? 'Saving…' : 'Save expense'}
          </button>
        </div>
      </div>
    </BorderGlow>
  );
}
