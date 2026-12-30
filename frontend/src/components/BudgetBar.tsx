import { AlertTriangle } from 'lucide-react';
import { formatInr } from '../lib/formatInr';
import type { BudgetStatus } from '../api/finance';

export function BudgetBar({ budget }: { budget: BudgetStatus }) {
  const pct = Math.min(100, Math.max(0, Number(budget.percentUsed)));
  const isOver = budget.status === 'EXCEEDED_100';
  const isWarn = budget.status === 'WARN_80';

  const barColor = isOver
    ? 'bg-red-600'
    : isWarn
      ? 'bg-amber-500'
      : 'bg-[#0E7490]';

  return (
    <div className="space-y-1.5">
      <div className="flex items-center justify-between gap-2 text-sm">
        <div className="flex items-center gap-2 font-medium text-slate-900 min-w-0">
          <span
            className="w-2.5 h-2.5 rounded-full shrink-0"
            style={{ backgroundColor: budget.categoryColor || '#0E7490' }}
          />
          <span className="truncate">{budget.categoryName}</span>
          {budget.status !== 'OK' && (
            <span
              className={`inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-full font-semibold shrink-0 ${
                isOver
                  ? 'bg-red-50 text-red-700 border border-red-200/80'
                  : 'bg-amber-50 text-amber-800 border border-amber-200/80'
              }`}
            >
              <AlertTriangle className="w-3 h-3" />
              {isOver ? 'Over limit' : 'Near limit'}
            </span>
          )}
        </div>
        <span
          className={`tabular-nums text-xs font-semibold shrink-0 ${
            isOver ? 'text-red-700' : isWarn ? 'text-amber-800' : 'text-slate-700'
          }`}
        >
          {Number(budget.percentUsed).toFixed(0)}%
        </span>
      </div>
      <div
        className="w-full h-2 bg-slate-100 rounded-full overflow-hidden"
        role="progressbar"
        aria-valuenow={Math.round(Number(budget.percentUsed))}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label={`${budget.categoryName} budget used`}
      >
        <div
          className={`h-full rounded-full transition-all duration-300 ease-out ${barColor}`}
          style={{ width: `${pct}%` }}
        />
      </div>
      <div className="flex justify-between text-[11px] text-slate-500 tabular-nums">
        <span>{formatInr(budget.spentAmount, true)} spent</span>
        <span>{formatInr(budget.limitAmount, true)} limit</span>
      </div>
    </div>
  );
}
