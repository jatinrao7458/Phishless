import type { ReactNode } from "react";

type BadgeTone = "neutral" | "brand" | "illustrative";

const toneStyles: Record<BadgeTone, string> = {
  neutral: "border-border bg-surface-muted text-ink-secondary",
  brand: "border-brand/25 bg-brand-soft text-brand",
  illustrative: "border-suspicious-border bg-suspicious-bg text-suspicious-fg",
};

export interface BadgeProps {
  tone?: BadgeTone;
  className?: string;
  children: ReactNode;
}

export function Badge({
  tone = "neutral",
  className = "",
  children,
}: BadgeProps) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold tracking-wide ${toneStyles[tone]} ${className}`}
    >
      {children}
    </span>
  );
}
