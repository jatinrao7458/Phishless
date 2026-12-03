import type { ReactNode } from "react";
import { Card, CardContent } from "./Card";
import { SafeIcon } from "./Icons";

export interface EmptyStateProps {
  title: string;
  description: string;
  action?: ReactNode;
}

export function EmptyState({ title, description, action }: EmptyStateProps) {
  return (
    <Card elevated={false}>
      <CardContent className="py-6 text-center">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-soft text-brand">
          <SafeIcon className="h-6 w-6" />
        </div>
        <div className="mx-auto max-w-md space-y-1.5">
          <h3 className="text-lg font-bold text-ink">{title}</h3>
          <p className="text-base leading-relaxed text-ink-secondary">
            {description}
          </p>
        </div>
        {action && <div className="pt-2 flex justify-center">{action}</div>}
      </CardContent>
    </Card>
  );
}
