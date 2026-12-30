import type { ReactNode } from 'react';

interface PageHeaderProps {
  title: string;
  description?: string;
  action?: ReactNode;
}

export function PageHeader({ title, description, action }: PageHeaderProps) {
  return (
    <div className="flex items-start sm:items-center justify-between gap-4 flex-wrap">
      <div className="min-w-0">
        <h1 className="text-[1.625rem] sm:text-[1.875rem] leading-tight font-bold tracking-[-0.025em] text-slate-900">
          {title}
        </h1>
        {description && (
          <p className="text-sm text-slate-600 mt-1 max-w-[68ch]">{description}</p>
        )}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}
