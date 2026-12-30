import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Sparkles, Wand2, ArrowLeft, Info } from 'lucide-react';
import { financeApi, type ExpenseDraft, type CategorySuggestion } from '../api/finance';
import { ApiError } from '../api/client';
import { todayInKolkata } from '../lib/dates';
import { expenseFormSchema } from '../lib/schemas';
import { DraftPreview } from '../components/DraftPreview';

export function QuickAddPage() {
  const navigate = useNavigate();
  const qc = useQueryClient();

  const [mode, setMode] = useState<'expense' | 'income'>('expense');
  const [nlText, setNlText] = useState('');
  const [draft, setDraft] = useState<ExpenseDraft | null>(null);
  const [nlError, setNlError] = useState('');
  const [formError, setFormError] = useState('');
  const [suggestion, setSuggestion] = useState<CategorySuggestion | null>(null);

  const [amount, setAmount] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [merchant, setMerchant] = useState('');
  const [note, setNote] = useState('');
  const [date, setDate] = useState(todayInKolkata());
  const [source, setSource] = useState<'MANUAL' | 'AI_DRAFT'>('MANUAL');

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: financeApi.listCategories,
  });
  const categories = categoriesQuery.data ?? [];

  const parseMutation = useMutation({
    mutationFn: financeApi.parseExpense,
    onSuccess: data => {
      setNlError('');
      setDraft(data);
    },
    onError: err => {
      setDraft(null);
      setNlError(
        err instanceof ApiError
          ? err.message
          : "Couldn't understand — try '₹500 groceries today'.",
      );
      setNote(nlText);
    },
  });

  const suggestMutation = useMutation({
    mutationFn: () => financeApi.suggestCategory(note || merchant, merchant),
    onSuccess: data => {
      setSuggestion(data);
      const match = categories.find(c => c.name.toLowerCase() === data.category.toLowerCase());
      if (match) setCategoryId(String(match.id));
    },
  });

  const saveExpenseMutation = useMutation({
    mutationFn: financeApi.createExpense,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['expenses'] });
      qc.invalidateQueries({ queryKey: ['analytics'] });
      qc.invalidateQueries({ queryKey: ['budgets'] });
      navigate('/');
    },
    onError: err => {
      setFormError(err instanceof ApiError ? err.message : 'Could not save expense.');
    },
  });

  const saveIncomeMutation = useMutation({
    mutationFn: financeApi.createIncome,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['analytics'] });
      navigate('/');
    },
    onError: err => {
      setFormError(err instanceof ApiError ? err.message : 'Could not save income.');
    },
  });

  const handleConfirmDraft = () => {
    if (!draft) return;
    const cat =
      categories.find(c => c.name.toLowerCase() === draft.category.toLowerCase()) ?? categories[0];
    if (!cat) return;
    saveExpenseMutation.mutate({
      categoryId: cat.id,
      amount: draft.amount,
      merchant: draft.merchant || undefined,
      note: draft.note || undefined,
      expenseDate: draft.date,
      source: 'AI_DRAFT',
    });
  };

  const handleEditDraft = () => {
    if (!draft) return;
    const cat = categories.find(c => c.name.toLowerCase() === draft.category.toLowerCase());
    setAmount(String(draft.amount));
    setCategoryId(cat ? String(cat.id) : '');
    setMerchant(draft.merchant || '');
    setNote(draft.note || '');
    setDate(draft.date);
    setSource('AI_DRAFT');
    setDraft(null);
  };

  const handleManualSubmit = (e: FormEvent) => {
    e.preventDefault();
    setFormError('');
    if (mode === 'income') {
      const num = Number(amount);
      if (!Number.isFinite(num) || num <= 0) {
        setFormError('Amount must be greater than ₹0');
        return;
      }
      saveIncomeMutation.mutate({
        categoryId: categoryId ? Number(categoryId) : undefined,
        amount: num,
        sourceName: merchant || undefined,
        note: note || undefined,
        incomeDate: date,
      });
      return;
    }

    const parsed = expenseFormSchema.safeParse({
      categoryId,
      amount,
      merchant,
      note,
      expenseDate: date,
    });
    if (!parsed.success) {
      setFormError(parsed.error.issues[0]?.message || 'Check your input fields');
      return;
    }
    saveExpenseMutation.mutate({ ...parsed.data, source });
  };

  const draftColor = draft
    ? categories.find(c => c.name.toLowerCase() === draft.category.toLowerCase())?.color
    : undefined;

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={() => navigate(-1)}
          aria-label="Go back"
          className="btn-secondary min-w-[2.5rem] px-0"
        >
          <ArrowLeft className="w-4 h-4" />
        </button>
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Quick Add</h1>
          <p className="text-sm text-slate-600">
            Log in under 10 seconds — describe it or enter the details directly.
          </p>
        </div>
      </div>

      {/* Mode Switcher */}
      <div className="inline-flex bg-slate-200/75 p-1 rounded-xl" role="tablist" aria-label="Entry type">
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'expense'}
          onClick={() => {
            setMode('expense');
            setFormError('');
          }}
          className={`px-4 py-1.5 rounded-lg text-sm font-semibold transition-all cursor-pointer ${
            mode === 'expense'
              ? 'bg-white text-slate-900 shadow-sm'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Expense
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'income'}
          onClick={() => {
            setMode('income');
            setFormError('');
          }}
          className={`px-4 py-1.5 rounded-lg text-sm font-semibold transition-all cursor-pointer ${
            mode === 'income'
              ? 'bg-white text-slate-900 shadow-sm'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          Income
        </button>
      </div>

      {/* Natural Language AI Entry */}
      {mode === 'expense' && (
        <div className="space-y-3">
          <div className="card-surface border-cyan-200 p-4 sm:p-5 space-y-3">
            <label
              htmlFor="nl-input"
              className="flex items-center gap-1.5 text-sm font-semibold text-[#0E7490]"
            >
              <Sparkles className="w-4 h-4" />
              Describe it — you confirm before anything saves
            </label>
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                id="nl-input"
                type="text"
                value={nlText}
                onChange={e => setNlText(e.target.value)}
                placeholder='e.g. "₹850 dinner with Rahul yesterday" or "2k metro card today"'
                className="field-input flex-1"
                onKeyDown={e => {
                  if (e.key === 'Enter' && nlText.trim()) {
                    e.preventDefault();
                    parseMutation.mutate(nlText.trim());
                  }
                }}
              />
              <button
                type="button"
                disabled={!nlText.trim() || parseMutation.isPending}
                onClick={() => parseMutation.mutate(nlText.trim())}
                className="btn-primary shrink-0"
              >
                {parseMutation.isPending ? 'Parsing…' : 'Parse'}
              </button>
            </div>
            {nlError && (
              <p
                role="alert"
                className="text-xs text-amber-900 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2"
              >
                {nlError}
              </p>
            )}
          </div>

          {draft && (
            <DraftPreview
              draft={draft}
              categoryColor={draftColor}
              saving={saveExpenseMutation.isPending}
              onConfirm={handleConfirmDraft}
              onEdit={handleEditDraft}
            />
          )}
        </div>
      )}

      {/* Manual Form */}
      <form onSubmit={handleManualSubmit} className="card-surface p-5 sm:p-6 space-y-4">
        <h2 className="text-sm font-semibold text-slate-900">
          {mode === 'expense' ? 'Or enter manually' : 'Income details'}
        </h2>

        {formError && (
          <div
            role="alert"
            className="text-sm text-red-800 bg-red-50 border border-red-200 rounded-xl px-4 py-2.5"
          >
            {formError}
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label htmlFor="amount" className="block text-sm font-medium text-slate-700 mb-1.5">
              Amount (INR)
            </label>
            <div className="relative">
              <span className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-500 font-semibold pointer-events-none">
                ₹
              </span>
              <input
                id="amount"
                type="number"
                step="0.01"
                min="0.01"
                required
                value={amount}
                onChange={e => setAmount(e.target.value)}
                placeholder="0.00"
                className="field-input pl-8 tabular-nums"
              />
            </div>
          </div>

          <div>
            <label htmlFor="date" className="block text-sm font-medium text-slate-700 mb-1.5">
              Date
            </label>
            <input
              id="date"
              type="date"
              required
              value={date}
              onChange={e => setDate(e.target.value)}
              className="field-input"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label htmlFor="merchant" className="block text-sm font-medium text-slate-700 mb-1.5">
              {mode === 'expense' ? 'Merchant' : 'Source'}
            </label>
            <input
              id="merchant"
              type="text"
              value={merchant}
              onChange={e => setMerchant(e.target.value)}
              placeholder={mode === 'expense' ? 'Swiggy, Uber, DMart…' : 'Salary, Freelance…'}
              className="field-input"
            />
          </div>

          <div>
            <label htmlFor="category" className="block text-sm font-medium text-slate-700 mb-1.5">
              Category
            </label>
            <div className="flex gap-2">
              <select
                id="category"
                required={mode === 'expense'}
                value={categoryId}
                onChange={e => {
                  setCategoryId(e.target.value);
                  setSuggestion(null);
                }}
                className="field-input flex-1"
              >
                <option value="">Select category…</option>
                {categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
              {mode === 'expense' && (
                <button
                  type="button"
                  title="Suggest category using AI with rules fallback"
                  aria-label="Suggest category"
                  disabled={(!note && !merchant) || suggestMutation.isPending}
                  onClick={() => suggestMutation.mutate()}
                  className="min-w-[2.5rem] min-h-[2.5rem] inline-flex items-center justify-center rounded-xl border border-cyan-200 bg-[#ECFEFF] text-[#0E7490] hover:bg-cyan-100 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer transition-colors"
                >
                  <Wand2 className={`w-4 h-4 ${suggestMutation.isPending ? 'animate-pulse' : ''}`} />
                </button>
              )}
            </div>
            {suggestion && (
              <p className="mt-1.5 inline-flex items-center gap-1 text-[11px] text-[#0E7490]">
                <Info className="w-3 h-3 shrink-0" />
                <span>
                  Suggested <strong>{suggestion.category}</strong> via{' '}
                  {suggestion.source === 'LLM' ? 'AI' : 'rules fallback'} — {suggestion.reason}
                </span>
              </p>
            )}
          </div>
        </div>

        <div>
          <label htmlFor="note" className="block text-sm font-medium text-slate-700 mb-1.5">
            Note
          </label>
          <textarea
            id="note"
            rows={2}
            value={note}
            onChange={e => setNote(e.target.value)}
            placeholder="Optional context (kept private and excluded from monthly insight prompts)"
            className="field-input py-2.5"
          />
        </div>

        <button
          type="submit"
          disabled={saveExpenseMutation.isPending || saveIncomeMutation.isPending}
          className="btn-primary w-full bg-slate-900 hover:bg-slate-800 shadow-none"
        >
          {saveExpenseMutation.isPending || saveIncomeMutation.isPending
            ? 'Saving…'
            : mode === 'expense'
              ? 'Save expense'
              : 'Save income'}
        </button>
      </form>
    </div>
  );
}
