import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { insightsApi } from '../api/insights';
import { ApiError } from '../api/client';
import { currentPeriodInKolkata } from '../lib/dates';
import { formatInr } from '../lib/formatInr';
import { InsightCard } from '../components/InsightCard';
import { PageHeader } from '../components/ui/PageHeader';
import { ErrorBanner } from '../components/ui/ErrorBanner';
import { Skeleton } from '../components/ui/Skeleton';

export function InsightsPage() {
  const qc = useQueryClient();
  const period = currentPeriodInKolkata();

  const insightQuery = useQuery({
    queryKey: ['insights', period],
    queryFn: () => insightsApi.forPeriod(period),
  });

  const regenMutation = useMutation({
    mutationFn: () => insightsApi.regenerate(period),
    onSuccess: data => {
      qc.setQueryData(['insights', period], data);
      qc.invalidateQueries({ queryKey: ['insights', 'current'] });
    },
  });

  const insight = insightQuery.data;

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <PageHeader
        title="Monthly Insights"
        description="Cached once per month for speed and cost control. Every bullet cites the computed figures below."
      />

      {insightQuery.isLoading && (
        <div className="card-surface p-6 space-y-4" aria-busy="true">
          <Skeleton className="h-6 w-60" />
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-4 w-5/6" />
          <Skeleton className="h-4 w-4/5" />
        </div>
      )}

      {insightQuery.isError && (
        <ErrorBanner
          title="Could not load monthly insight"
          message={
            insightQuery.error instanceof ApiError
              ? insightQuery.error.message
              : 'Please retry loading your monthly summary.'
          }
          onRetry={() => insightQuery.refetch()}
        />
      )}

      {regenMutation.isError && (
        <ErrorBanner
          title="Could not regenerate insight"
          message={
            regenMutation.error instanceof ApiError
              ? regenMutation.error.message
              : 'Your previously cached report is still preserved.'
          }
        />
      )}

      {insight && (
        <>
          <InsightCard
            insight={insight}
            onRegenerate={() => regenMutation.mutate()}
            regenerating={regenMutation.isPending}
          />

          <section className="card-surface p-5 sm:p-6 space-y-4">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Underlying Numbers</h2>
              <p className="text-xs text-slate-500 mt-0.5">
                Calculated deterministically from your transactions — never estimated by the model.
              </p>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-sm tabular-nums">
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80">
                <div className="text-xs text-slate-500">Income</div>
                <div className="font-bold text-emerald-700 mt-0.5">
                  {formatInr(insight.summary.totalIncome, true)}
                </div>
              </div>
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80">
                <div className="text-xs text-slate-500">Spent</div>
                <div className="font-bold text-slate-900 mt-0.5">
                  {formatInr(insight.summary.totalExpense, true)}
                </div>
              </div>
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80">
                <div className="text-xs text-slate-500">Net Savings</div>
                <div className="font-bold text-slate-900 mt-0.5">
                  {formatInr(insight.summary.netSavings, true)}
                </div>
              </div>
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/80">
                <div className="text-xs text-slate-500">Savings Rate</div>
                <div className="font-bold text-[#0E7490] mt-0.5">
                  {Number(insight.summary.savingsRatePct).toFixed(2)}%
                </div>
              </div>
            </div>

            {insight.summary.topCategories.length > 0 && (
              <div className="overflow-x-auto pt-2">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="text-left text-xs text-slate-500 border-b border-slate-200">
                      <th className="py-2 font-semibold">Category</th>
                      <th className="py-2 font-semibold text-right">Current</th>
                      <th className="py-2 font-semibold text-right">Share</th>
                      <th className="py-2 font-semibold text-right">Last Month</th>
                      <th className="py-2 font-semibold text-right">Change</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 tabular-nums">
                    {insight.summary.topCategories.map(c => (
                      <tr key={c.categoryId} className="hover:bg-slate-50/70 transition-colors">
                        <td className="py-2.5 font-medium">{c.categoryName}</td>
                        <td className="py-2.5 text-right">{formatInr(c.total, true)}</td>
                        <td className="py-2.5 text-right text-slate-600">
                          {Number(c.sharePct).toFixed(1)}%
                        </td>
                        <td className="py-2.5 text-right text-slate-500">
                          {formatInr(c.previousMonthTotal, true)}
                        </td>
                        <td
                          className={`py-2.5 text-right font-medium ${
                            Number(c.delta) > 0 ? 'text-red-700' : 'text-emerald-700'
                          }`}
                        >
                          {Number(c.delta) > 0 ? '+' : ''}
                          {formatInr(c.delta, true)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}
