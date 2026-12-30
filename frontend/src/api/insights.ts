import { apiFetch } from './client';
import type { MonthlySummary } from './analytics';

export interface InsightResponse {
  period: string;
  content: string;
  promptVersion: string;
  model: string;
  generatedAt: string;
  cached: boolean;
  fallback: boolean;
  summary: MonthlySummary;
}

export const insightsApi = {
  current: () => apiFetch<InsightResponse>('/api/v1/insights/current'),
  forPeriod: (period: string) => apiFetch<InsightResponse>(`/api/v1/insights/${period}`),
  regenerate: (period: string) =>
    apiFetch<InsightResponse>(`/api/v1/insights/regenerate?period=${period}`, { method: 'POST' }),
};
