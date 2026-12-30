import { useState } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { Table2, BarChart3 } from 'lucide-react';
import type { TrendPoint } from '../api/analytics';
import { formatInr } from '../lib/formatInr';

export function TrendChart({ data }: { data: TrendPoint[] }) {
  const [tableView, setTableView] = useState(false);

  const byMonth = new Map<string, number>();
  for (const pt of data) {
    byMonth.set(pt.period, (byMonth.get(pt.period) ?? 0) + Number(pt.total));
  }
  const series = Array.from(byMonth.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([period, total]) => ({ period, total }));

  if (series.length === 0) {
    return (
      <div className="h-52 flex flex-col items-center justify-center text-center text-sm text-slate-500 rounded-xl bg-slate-50/70 border border-dashed border-slate-200 px-4">
        <BarChart3 className="w-6 h-6 text-slate-400 mb-2" />
        <p className="font-medium text-slate-700">No trend history yet</p>
        <p className="text-xs text-slate-500 mt-0.5">
          Log expenses across months to compare spending over time.
        </p>
      </div>
    );
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-3">
        <h2 className="text-base font-semibold text-slate-900">6-Month Spending Trend</h2>
        <button
          type="button"
          onClick={() => setTableView(v => !v)}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-[#0E7490] px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white hover:border-cyan-300 transition-colors cursor-pointer"
        >
          {tableView ? <BarChart3 className="w-3.5 h-3.5" /> : <Table2 className="w-3.5 h-3.5" />}
          {tableView ? 'Chart view' : 'Table view'}
        </button>
      </div>

      {tableView ? (
        <table className="w-full text-sm">
          <thead>
            <tr className="text-left text-xs text-slate-500 border-b border-slate-200">
              <th className="py-2 font-semibold">Month</th>
              <th className="py-2 font-semibold text-right">Total Spend</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 tabular-nums">
            {series.map(s => (
              <tr key={s.period} className="hover:bg-slate-50/70 transition-colors">
                <td className="py-2.5 font-medium">{s.period}</td>
                <td className="py-2.5 text-right font-medium text-slate-900">
                  {formatInr(s.total, true)}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <div className="h-52">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={series} margin={{ top: 4, right: 4, left: 0, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
              <XAxis
                dataKey="period"
                tick={{ fontSize: 11, fill: '#64748B' }}
                axisLine={false}
                tickLine={false}
              />
              <YAxis
                tickFormatter={v => `₹${v >= 1000 ? `${Math.round(v / 1000)}k` : v}`}
                tick={{ fontSize: 11, fill: '#64748B' }}
                axisLine={false}
                tickLine={false}
                width={52}
              />
              <Tooltip
                cursor={{ fill: 'rgba(14, 116, 144, 0.06)' }}
                formatter={(value: number) => formatInr(value, true)}
                contentStyle={{
                  borderRadius: '10px',
                  borderColor: '#E2E8F0',
                  boxShadow: '0 8px 20px -6px rgba(15, 23, 42, 0.14)',
                  fontSize: '12px',
                  fontVariantNumeric: 'tabular-nums',
                }}
              />
              <Bar dataKey="total" fill="#0E7490" radius={[8, 8, 0, 0]} maxBarSize={42} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
