"use client";

import { useState } from "react";
import { useLanguage } from "@/lib/i18n";
import type { LanguageCode, ScamEvent } from "@/types";
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
  SafeIcon,
  VerdictBadge,
} from "@/components/ui";

export interface GuardianEventCardProps {
  event: ScamEvent;
  memberName: string;
  referenceNow: number;
  onMarkSafe: (eventId: string) => Promise<void>;
}

function formatRelativeTime(
  iso: string,
  language: LanguageCode,
  referenceNow: number
): string {
  const diffMs = referenceNow - new Date(iso).getTime();
  const diffMins = Math.max(1, Math.floor(diffMs / 60000));
  const diffHours = Math.floor(diffMins / 60);
  const diffDays = Math.floor(diffHours / 24);

  if (language === "hi") {
    if (diffMins < 60) return `${diffMins} मिनट पहले`;
    if (diffHours < 24) return `${diffHours} घंटे पहले`;
    if (diffDays === 1) return "कल";
    return `${diffDays} दिन पहले`;
  }

  if (diffMins < 60) {
    return diffMins === 1 ? "1 min ago" : `${diffMins} mins ago`;
  }
  if (diffHours < 24) {
    return diffHours === 1 ? "1 hour ago" : `${diffHours} hours ago`;
  }
  if (diffDays === 1) return "Yesterday";
  return `${diffDays} days ago`;
}

export function GuardianEventCard({
  event,
  memberName,
  referenceNow,
  onMarkSafe,
}: GuardianEventCardProps) {
  const { language, t } = useLanguage();
  const [adviceOpen, setAdviceOpen] = useState(false);
  const [marking, setMarking] = useState(false);

  const gd = t.guardianDashboard;
  const confidencePct = Math.round(event.confidence * 100);
  const confidenceText =
    event.confidence >= 0.85 ? gd.confidence.veryLikely : gd.confidence.likely;
  const explanation =
    language === "hi" ? event.explanation_hi : event.explanation_en;
  const relativeTime = formatRelativeTime(
    event.created_at,
    language,
    referenceNow
  );
  const advicePanelId = `advice-${event.id}`;

  async function handleMarkSafeClick() {
    setMarking(true);
    try {
      await onMarkSafe(event.id);
    } finally {
      setMarking(false);
    }
  }

  return (
    <Card className="flex flex-col justify-between">
      <div>
        <CardHeader className="border-b border-border pb-4 space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
              <Badge tone="neutral">{t.eventCard.kindLabels[event.kind]}</Badge>
            </div>
            <VerdictBadge verdict={event.verdict} />
          </div>

          <div className="space-y-1 pt-1">
            <p className="text-sm font-bold text-brand">{memberName}</p>
            <CardTitle>{event.scam_type}</CardTitle>
            <CardDescription className="text-sm">
              {t.eventCard.senderLabel}:{" "}
              <span className="font-mono text-xs font-semibold text-ink">
                {event.sender_hash}
              </span>
              {" · "}
              <time dateTime={event.created_at}>{relativeTime}</time>
            </CardDescription>
          </div>
        </CardHeader>

        <CardContent className="pt-4 space-y-4">
          <p className="text-sm font-semibold text-ink-secondary">
            {t.eventCard.confidenceLabel}:{" "}
            <span className="font-bold text-ink">
              {confidenceText} ({confidencePct}%)
            </span>
          </p>

          {event.red_flags.length > 0 && (
            <div>
              <p className="mb-1.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
                {t.eventCard.redFlagsLabel}
              </p>
              <div className="flex flex-wrap gap-2">
                {event.red_flags.map((flag) => (
                  <Badge key={flag} tone="neutral">
                    {flag}
                  </Badge>
                ))}
              </div>
            </div>
          )}

          <div className="rounded-xl border border-border bg-surface-muted/70 p-3.5">
            <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
              {t.eventCard.explanationLabel}
            </p>
            <p className="mt-1 text-base leading-relaxed text-ink">
              {explanation}
            </p>
          </div>

          {adviceOpen && (
            <div
              id={advicePanelId}
              className="rounded-xl border border-brand/25 bg-brand-soft/60 p-4 space-y-3"
            >
              <p className="text-sm font-bold text-brand">
                {gd.actions.adviceHeading}
              </p>
              <ol className="list-decimal space-y-1.5 pl-5 text-sm leading-relaxed text-ink">
                {gd.actions.adviceSteps.map((step) => (
                  <li key={step}>{step}</li>
                ))}
              </ol>
              <div className="flex flex-wrap items-center gap-3 border-t border-brand/20 pt-2.5 text-sm">
                <a
                  href="https://cybercrime.gov.in"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="font-bold text-brand underline underline-offset-4 hover:text-brand-hover"
                >
                  {gd.actions.reportLabel}
                </a>
                <span className="font-semibold text-ink">
                  · {gd.actions.helplineLabel}
                </span>
              </div>
            </div>
          )}
        </CardContent>
      </div>

      <CardFooter className="justify-between">
        <Button
          variant="primary"
          size="sm"
          onClick={() => setAdviceOpen((prev) => !prev)}
          aria-expanded={adviceOpen}
          aria-controls={advicePanelId}
        >
          {adviceOpen ? gd.actions.hideAdvice : gd.actions.whatToDoNext}
        </Button>

        <Button
          variant="outline"
          size="sm"
          disabled={marking}
          onClick={handleMarkSafeClick}
        >
          <SafeIcon className="h-4 w-4 text-safe-fg" />
          <span>{marking ? gd.actions.markingSafe : gd.actions.markAsSafe}</span>
        </Button>
      </CardFooter>
    </Card>
  );
}
