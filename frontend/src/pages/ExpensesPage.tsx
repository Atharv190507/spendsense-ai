import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Search, Trash2, Sparkles, X } from 'lucide-react';
import { financeApi } from '../api/finance';
import { ApiError } from '../api/client';
import { formatInr } from '../lib/formatInr';
import { formatDisplayDate } from '../lib/dates';
import { CategoryChip } from '../components/CategoryChip';
import { PageHeader } from '../components/ui/PageHeader';
import { ErrorBanner } from '../components/ui/ErrorBanner';
import { InlineConfirm } from '../components/ui/InlineConfirm';
import { Skeleton } from '../components/ui/Skeleton';

export function ExpensesPage() {
  const qc = useQueryClient();
  const [q, setQ] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [page, setPage] = useState(0);

  const hasFilters = Boolean(q || categoryId || from || to);

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: financeApi.listCategories,
  });

  const expensesQuery = useQuery({
    queryKey: ['expenses', { q, categoryId, from, to, page }],
    queryFn: () =>
      financeApi.listExpenses({
        q: q || undefined,
        categoryId: categoryId || undefined,
        from: from || undefined,
        to: to || undefined,
        page,
        size: 15,
      }),
  });

  const deleteMutation = useMutation({
    mutationFn: financeApi.deleteExpense,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['expenses'] });
      qc.invalidateQueries({ queryKey: ['analytics'] });
      qc.invalidateQueries({ queryKey: ['budgets'] });
    },
  });

  const clearFilters = () => {
    setQ('');
    setCategoryId('');
    setFrom('');
    setTo('');
    setPage(0);
  };

  const items = expensesQuery.data?.items ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Transactions"
        description="Search, filter by date or category, and manage your logged expenses."
        action={
          <Link to="/expenses/new" className="btn-primary">
            <Plus className="w-4 h-4" />
            Add expense
          </Link>
        }
      />

      {/* Filter Bar */}
      <div className="card-surface p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-3 items-end">
        <div className="lg:col-span-4 relative">
          <label htmlFor="tx-search" className="block text-[11px] font-medium text-slate-600 mb-1">
            Search
          </label>
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              id="tx-search"
              type="search"
              value={q}
              onChange={e => {
                setQ(e.target.value);
                setPage(0);
              }}
              placeholder="Merchant, note, or category…"
              className="field-input pl-9"
            />
          </div>
        </div>

        <div className="lg:col-span-3">
          <label htmlFor="tx-cat" className="block text-[11px] font-medium text-slate-600 mb-1">
            Category
          </label>
          <select
            id="tx-cat"
            value={categoryId}
            onChange={e => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
            className="field-input"
          >
            <option value="">All categories</option>
            {(categoriesQuery.data ?? []).map(c => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        <div className="lg:col-span-2">
          <label htmlFor="tx-from" className="block text-[11px] font-medium text-slate-600 mb-1">
            From
          </label>
          <input
            id="tx-from"
            type="date"
            value={from}
            onChange={e => {
              setFrom(e.target.value);
              setPage(0);
            }}
            className="field-input"
          />
        </div>

        <div className="lg:col-span-2">
          <label htmlFor="tx-to" className="block text-[11px] font-medium text-slate-600 mb-1">
            To
          </label>
          <input
            id="tx-to"
            type="date"
            value={to}
            onChange={e => {
              setTo(e.target.value);
              setPage(0);
            }}
            className="field-input"
          />
        </div>

        <div className="lg:col-span-1 flex justify-end">
          {hasFilters && (
            <button
              type="button"
              onClick={clearFilters}
              title="Clear filters"
              aria-label="Clear filters"
              className="btn-secondary w-full lg:w-10 lg:px-0"
            >
              <X className="w-4 h-4" />
              <span className="lg:hidden">Clear</span>
            </button>
          )}
        </div>
      </div>

      {expensesQuery.isError && (
        <ErrorBanner
          title="Could not load transactions"
          message={
            expensesQuery.error instanceof ApiError
              ? expensesQuery.error.message
              : 'Please check your connection and retry.'
          }
          onRetry={() => expensesQuery.refetch()}
        />
      )}

      {/* Table */}
      <div className="card-surface overflow-hidden">
        {expensesQuery.isLoading ? (
          <div className="p-5 space-y-3" aria-busy="true">
            {[0, 1, 2, 3, 4].map(i => (
              <Skeleton key={i} className="h-11 w-full" />
            ))}
          </div>
        ) : items.length === 0 ? (
          <div className="p-12 text-center space-y-2">
            <p className="text-sm font-medium text-slate-800">
              {hasFilters ? 'No matching transactions' : 'No transactions logged yet'}
            </p>
            <p className="text-xs text-slate-500">
              {hasFilters
                ? 'Try widening your date range or clearing filters.'
                : 'Start by adding your first expense in under 10 seconds.'}
            </p>
            <div className="pt-2">
              {hasFilters ? (
                <button type="button" onClick={clearFilters} className="btn-secondary text-xs">
                  Clear filters
                </button>
              ) : (
                <Link to="/expenses/new" className="btn-primary text-xs">
                  Add expense
                </Link>
              )}
            </div>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 border-b border-slate-200 text-[11px] text-slate-500 uppercase tracking-wide">
                <tr>
                  <th className="text-left px-5 py-3 font-semibold">Date</th>
                  <th className="text-left px-5 py-3 font-semibold">Category</th>
                  <th className="text-left px-5 py-3 font-semibold">Merchant / Note</th>
                  <th className="text-right px-5 py-3 font-semibold">Amount</th>
                  <th className="text-right px-5 py-3 font-semibold w-40">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {items.map(tx => (
                  <tr key={tx.id} className="hover:bg-slate-50/80 transition-colors">
                    <td className="px-5 py-3.5 text-slate-600 whitespace-nowrap tabular-nums">
                      {formatDisplayDate(tx.expenseDate)}
                    </td>
                    <td className="px-5 py-3.5 whitespace-nowrap">
                      <CategoryChip name={tx.categoryName} color={tx.categoryColor} />
                    </td>
                    <td className="px-5 py-3.5 min-w-[200px]">
                      <div className="font-medium text-slate-900 flex items-center gap-1.5">
                        <span>{tx.merchant || tx.note || 'Expense'}</span>
                        {tx.source === 'AI_DRAFT' && (
                          <span
                            title="Logged via AI draft"
                            className="inline-flex items-center gap-0.5 text-[10px] px-1.5 py-0.5 rounded-full bg-[#ECFEFF] text-[#0E7490] border border-cyan-200/80 font-semibold"
                          >
                            <Sparkles className="w-2.5 h-2.5" /> AI
                          </span>
                        )}
                      </div>
                      {tx.merchant && tx.note && (
                        <div className="text-xs text-slate-500 mt-0.5">{tx.note}</div>
                      )}
                    </td>
                    <td className="px-5 py-3.5 text-right font-semibold text-red-700 tabular-nums whitespace-nowrap">
                      −{formatInr(tx.amount)}
                    </td>
                    <td className="px-5 py-3.5 text-right whitespace-nowrap">
                      <InlineConfirm
                        confirmLabel="Delete"
                        disabled={deleteMutation.isPending}
                        onConfirm={() => deleteMutation.mutate(tx.id)}
                        trigger={
                          <button
                            type="button"
                            aria-label={`Delete expense ${tx.merchant || tx.note || tx.id}`}
                            className="min-w-[36px] min-h-[36px] inline-flex items-center justify-center rounded-lg text-slate-400 hover:text-red-600 hover:bg-red-50 transition-colors cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        }
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {(expensesQuery.data?.totalPages ?? 1) > 1 && (
          <div className="px-5 py-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-600 bg-slate-50/50">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage(p => Math.max(0, p - 1))}
              className="btn-secondary min-h-[2rem] px-3 text-xs"
            >
              Previous
            </button>
            <span className="tabular-nums">
              Page {page + 1} of {expensesQuery.data?.totalPages}
              <span className="text-slate-400 ml-2">
                ({expensesQuery.data?.totalElements} total)
              </span>
            </span>
            <button
              type="button"
              disabled={page + 1 >= (expensesQuery.data?.totalPages ?? 1)}
              onClick={() => setPage(p => p + 1)}
              className="btn-secondary min-h-[2rem] px-3 text-xs"
            >
              Next
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
