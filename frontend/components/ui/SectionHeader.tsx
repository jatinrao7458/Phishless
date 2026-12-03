import type { ReactNode } from "react";
import { Badge } from "./Badge";

export interface SectionHeaderProps {
  title: string;
  subtitle?: string;
  badge?: string;
  action?: ReactNode;
  headingId?: string;
}

export function SectionHeader({
  title,
  subtitle,
  badge,
  action,
  headingId,
}: SectionHeaderProps) {
  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
      <div className="max-w-3xl space-y-1.5">
        {badge && <Badge tone="brand">{badge}</Badge>}
        <h2
          id={headingId}
          className="text-2xl font-bold tracking-tight text-ink sm:text-3xl"
        >
          {title}
        </h2>
        {subtitle && (
          <p className="text-base leading-relaxed text-ink-secondary">
            {subtitle}
          </p>
        )}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}
