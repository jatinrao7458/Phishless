"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { getCallsPageData } from "@/lib/data";
import { useLanguage } from "@/lib/i18n";
import type {
  CallSummary,
  LanguageCode,
  MemberCodeWordStatus,
  Profile,
} from "@/types";
import { DashboardShell, DashboardSidebar } from "@/components/layout";
import {
  ArrowRightIcon,
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  EmptyState,
  ErrorState,
  InfoIcon,
  LoadingSkeleton,
  LockIcon,
  SafeIcon,
  SectionHeader,
  SuspiciousIcon,
  VerdictBadge,
} from "@/components/ui";

type PreviewStateMode = "live" | "loading" | "error";

function formatCallTime(iso: string, language: LanguageCode): string {
  try {
    return new Intl.DateTimeFormat(language === "hi" ? "hi-IN" : "en-IN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

export function CallsView() {
  const { profile, loading: authLoading } = useAuth();
  const { language, t } = useLanguage();
  const cp = t.callsPage;

  const [calls, setCalls] = useState<CallSummary[]>([]);
  const [members, setMembers] = useState<Profile[]>([]);
  const [codeWords, setCodeWords] = useState<MemberCodeWordStatus[]>([]);
  const [dataLoading, setDataLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);
  const [previewMode, setPreviewMode] = useState<PreviewStateMode>("live");

  const loadCalls = useCallback(async () => {
    if (!profile) {
      return { calls: [], members: [], codeWordStatuses: [] };
    }
    return getCallsPageData(profile.id, profile.role);
  }, [profile]);

  useEffect(() => {
    if (authLoading) return;
    let active = true;
    (async () => {
      try {
        const result = await loadCalls();
        if (!active) return;
        setCalls(result.calls);
        setMembers(result.members);
        setCodeWords(result.codeWordStatuses);
      } catch {
        if (active) setLoadError(true);
      } finally {
        if (active) setDataLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [authLoading, loadCalls]);

  const handleRetry = useCallback(async () => {
    setPreviewMode("live");
    setDataLoading(true);
    setLoadError(false);
    try {
      const result = await loadCalls();
      setCalls(result.calls);
      setMembers(result.members);
      setCodeWords(result.codeWordStatuses);
    } catch {
      setLoadError(true);
    } finally {
      setDataLoading(false);
    }
  }, [loadCalls]);

  const memberNameById = useMemo(
    () => new Map(members.map((m) => [m.id, m.name])),
    [members]
  );

  const isLoadingView = authLoading || dataLoading || previewMode === "loading";
  const isErrorView =
    !authLoading && !dataLoading && (loadError || previewMode === "error");

  const subtitle =
    profile?.role === "member" ? cp.subtitleMember : cp.subtitleGuardian;

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell sidebar={<DashboardSidebar activeId="calls" />}>
        <SectionHeader
          badge={cp.badge}
          title={cp.title}
          subtitle={subtitle}
        />

        {/* Privacy note: NO transcripts or audio */}
        <div
          role="note"
          className="flex items-start gap-3 rounded-2xl border border-brand/25 bg-brand-soft/60 px-4 py-3.5 text-sm sm:px-5"
        >
          <LockIcon className="mt-0.5 h-5 w-5 shrink-0 text-brand" />
          <div>
            <p className="font-bold text-ink">{cp.privacyBannerTitle}</p>
            <p className="mt-0.5 leading-relaxed text-ink-secondary">
              {cp.privacyBannerBody}
            </p>
          </div>
        </div>

        {/* Cautious voice-clone note */}
        <div
          role="note"
          className="flex items-start gap-3 rounded-2xl border border-suspicious-border bg-suspicious-bg/55 px-4 py-3.5 text-sm sm:px-5"
        >
          <InfoIcon className="mt-0.5 h-5 w-5 shrink-0 text-suspicious-fg" />
          <div>
            <p className="font-bold text-ink">{cp.voiceHintTitle}</p>
            <p className="mt-0.5 leading-relaxed text-ink">
              {cp.voiceHintBody}
            </p>
          </div>
        </div>

        {/* Logged-out prompt */}
        {!authLoading && !profile && (
          <EmptyState
            title={cp.signInPromptTitle}
            description={cp.signInPromptBody}
            action={
              <Link
                href="/login"
                className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-brand px-5 py-2.5 text-base font-semibold text-brand-fg hover:bg-brand-hover"
              >
                <span>{cp.signInPromptBtn}</span>
                <ArrowRightIcon className="h-4 w-4" />
              </Link>
            }
          />
        )}

        {/* Loading & Error states */}
        {profile && isLoadingView && (
          <div className="space-y-3">
            <p className="text-sm font-medium text-ink-secondary">
              {cp.states.loadingLabel}
            </p>
            <LoadingSkeleton rows={3} label={cp.states.loadingLabel} />
          </div>
        )}

        {profile && !isLoadingView && isErrorView && (
          <ErrorState
            title={cp.states.errorTitle}
            description={cp.states.errorBody}
            action={
              <Button
                variant="primary"
                size="sm"
                onClick={() => {
                  void handleRetry();
                }}
              >
                {cp.states.retryButton}
              </Button>
            }
          />
        )}

        {/* Main authenticated content */}
        {profile && !isLoadingView && !isErrorView && (
          <>
            {/* Family code-word status per member + Verify before you pay */}
            <div className="grid gap-6 lg:grid-cols-2">
              <Card elevated={false}>
                <CardHeader>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <CardTitle className="text-lg">{cp.codeWordHeading}</CardTitle>
                    <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
                  </div>
                  <CardDescription className="text-sm">
                    {cp.codeWordSubtitle}
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-4">
                  <ul className="space-y-2.5">
                    {codeWords.map((item) => (
                      <li
                        key={item.member_id}
                        className="flex items-center justify-between gap-3 rounded-xl border border-border bg-canvas/75 px-3.5 py-2.5"
                      >
                        <span className="text-base font-semibold text-ink">
                          {item.member_name}
                        </span>
                        {item.is_set ? (
                          <span className="inline-flex items-center gap-1.5 rounded-full border border-safe-border bg-safe-bg px-3 py-1 text-xs font-bold text-safe-fg">
                            <SafeIcon className="h-3.5 w-3.5" />
                            <span>{cp.codeWordSet}</span>
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1.5 rounded-full border border-suspicious-border bg-suspicious-bg px-3 py-1 text-xs font-bold text-suspicious-fg">
                            <SuspiciousIcon className="h-3.5 w-3.5" />
                            <span>{cp.codeWordNotSet}</span>
                          </span>
                        )}
                      </li>
                    ))}
                  </ul>

                  <Link
                    href="/awareness"
                    className="inline-flex min-h-10 w-full items-center justify-between rounded-xl border border-border-strong bg-surface-muted px-4 py-2 text-sm font-semibold text-ink hover:bg-surface-subtle"
                  >
                    <span>{cp.howToSetCodeWordBtn}</span>
                    <ArrowRightIcon className="h-4 w-4 shrink-0" />
                  </Link>
                </CardContent>
              </Card>

              <Card elevated={false}>
                <CardHeader>
                  <CardTitle className="text-lg">{cp.verifyHeading}</CardTitle>
                </CardHeader>
                <CardContent>
                  <ol className="space-y-2.5">
                    {cp.verifySteps.map((step, index) => (
                      <li
                        key={step}
                        className="flex items-start gap-3 rounded-xl border border-border bg-canvas/75 p-3 text-sm leading-relaxed text-ink"
                      >
                        <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-brand text-xs font-bold text-brand-fg">
                          {index + 1}
                        </span>
                        <span>{step}</span>
                      </li>
                    ))}
                  </ol>
                </CardContent>
              </Card>
            </div>

            {/* Flagged calls list */}
            <section aria-labelledby="calls-list-heading" className="space-y-4">
              <h2
                id="calls-list-heading"
                className="text-2xl font-bold tracking-tight text-ink"
              >
                {cp.callsListHeading}
              </h2>

              {calls.length === 0 ? (
                <EmptyState
                  title={cp.states.emptyTitle}
                  description={cp.states.emptyBody}
                />
              ) : (
                <div className="space-y-4">
                  {calls.map((call) => {
                    const memberName =
                      memberNameById.get(call.member_id) ?? call.member_id;
                    const summary =
                      language === "hi"
                        ? call.explanation_hi
                        : call.explanation_en;
                    const advice =
                      language === "hi" ? call.advice_hi : call.advice_en;

                    return (
                      <Card key={call.id}>
                        <CardHeader className="border-b border-border pb-4 space-y-2.5">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div className="flex flex-wrap items-center gap-2">
                              <Badge tone="illustrative">
                                {t.illustrativeLabel}
                              </Badge>
                              <span className="text-sm font-bold text-brand">
                                {memberName}
                              </span>
                            </div>
                            <VerdictBadge verdict={call.verdict} />
                          </div>

                          <CardTitle>{call.scam_type}</CardTitle>
                          <CardDescription className="text-sm">
                            {cp.callerLabel}:{" "}
                            <span className="font-mono text-xs font-semibold text-ink">
                              {call.caller_hash}
                            </span>{" "}
                            ·{" "}
                            <time dateTime={call.created_at}>
                              {formatCallTime(call.created_at, language)}
                            </time>
                          </CardDescription>
                        </CardHeader>

                        <CardContent className="pt-4 space-y-4">
                          <div className="rounded-xl border border-border bg-surface-muted/70 p-4">
                            <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                              {cp.summaryLabel}
                            </p>
                            <p className="mt-1 text-base leading-relaxed text-ink">
                              {summary}
                            </p>
                          </div>

                          <div>
                            <p className="mb-1.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
                              {cp.redFlagsLabel}
                            </p>
                            <div className="flex flex-wrap gap-2">
                              {call.red_flags.map((flag) => (
                                <Badge key={flag} tone="neutral">
                                  {flag}
                                </Badge>
                              ))}
                            </div>
                          </div>

                          <div className="rounded-xl border border-brand/25 bg-brand-soft/60 p-3.5">
                            <p className="text-xs font-bold uppercase tracking-wider text-brand">
                              {cp.adviceLabel}
                            </p>
                            <p className="mt-1 text-base leading-relaxed text-ink">
                              {advice}
                            </p>
                          </div>
                        </CardContent>
                      </Card>
                    );
                  })}
                </div>
              )}
            </section>
          </>
        )}

        {/* Preview state controls */}
        {profile && (
          <aside
            aria-label={t.guardianDashboard.states.previewLabel}
            className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-dashed border-border-strong bg-surface-muted/50 px-4 py-3 text-xs"
          >
            <span className="font-bold uppercase tracking-wider text-ink-muted">
              {t.guardianDashboard.states.previewLabel}
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  ["live", t.guardianDashboard.states.previewNormal],
                  ["loading", t.guardianDashboard.states.previewLoading],
                  ["error", t.guardianDashboard.states.previewError],
                ] as const
              ).map(([mode, label]) => (
                <Button
                  key={mode}
                  variant={previewMode === mode ? "primary" : "outline"}
                  size="sm"
                  onClick={() => setPreviewMode(mode)}
                >
                  {label}
                </Button>
              ))}
            </div>
          </aside>
        )}
      </DashboardShell>
    </div>
  );
}
