import { Sparkles, Database, RefreshCw } from 'lucide-react';
import type { InsightResponse } from '../api/insights';
import { formatPeriodLabel } from '../lib/dates';
import SpotlightCard from './reactbits/SpotlightCard';
import { InlineConfirm } from './ui/InlineConfirm';

interface InsightCardProps {
  insight: InsightResponse;
  onRegenerate?: () => void;
  regenerating?: boolean;
  compact?: boolean;
}

export function InsightCard({
  insight,
  onRegenerate,
  regenerating,
  compact = false,
}: InsightCardProps) {
  const lines = insight.content
    .split('\n')
    .map(l => l.trim().replace(/^[-•*]\s*/, ''))
    .filter(Boolean);

  return (
    <SpotlightCard
      theme="light"
      spotlightColor="#0e7490"
      intensity={0.1}
      borderGlow={0.4}
      className="card-surface"
    >
      <div className="p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3 flex-wrap">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-lg bg-[#ECFEFF] text-[#0E7490] border border-cyan-200/70 flex items-center justify-center shrink-0">
              <Sparkles className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <h3 className="font-semibold text-slate-900 text-[15px] leading-snug">
                Monthly Insight · {formatPeriodLabel(insight.period)}
              </h3>
              <p className="text-xs text-slate-500 mt-0.5">
                {insight.cached ? 'Cached report' : 'Freshly generated'}
                {insight.fallback ? ' · Offline template fallback' : ''}
              </p>
            </div>
          </div>

          {onRegenerate && (
            <InlineConfirm
              tone="primary"
              prompt="Uses 1 AI call"
              confirmLabel="Regenerate"
              disabled={regenerating}
              onConfirm={onRegenerate}
              trigger={
                <button
                  type="button"
                  disabled={regenerating}
                  className="btn-secondary min-h-[2rem] px-3 text-xs"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${regenerating ? 'animate-spin' : ''}`} />
                  {regenerating ? 'Regenerating…' : 'Regenerate'}
                </button>
              }
            />
          )}
        </div>

        <ul className="space-y-2.5 text-sm text-slate-700 leading-relaxed max-w-[70ch]">
          {(compact ? lines.slice(0, 3) : lines).map((line, i) => (
            <li key={i} className="flex items-start gap-2.5">
              <span
                aria-hidden="true"
                className="w-1.5 h-1.5 rounded-full bg-[#0E7490] mt-2 shrink-0"
              />
              <span>{line.replace(/\*\*/g, '')}</span>
            </li>
          ))}
        </ul>

        <div className="pt-3 border-t border-slate-100 flex items-center justify-between gap-2 flex-wrap text-[11px] text-slate-500">
          <span className="inline-flex items-center gap-1.5">
            <Database className="w-3 h-3 text-[#0E7490]" />
            Grounded in computed totals · private notes excluded
          </span>
          <span className="font-mono text-slate-500">
            {insight.promptVersion} · {insight.model}
          </span>
        </div>
      </div>
    </SpotlightCard>
  );
}
