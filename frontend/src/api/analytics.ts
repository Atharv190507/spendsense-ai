import { apiFetch } from './client';
import type { BudgetStatus } from './finance';

export interface CategorySpend {
  categoryId: number;
  categoryName: string;
  categoryColor: string;
  total: number;
  sharePct: number;
  previousMonthTotal: number;
  delta: number;
}

export interface AnomalyFlag {
  categoryId: number;
  categoryName: string;
  currentSpend: number;
  threeMonthAverage: number;
  ratio: number;
}

export interface TrendPoint {
  period: string;
  categoryName: string;
  total: number;
}

export interface MonthlySummary {
  period: string;
  totalIncome: number;
  totalExpense: number;
  netSavings: number;
  savingsRatePct: number;
  previousMonthExpense: number;
  expenseDelta: number;
  previousSavingsRatePct: number;
  topCategories: CategorySpend[];
  anomalies: AnomalyFlag[];
  budgets: BudgetStatus[];
}

export const analyticsApi = {
  monthly: (period: string) => apiFetch<MonthlySummary>(`/api/v1/analytics/monthly?period=${period}`),
  trends: (months = 6) => apiFetch<TrendPoint[]>(`/api/v1/analytics/trends?months=${months}`),
};
