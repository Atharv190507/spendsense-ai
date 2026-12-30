import { useState } from 'react';
import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from 'recharts';
import { Table2, PieChart as PieIcon } from 'lucide-react';
import type { CategorySpend } from '../api/analytics';
import { formatInr } from '../lib/formatInr';

export function DonutChart({ data }: { data: CategorySpend[] }) {
  const [tableView, setTableView] = useState(false);

  if (data.length === 0) {
    return (
      <div className="h-56 flex flex-col items-center justify-center text-center text-sm text-slate-500 rounded-xl bg-slate-50/70 border border-dashed border-slate-200 px-4">
        <PieIcon className="w-6 h-6 text-slate-400 mb-2" />
        <p className="font-medium text-slate-700">No spending breakdown yet</p>
        <p className="text-xs text-slate-500 mt-0.5">Log an expense to see where your money goes.</p>
      </div>
    );
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-3">
        <h2 className="text-base font-semibold text-slate-900">Where it went</h2>
        <button
          type="button"
          onClick={() => setTableView(v => !v)}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-[#0E7490] px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white hover:border-cyan-300 transition-colors cursor-pointer"
        >
          {tableView ? <PieIcon className="w-3.5 h-3.5" /> : <Table2 className="w-3.5 h-3.5" />}
          {tableView ? 'Chart view' : 'Table view'}
        </button>
      </div>

      {tableView ? (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="text-left text-xs text-slate-500 border-b border-slate-200">
                <th className="py-2 font-semibold">Category</th>
                <th className="py-2 font-semibold text-right">Spent</th>
                <th className="py-2 font-semibold text-right">Share</th>
                <th className="py-2 font-semibold text-right">vs Last Month</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 tabular-nums">
              {data.map(item => (
                <tr key={item.categoryId} className="hover:bg-slate-50/70 transition-colors">
                  <td className="py-2.5 font-medium flex items-center gap-2">
                    <span
                      className="w-2.5 h-2.5 rounded-full shrink-0"
                      style={{ backgroundColor: item.categoryColor }}
                    />
                    {item.categoryName}
                  </td>
                  <td className="py-2.5 text-right font-medium text-slate-900">
                    {formatInr(item.total, true)}
                  </td>
                  <td className="py-2.5 text-right text-slate-600">
                    {Number(item.sharePct).toFixed(1)}%
                  </td>
                  <td
                    className={`py-2.5 text-right font-medium ${
                      Number(item.delta) > 0 ? 'text-red-700' : 'text-emerald-700'
                    }`}
                  >
                    {Number(item.delta) > 0 ? '+' : ''}
                    {formatInr(item.delta, true)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 items-center">
          <div className="h-56">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={data}
                  dataKey="total"
                  nameKey="categoryName"
                  innerRadius={58}
                  outerRadius={88}
                  paddingAngle={2}
                  strokeWidth={2}
                  stroke="#ffffff"
                >
                  {data.map(entry => (
                    <Cell key={entry.categoryId} fill={entry.categoryColor || '#0E7490'} />
                  ))}
                </Pie>
                <Tooltip
                  formatter={(value: number) => formatInr(value, true)}
                  contentStyle={{
                    borderRadius: '10px',
                    borderColor: '#E2E8F0',
                    boxShadow: '0 8px 20px -6px rgba(15, 23, 42, 0.14)',
                    fontSize: '12px',
                    fontVariantNumeric: 'tabular-nums',
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <ul className="space-y-2.5">
            {data.slice(0, 6).map(item => (
              <li
                key={item.categoryId}
                className="flex items-center justify-between gap-2 text-sm py-0.5"
              >
                <span className="flex items-center gap-2 min-w-0">
                  <span
                    className="w-2.5 h-2.5 rounded-full shrink-0"
                    style={{ backgroundColor: item.categoryColor }}
                  />
                  <span className="truncate text-slate-700 font-medium">{item.categoryName}</span>
                </span>
                <span className="tabular-nums text-xs font-semibold text-slate-900 shrink-0">
                  {Number(item.sharePct).toFixed(0)}%
                  <span className="text-slate-400 font-normal mx-1">·</span>
                  {formatInr(item.total, true)}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
