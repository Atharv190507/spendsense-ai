import { apiFetch } from './client';

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Category {
  id: number;
  name: string;
  color: string;
  icon: string;
  isDefault: boolean;
}

export interface Expense {
  id: number;
  categoryId: number;
  categoryName: string;
  categoryColor: string;
  categoryIcon: string;
  amount: number;
  currency: string;
  merchant: string | null;
  note: string | null;
  expenseDate: string;
  source: 'MANUAL' | 'AI_DRAFT';
  tags: string[];
  createdAt: string;
}

export interface BudgetStatus {
  budgetId: number;
  categoryId: number;
  categoryName: string;
  categoryColor: string;
  period: string;
  limitAmount: number;
  spentAmount: number;
  remainingAmount: number;
  percentUsed: number;
  status: 'OK' | 'WARN_80' | 'EXCEEDED_100';
}

export interface BudgetAlert {
  id: number;
  budgetId: number;
  categoryName: string;
  period: string;
  threshold: 'WARN_80' | 'EXCEEDED_100';
  actualAmount: number;
  limitAmount: number;
  triggeredAt: string;
  acknowledged: boolean;
}

export interface ExpenseDraft {
  amount: number;
  currency: string;
  category: string;
  date: string;
  merchant: string | null;
  note: string | null;
  valid: boolean;
  promptVersion: string;
  model: string;
}

export interface CategorySuggestion {
  category: string;
  source: 'LLM' | 'RULES_FALLBACK';
  confidence: number;
  reason: string;
}

export const financeApi = {
  listCategories: () => apiFetch<Category[]>('/api/v1/categories'),
  createCategory: (body: { name: string; color: string; icon: string }) =>
    apiFetch<Category>('/api/v1/categories', { method: 'POST', body: JSON.stringify(body) }),
  updateCategory: (id: number, body: { name: string; color: string; icon: string }) =>
    apiFetch<Category>(`/api/v1/categories/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteCategory: (id: number) => apiFetch<void>(`/api/v1/categories/${id}`, { method: 'DELETE' }),

  listExpenses: (params: Record<string, string | number | undefined>) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== '') qs.set(k, String(v));
    });
    return apiFetch<PageResponse<Expense>>(`/api/v1/expenses?${qs.toString()}`);
  },
  createExpense: (body: {
    categoryId: number;
    amount: number;
    merchant?: string;
    note?: string;
    expenseDate: string;
    source?: 'MANUAL' | 'AI_DRAFT';
    tags?: string[];
  }) => apiFetch<Expense>('/api/v1/expenses', { method: 'POST', body: JSON.stringify(body) }),
  deleteExpense: (id: number) => apiFetch<void>(`/api/v1/expenses/${id}`, { method: 'DELETE' }),

  createIncome: (body: {
    categoryId?: number;
    amount: number;
    sourceName?: string;
    note?: string;
    incomeDate: string;
  }) => apiFetch('/api/v1/income', { method: 'POST', body: JSON.stringify(body) }),

  listBudgets: (period: string) => apiFetch<BudgetStatus[]>(`/api/v1/budgets?period=${period}`),
  upsertBudget: (categoryId: number, period: string, limitAmount: number) =>
    apiFetch<BudgetStatus>(`/api/v1/budgets/${categoryId}`, {
      method: 'PUT',
      body: JSON.stringify({ period, limitAmount }),
    }),
  listAlerts: (period: string) => apiFetch<BudgetAlert[]>(`/api/v1/budgets/alerts?period=${period}`),
  acknowledgeAlert: (alertId: number) =>
    apiFetch<void>(`/api/v1/budgets/alerts/${alertId}/acknowledge`, { method: 'POST' }),

  parseExpense: (text: string) =>
    apiFetch<ExpenseDraft>('/api/v1/ai/parse-expense', { method: 'POST', body: JSON.stringify({ text }) }),
  suggestCategory: (description: string, merchant?: string) =>
    apiFetch<CategorySuggestion>('/api/v1/ai/suggest-category', {
      method: 'POST',
      body: JSON.stringify({ description, merchant }),
    }),
};
