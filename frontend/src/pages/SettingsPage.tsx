import { useState } from 'react';
import { Download, FileSpreadsheet, ShieldCheck, Cpu } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { financeApi } from '../api/finance';
import { PageHeader } from '../components/ui/PageHeader';
import { ErrorBanner } from '../components/ui/ErrorBanner';

export function SettingsPage() {
  const { user } = useAuth();
  const [exporting, setExporting] = useState<'json' | 'csv' | null>(null);
  const [exportError, setExportError] = useState('');

  const downloadBlob = (content: string, mime: string, filename: string) => {
    const blob = new Blob([content], { type: mime });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleExport = async (format: 'json' | 'csv') => {
    setExportError('');
    setExporting(format);
    try {
      const data = await financeApi.listExpenses({ page: 0, size: 100 });
      if (format === 'json') {
        downloadBlob(
          JSON.stringify(data.items, null, 2),
          'application/json',
          'spendsense-expenses.json',
        );
      } else {
        const escape = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
        const header = 'date,category,merchant,amount,currency,source,note';
        const rows = data.items.map(tx =>
          [
            tx.expenseDate,
            escape(tx.categoryName),
            escape(tx.merchant),
            tx.amount,
            tx.currency,
            tx.source,
            escape(tx.note),
          ].join(','),
        );
        downloadBlob([header, ...rows].join('\n'), 'text/csv;charset=utf-8', 'spendsense-expenses.csv');
      }
    } catch {
      setExportError('Could not export expenses right now. Please try again.');
    } finally {
      setExporting(null);
    }
  };

  return (
    <div className="max-w-2xl space-y-6">
      <PageHeader
        title="Settings"
        description="Account details, privacy guarantees, and data export."
      />

      <section className="card-surface p-6 space-y-3 text-sm">
        <h2 className="font-semibold text-slate-900">Account</h2>
        <dl className="divide-y divide-slate-100">
          <div className="flex justify-between gap-4 py-2.5">
            <dt className="text-slate-500">Name</dt>
            <dd className="font-medium text-slate-900">{user?.name}</dd>
          </div>
          <div className="flex justify-between gap-4 py-2.5">
            <dt className="text-slate-500">Email</dt>
            <dd className="font-medium text-slate-900 break-all text-right">{user?.email}</dd>
          </div>
          <div className="flex justify-between gap-4 py-2.5">
            <dt className="text-slate-500">Currency & Timezone</dt>
            <dd className="font-medium text-slate-900">INR (₹) · Asia/Kolkata</dd>
          </div>
        </dl>
      </section>

      <section className="card-surface p-6 space-y-3 text-sm">
        <div className="flex items-center gap-2 font-semibold text-slate-900">
          <Cpu className="w-4 h-4 text-[#0E7490]" />
          <h2>AI Provider & Grounding</h2>
        </div>
        <p className="text-slate-600 leading-relaxed max-w-[65ch]">
          SpendSense AI switches between OpenAI (<code className="text-xs bg-slate-100 px-1.5 py-0.5 rounded">gpt-4o-mini</code>)
          and local Ollama (<code className="text-xs bg-slate-100 px-1.5 py-0.5 rounded">llama3.1:8b</code>) solely through
          server configuration — no code changes required.
        </p>
        <div className="flex items-center gap-2 text-xs text-emerald-800 bg-emerald-50 border border-emerald-200 rounded-xl px-3.5 py-2.5">
          <ShieldCheck className="w-4 h-4 shrink-0" />
          <span>Access tokens remain strictly in memory; refresh tokens rotate via HttpOnly cookies.</span>
        </div>
      </section>

      <section className="card-surface p-6 space-y-4">
        <div>
          <h2 className="font-semibold text-slate-900 text-sm">Data Export</h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Download up to your 100 most recent expenses for spreadsheets or backups.
          </p>
        </div>
        {exportError && <ErrorBanner message={exportError} />}
        <div className="flex flex-wrap gap-2.5">
          <button
            type="button"
            disabled={exporting !== null}
            onClick={() => handleExport('csv')}
            className="btn-secondary"
          >
            <FileSpreadsheet className="w-4 h-4 text-emerald-700" />
            {exporting === 'csv' ? 'Exporting…' : 'Export CSV'}
          </button>
          <button
            type="button"
            disabled={exporting !== null}
            onClick={() => handleExport('json')}
            className="btn-secondary"
          >
            <Download className="w-4 h-4 text-[#0E7490]" />
            {exporting === 'json' ? 'Exporting…' : 'Export JSON'}
          </button>
        </div>
      </section>
    </div>
  );
}
