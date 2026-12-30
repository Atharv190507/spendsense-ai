import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Plus,
  AlertTriangle,
  ArrowRight,
  TrendingUp,
  TrendingDown,
  Wallet,
  Sparkles,
} from 'lucide-react';
import { analyticsApi } from '../api/analytics';
import { insightsApi } from '../api/insights';
import { ApiError } from '../api/client';
import { currentPeriodInKolkata, formatPeriodLabel } from '../lib/dates';
import { formatInr } from '../lib/formatInr';
import { DonutChart } from '../components/DonutChart';
import { TrendChart } from '../components/TrendChart';
import { BudgetBar } from '../components/BudgetBar';
import { InsightCard } from '../components/InsightCard';
import { PageHeader } from '../components/ui/PageHeader';
import { DashboardSkeleton } from '../components/ui/Skeleton';
import { ErrorBanner } from '../components/ui/ErrorBanner';
import CountUp from '../components/reactbits/CountUp';
import SpotlightCard from '../components/reactbits/SpotlightCard';

export function DashboardPage() {
  const period = currentPeriodInKolkata();

  const monthlyQuery = useQuery({
    queryKey: ['analytics', 'monthly', period],
    queryFn: () => analyticsApi.monthly(period),
  });

  const trendsQuery = useQuery({
    queryKey: ['analytics', 'trends', 6],
    queryFn: () => analyticsApi.trends(6),
  });

  const insightQuery = useQuery({
    queryKey: ['insights', 'current'],
    queryFn: () => insightsApi.current(),
    retry: false,
  });

  if (monthlyQuery.isLoading) {
    return <DashboardSkeleton />;
  }

  if (monthlyQuery.isError) {
    const msg =
      monthlyQuery.error instanceof ApiError
        ? monthlyQuery.error.message
        : 'Could not reach the server to load your monthly summary.';
    return (
      <div className="space-y-6">
        <PageHeader title={formatPeriodLabel(period)} description="Monthly financial overview" />
        <ErrorBanner
          title="Unable to load dashboard"
          message={msg}
          onRetry={() => {
            monthlyQuery.refetch();
            trendsQuery.refetch();
            insightQuery.refetch();
          }}
        />
      </div>
    );
  }

  const summary = monthlyQuery.data;
  const alerts = (summary?.budgets ?? []).filter(b => b.status !== 'OK');
  const hasExceeded = alerts.some(a => a.status === 'EXCEEDED_100');
  const isEmpty = summary && summary.totalIncome === 0 && summary.totalExpense === 0;
  const spentUp = Number(summary?.expenseDelta ?? 0) > 0;

  return (
    <div className="space-y-6">
      <PageHeader
        title={formatPeriodLabel(period)}
        description="Every total is calculated directly from your logged INR transactions."
        action={
          <Link to="/expenses/new" className="btn-primary">
            <Plus className="w-4 h-4" />
            Add expense
          </Link>
        }
      />

      {/* Budget Alert Banner */}
      {alerts.length > 0 && (
        <div
          role="status"
          className={`flex items-start sm:items-center gap-3 px-4 py-3 rounded-xl border text-sm ${
            hasExceeded
              ? 'bg-red-50 border-red-200 text-red-900'
              : 'bg-amber-50 border-amber-200 text-amber-900'
          }`}
        >
          <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5 sm:mt-0" />
          <div className="flex-1 min-w-0">
            <span className="font-semibold">
              {alerts.length} budget{alerts.length > 1 ? 's' : ''} need attention:
            </span>{' '}
            {alerts.map(a => `${a.categoryName} (${Number(a.percentUsed).toFixed(0)}%)`).join(', ')}.
          </div>
          <Link to="/budgets" className="font-semibold underline shrink-0 text-xs sm:text-sm">
            View budgets
          </Link>
        </div>
      )}

      {/* First-run Empty State */}
      {isEmpty && (
        <section className="card-surface border-dashed border-cyan-300 p-6 sm:p-8 text-center space-y-5">
          <div className="w-11 h-11 rounded-xl bg-[#ECFEFF] text-[#0E7490] border border-cyan-200 flex items-center justify-center mx-auto">
            <Sparkles className="w-5 h-5" />
          </div>
          <div className="space-y-1.5">
            <h2 className="text-xl font-bold text-slate-900">Ready for your first entry</h2>
            <p className="text-sm text-slate-600 max-w-md mx-auto">
              Type something like <em>“₹850 dinner yesterday”</em> and review the draft before saving, or use the manual form.
            </p>
          </div>
          <ol className="grid sm:grid-cols-3 gap-3 max-w-2xl mx-auto text-left text-xs">
            <li className="p-3.5 rounded-xl bg-slate-50 border border-slate-200">
              <div className="font-semibold text-[#0E7490] mb-1">Log an expense</div>
              <p className="text-slate-600">Natural language or quick manual entry.</p>
            </li>
            <li className="p-3.5 rounded-xl bg-slate-50 border border-slate-200">
              <div className="font-semibold text-[#0E7490] mb-1">Set a budget</div>
              <p className="text-slate-600">One clear warning at 80% and 100%.</p>
            </li>
            <li className="p-3.5 rounded-xl bg-slate-50 border border-slate-200">
              <div className="font-semibold text-[#0E7490] mb-1">Ask your data</div>
              <p className="text-slate-600">Answers backed strictly by your numbers.</p>
            </li>
          </ol>
          <Link to="/expenses/new" className="btn-primary px-5">
            Add your first expense
            <ArrowRight className="w-4 h-4" />
          </Link>
        </section>
      )}

      {/* KPI Cards — calm hairline elevation + restrained Spotlight hover */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <SpotlightCard theme="light" spotlightColor="#15803d" intensity={0.09} borderGlow={0.35} className="card-surface">
          <div className="p-5">
            <div className="flex items-center justify-between text-xs font-medium text-slate-600">
              <span>Income</span>
              <span className="w-7 h-7 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center">
                <TrendingUp className="w-3.5 h-3.5" />
              </span>
            </div>
            <div className="text-[1.75rem] leading-tight font-bold text-slate-900 mt-3 tabular-nums tracking-[-0.02em]">
              ₹<CountUp to={Number(summary?.totalIncome ?? 0)} separator="," duration={0.65} />
            </div>
            <div className="text-xs text-emerald-700 font-medium mt-1.5">Logged this month</div>
          </div>
        </SpotlightCard>

        <SpotlightCard theme="light" spotlightColor="#dc2626" intensity={0.09} borderGlow={0.35} className="card-surface">
          <div className="p-5">
            <div className="flex items-center justify-between text-xs font-medium text-slate-600">
              <span>Spent</span>
              <span className="w-7 h-7 rounded-lg bg-red-50 text-red-600 flex items-center justify-center">
                <TrendingDown className="w-3.5 h-3.5" />
              </span>
            </div>
            <div className="text-[1.75rem] leading-tight font-bold text-slate-900 mt-3 tabular-nums tracking-[-0.02em]">
              ₹<CountUp to={Number(summary?.totalExpense ?? 0)} separator="," duration={0.65} />
            </div>
            <div className="text-xs mt-1.5 tabular-nums">
              {summary && summary.previousMonthExpense > 0 ? (
                <span className={spentUp ? 'text-red-700 font-medium' : 'text-emerald-700 font-medium'}>
                  {spentUp ? 'Up ' : 'Down '}
                  {formatInr(Math.abs(Number(summary.expenseDelta)), true)} vs last month
                </span>
              ) : (
                <span className="text-slate-500">No prior month baseline</span>
              )}
            </div>
          </div>
        </SpotlightCard>

        <SpotlightCard theme="light" spotlightColor="#0e7490" intensity={0.1} borderGlow={0.4} className="card-surface">
          <div className="p-5">
            <div className="flex items-center justify-between text-xs font-medium text-slate-600">
              <span>Savings Rate</span>
              <span className="w-7 h-7 rounded-lg bg-[#ECFEFF] text-[#0E7490] flex items-center justify-center">
                <Wallet className="w-3.5 h-3.5" />
              </span>
            </div>
            <div className="text-[1.75rem] leading-tight font-bold text-[#0E7490] mt-3 tabular-nums tracking-[-0.02em]">
              <CountUp to={Number(summary?.savingsRatePct ?? 0)} decimals={1} duration={0.65} suffix="%" />
            </div>
            <div className="text-xs text-slate-600 mt-1.5 tabular-nums">
              Net {formatInr(summary?.netSavings ?? 0, true)}
            </div>
          </div>
        </SpotlightCard>
      </div>

      {/* Anomaly Alerts */}
      {summary && summary.anomalies.length > 0 && (
        <div className="rounded-xl border border-amber-200 bg-amber-50/70 px-4 py-3 flex items-start sm:items-center gap-3 flex-wrap text-sm">
          <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-amber-900 bg-amber-100 border border-amber-200 px-2 py-0.5 rounded-full">
            <AlertTriangle className="w-3 h-3" />
            Spending spike
          </span>
          <div className="flex flex-wrap gap-x-4 gap-y-1 text-slate-800 tabular-nums">
            {summary.anomalies.map(a => (
              <span key={a.categoryId}>
                <strong>{a.categoryName}</strong> is {Number(a.ratio).toFixed(2)}× its 3-month average (
                {formatInr(a.currentSpend, true)} vs {formatInr(a.threeMonthAverage, true)})
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Charts + Budgets */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <section className="lg:col-span-2 card-surface p-5 sm:p-6">
          <DonutChart data={summary?.topCategories ?? []} />
        </section>

        <section className="card-surface p-5 sm:p-6 flex flex-col">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-semibold text-slate-900">Top Budgets</h2>
            <Link to="/budgets" className="text-xs font-semibold text-[#0E7490] hover:underline">
              Manage
            </Link>
          </div>
          {(summary?.budgets ?? []).length === 0 ? (
            <div className="flex-1 flex flex-col items-center justify-center text-center text-sm text-slate-500 rounded-xl bg-slate-50/70 border border-dashed border-slate-200 p-5">
              <p className="font-medium text-slate-700">No budgets yet</p>
              <p className="text-xs text-slate-500 mt-0.5">Set a monthly limit to track pace.</p>
              <Link to="/budgets" className="mt-3 text-xs font-semibold text-[#0E7490] hover:underline">
                Set a category limit
              </Link>
            </div>
          ) : (
            <div className="space-y-4">
              {summary!.budgets.slice(0, 3).map(b => (
                <BudgetBar key={b.budgetId} budget={b} />
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Trends + AI Insight Teaser */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <section className="card-surface p-5 sm:p-6">
          <TrendChart data={trendsQuery.data ?? []} />
        </section>

        <div className="space-y-2.5">
          {insightQuery.data ? (
            <>
              <InsightCard insight={insightQuery.data} compact />
              <div className="text-right">
                <Link
                  to="/insights"
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[#0E7490] hover:underline"
                >
                  Read full report & underlying numbers
                  <ArrowRight className="w-3.5 h-3.5" />
                </Link>
              </div>
            </>
          ) : insightQuery.isLoading ? (
            <div className="card-surface p-6 space-y-3 animate-pulse">
              <div className="h-5 w-48 bg-slate-200 rounded" />
              <div className="h-4 w-full bg-slate-200/80 rounded" />
              <div className="h-4 w-5/6 bg-slate-200/80 rounded" />
            </div>
          ) : (
            <div className="card-surface p-6 text-sm text-slate-600 flex flex-col justify-center h-full">
              <div className="font-semibold text-slate-900 mb-1">Monthly AI Insight</div>
              <p className="text-xs text-slate-500">
                Log transactions and your monthly summary narrative will be generated from your real aggregates.
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
