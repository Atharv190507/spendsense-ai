import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, CheckCircle2, PiggyBank } from 'lucide-react';
import { financeApi } from '../api/finance';
import { ApiError } from '../api/client';
import { currentPeriodInKolkata, formatPeriodLabel } from '../lib/dates';
import { formatInr } from '../lib/formatInr';
import { BudgetBar } from '../components/BudgetBar';
import { PageHeader } from '../components/ui/PageHeader';
import { ErrorBanner } from '../components/ui/ErrorBanner';
import { Skeleton } from '../components/ui/Skeleton';

export function BudgetsPage() {
  const qc = useQueryClient();
  const period = currentPeriodInKolkata();
  const [categoryId, setCategoryId] = useState('');
  const [limitAmount, setLimitAmount] = useState('');
  const [formError, setFormError] = useState('');

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: financeApi.listCategories,
  });
  const budgetsQuery = useQuery({
    queryKey: ['budgets', period],
    queryFn: () => financeApi.listBudgets(period),
  });
  const alertsQuery = useQuery({
    queryKey: ['budget-alerts', period],
    queryFn: () => financeApi.listAlerts(period),
  });

  const upsertMutation = useMutation({
    mutationFn: () => financeApi.upsertBudget(Number(categoryId), period, Number(limitAmount)),
    onSuccess: () => {
      setLimitAmount('');
      setFormError('');
      qc.invalidateQueries({ queryKey: ['budgets', period] });
      qc.invalidateQueries({ queryKey: ['budget-alerts', period] });
      qc.invalidateQueries({ queryKey: ['analytics'] });
    },
    onError: err => {
      setFormError(err instanceof ApiError ? err.message : 'Unable to save budget limit.');
    },
  });

  const ackMutation = useMutation({
    mutationFn: financeApi.acknowledgeAlert,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['budget-alerts', period] }),
  });

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!categoryId) {
      setFormError('Select a category first.');
      return;
    }
    if (Number(limitAmount) <= 0) {
      setFormError('Monthly limit must be greater than ₹0.');
      return;
    }
    upsertMutation.mutate();
  };

  const activeAlerts = (alertsQuery.data ?? []).filter(a => !a.acknowledged);

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Budgets · ${formatPeriodLabel(period)}`}
        description="Set monthly category limits and receive a single warning at 80% and 100%."
      />

      {activeAlerts.length > 0 && (
        <div className="space-y-2">
          {activeAlerts.map(alert => (
            <div
              key={alert.id}
              className={`flex items-center justify-between gap-3 px-4 py-3 rounded-xl border text-sm ${
                alert.threshold === 'EXCEEDED_100'
                  ? 'bg-red-50 border-red-200 text-red-900'
                  : 'bg-amber-50 border-amber-200 text-amber-900'
              }`}
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <AlertTriangle className="w-4 h-4 shrink-0" />
                <span className="tabular-nums">
                  <strong>{alert.categoryName}</strong> crossed{' '}
                  {alert.threshold === 'EXCEEDED_100' ? '100%' : '80%'} (
                  {formatInr(alert.actualAmount, true)} of {formatInr(alert.limitAmount, true)}).
                </span>
              </div>
              <button
                type="button"
                onClick={() => ackMutation.mutate(alert.id)}
                className="inline-flex items-center gap-1 text-xs font-semibold underline shrink-0 cursor-pointer"
              >
                <CheckCircle2 className="w-3.5 h-3.5" /> Dismiss
              </button>
            </div>
          ))}
        </div>
      )}

      {/* Set Budget Form */}
      <form onSubmit={handleSubmit} className="card-surface p-5 space-y-3">
        <div className="flex flex-col sm:flex-row gap-3 items-end">
          <div className="flex-1 w-full">
            <label htmlFor="budget-cat" className="block text-xs font-medium text-slate-600 mb-1">
              Category
            </label>
            <select
              id="budget-cat"
              required
              value={categoryId}
              onChange={e => setCategoryId(e.target.value)}
              className="field-input"
            >
              <option value="">Choose category…</option>
              {(categoriesQuery.data ?? []).map(c => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>
          <div className="w-full sm:w-48">
            <label htmlFor="budget-limit" className="block text-xs font-medium text-slate-600 mb-1">
              Monthly Limit (₹)
            </label>
            <input
              id="budget-limit"
              type="number"
              min="1"
              step="0.01"
              required
              value={limitAmount}
              onChange={e => setLimitAmount(e.target.value)}
              placeholder="15000"
              className="field-input tabular-nums"
            />
          </div>
          <button
            type="submit"
            disabled={upsertMutation.isPending}
            className="btn-primary w-full sm:w-auto shrink-0"
          >
            {upsertMutation.isPending ? 'Saving…' : 'Set budget'}
          </button>
        </div>
        {formError && (
          <p role="alert" className="text-xs text-red-700">
            {formError}
          </p>
        )}
      </form>

      {budgetsQuery.isError && (
        <ErrorBanner
          title="Could not load budgets"
          message={
            budgetsQuery.error instanceof ApiError
              ? budgetsQuery.error.message
              : 'Please retry loading your budgets.'
          }
          onRetry={() => budgetsQuery.refetch()}
        />
      )}

      {/* Budget Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {budgetsQuery.isLoading ? (
          [0, 1].map(i => (
            <div key={i} className="card-surface p-5 space-y-3">
              <Skeleton className="h-4 w-32" />
              <Skeleton className="h-2.5 w-full rounded-full" />
              <Skeleton className="h-3 w-44" />
            </div>
          ))
        ) : (budgetsQuery.data ?? []).length === 0 ? (
          <div className="md:col-span-2 card-surface p-10 text-center space-y-2">
            <PiggyBank className="w-7 h-7 text-slate-400 mx-auto" />
            <p className="text-sm font-medium text-slate-800">
              No budgets set for {formatPeriodLabel(period)}
            </p>
            <p className="text-xs text-slate-500">
              Pick a category above to start tracking monthly progress.
            </p>
          </div>
        ) : (
          (budgetsQuery.data ?? []).map(b => (
            <div key={b.budgetId} className="card-surface p-5">
              <BudgetBar budget={b} />
              <div className="mt-2.5 text-xs tabular-nums">
                {Number(b.remainingAmount) >= 0 ? (
                  <span className="text-slate-600">
                    {formatInr(b.remainingAmount, true)} remaining
                  </span>
                ) : (
                  <span className="text-red-700 font-medium">
                    {formatInr(Math.abs(Number(b.remainingAmount)), true)} over limit
                  </span>
                )}
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
