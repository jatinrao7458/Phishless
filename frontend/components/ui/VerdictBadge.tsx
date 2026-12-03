"use client";

import { useLanguage } from "@/lib/i18n";
import type { Verdict } from "@/types";
import { SafeIcon, ScamIcon, SuspiciousIcon } from "./Icons";

const verdictStyles: Record<Verdict, string> = {
  safe: "border-safe-border bg-safe-bg text-safe-fg",
  suspicious: "border-suspicious-border bg-suspicious-bg text-suspicious-fg",
  scam: "border-scam-border bg-scam-bg text-scam-fg",
};

export interface VerdictBadgeProps {
  verdict: Verdict;
  className?: string;
}

/**
 * Verdict badge strictly uses only: safe, suspicious, scam (green/amber/red)
 * and always pairs colour with an icon and a localized label.
 */
export function VerdictBadge({ verdict, className = "" }: VerdictBadgeProps) {
  const { t } = useLanguage();
  const label = t.verdicts[verdict].label;

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-3.5 py-1 text-sm font-semibold ${verdictStyles[verdict]} ${className}`}
    >
      {verdict === "safe" && <SafeIcon className="h-4 w-4 shrink-0" />}
      {verdict === "suspicious" && (
        <SuspiciousIcon className="h-4 w-4 shrink-0" />
      )}
      {verdict === "scam" && <ScamIcon className="h-4 w-4 shrink-0" />}
      <span>{label}</span>
    </span>
  );
}
