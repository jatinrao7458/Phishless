import type { ReactNode } from "react";
import { Card, CardContent } from "./Card";
import { ScamIcon } from "./Icons";

export interface ErrorStateProps {
  title: string;
  description: string;
  action?: ReactNode;
}

export function ErrorState({ title, description, action }: ErrorStateProps) {
  return (
    <Card elevated={false} className="border-scam-border bg-scam-bg/45">
      <CardContent>
        <div className="flex items-start gap-3">
          <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-scam-bg text-scam-fg border border-scam-border">
            <ScamIcon className="h-5 w-5" />
          </span>
          <div className="space-y-1">
            <h3 className="text-lg font-bold text-ink">{title}</h3>
            <p className="text-base leading-relaxed text-ink-secondary">
              {description}
            </p>
          </div>
        </div>
        {action && <div>{action}</div>}
      </CardContent>
    </Card>
  );
}
