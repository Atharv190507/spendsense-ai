import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Trash2 } from 'lucide-react';
import { financeApi } from '../api/finance';
import { ApiError } from '../api/client';
import { CategoryChip } from '../components/CategoryChip';
import { PageHeader } from '../components/ui/PageHeader';
import { ErrorBanner } from '../components/ui/ErrorBanner';
import { InlineConfirm } from '../components/ui/InlineConfirm';
import { Skeleton } from '../components/ui/Skeleton';

export function CategoriesPage() {
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [color, setColor] = useState('#0E7490');
  const [error, setError] = useState('');

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: financeApi.listCategories,
  });

  const createMutation = useMutation({
    mutationFn: () => financeApi.createCategory({ name, color, icon: 'tag' }),
    onSuccess: () => {
      setName('');
      setError('');
      qc.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: err => setError(err instanceof ApiError ? err.message : 'Unable to create category.'),
  });

  const deleteMutation = useMutation({
    mutationFn: financeApi.deleteCategory,
    onSuccess: () => {
      setError('');
      qc.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: err =>
      setError(
        err instanceof ApiError
          ? err.message
          : 'This category is used by existing transactions or budgets.',
      ),
  });

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    createMutation.mutate();
  };

  return (
    <div className="max-w-3xl space-y-6">
      <PageHeader
        title="Categories"
        description="Organize your spending. Categories linked to existing transactions or budgets can't be deleted."
      />

      {error && <ErrorBanner title="Action blocked" message={error} />}

      <form onSubmit={handleSubmit} className="card-surface p-4 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center">
        <input
          type="text"
          required
          value={name}
          onChange={e => setName(e.target.value)}
          placeholder="New category name (e.g. Subscriptions)"
          aria-label="New category name"
          className="field-input flex-1"
        />
        <div className="flex items-center gap-2">
          <input
            type="color"
            aria-label="Category color"
            value={color}
            onChange={e => setColor(e.target.value)}
            className="w-11 h-10 rounded-lg border border-slate-300 bg-white p-0.5 cursor-pointer shrink-0"
          />
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="btn-primary flex-1 sm:flex-none"
          >
            <Plus className="w-4 h-4" /> Add
          </button>
        </div>
      </form>

      {categoriesQuery.isLoading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
          {[0, 1, 2, 3, 4, 5].map(i => (
            <Skeleton key={i} className="h-12 w-full rounded-xl" />
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
          {(categoriesQuery.data ?? []).map(cat => (
            <div
              key={cat.id}
              className="card-surface px-4 py-2.5 flex items-center justify-between gap-2 min-h-[3.25rem]"
            >
              <CategoryChip name={cat.name} color={cat.color} />
              <InlineConfirm
                confirmLabel="Delete"
                disabled={deleteMutation.isPending}
                onConfirm={() => deleteMutation.mutate(cat.id)}
                trigger={
                  <button
                    type="button"
                    aria-label={`Delete ${cat.name}`}
                    className="min-w-[32px] min-h-[32px] inline-flex items-center justify-center rounded-lg text-slate-400 hover:text-red-600 hover:bg-red-50 transition-colors cursor-pointer"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                }
              />
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
