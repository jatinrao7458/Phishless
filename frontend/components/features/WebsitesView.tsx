"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import {
  checkLink,
  getTrendingWebsites,
  getWarnedWebsitesForUser,
} from "@/lib/data";
import { useLanguage } from "@/lib/i18n";
import type {
  LanguageCode,
  LinkCheckResult,
  Profile,
  ScamEvent,
  TrendingWebsite,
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
  Input,
  LoadingSkeleton,
  LockIcon,
  SectionHeader,
  VerdictBadge,
} from "@/components/ui";

type PreviewStateMode = "live" | "loading" | "error";

function formatEventTime(iso: string, language: LanguageCode): string {
  try {
    return new Intl.DateTimeFormat(language === "hi" ? "hi-IN" : "en-IN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

export function WebsitesView() {
  const { profile, loading: authLoading } = useAuth();
  const { language, t } = useLanguage();
  const wp = t.websitesPage;

  const [trending, setTrending] = useState<TrendingWebsite[]>([]);
  const [warnedEvents, setWarnedEvents] = useState<ScamEvent[]>([]);
  const [members, setMembers] = useState<Profile[]>([]);
  const [dataLoading, setDataLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);
  const [previewMode, setPreviewMode] = useState<PreviewStateMode>("live");

  // Link checker state (in-memory only — never stored)
  const [linkInput, setLinkInput] = useState("");
  const [checkingLink, setCheckingLink] = useState(false);
  const [linkError, setLinkError] = useState<string | null>(null);
  const [linkResult, setLinkResult] = useState<LinkCheckResult | null>(null);

  const loadWebsitesData = useCallback(async () => {
    const trendingPromise = getTrendingWebsites();
    const warnedPromise = profile
      ? getWarnedWebsitesForUser(profile.id, profile.role)
      : Promise.resolve({ events: [], members: [] });

    const [trendingItems, warnedData] = await Promise.all([
      trendingPromise,
      warnedPromise,
    ]);
    return { trendingItems, warnedData };
  }, [profile]);

  useEffect(() => {
    if (authLoading) return;
    let active = true;
    (async () => {
      try {
        const { trendingItems, warnedData } = await loadWebsitesData();
        if (!active) return;
        setTrending(trendingItems);
        setWarnedEvents(warnedData.events);
        setMembers(warnedData.members);
      } catch {
        if (active) setLoadError(true);
      } finally {
        if (active) setDataLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [authLoading, loadWebsitesData]);

  const handleRetry = useCallback(async () => {
    setPreviewMode("live");
    setDataLoading(true);
    setLoadError(false);
    try {
      const { trendingItems, warnedData } = await loadWebsitesData();
      setTrending(trendingItems);
      setWarnedEvents(warnedData.events);
      setMembers(warnedData.members);
    } catch {
      setLoadError(true);
    } finally {
      setDataLoading(false);
    }
  }, [loadWebsitesData]);

  async function runLinkCheck(rawUrl: string) {
    const trimmed = rawUrl.trim();
    if (!trimmed) {
      setLinkError(wp.checker.validationEmpty);
      setLinkResult(null);
      return;
    }

    setLinkError(null);
    setCheckingLink(true);
    try {
      const res = await checkLink(trimmed);
      setLinkResult(res);
    } finally {
      setCheckingLink(false);
    }
  }

  function handleCheckerSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void runLinkCheck(linkInput);
  }

  const memberNameById = useMemo(
    () => new Map(members.map((m) => [m.id, m.name])),
    [members]
  );

  const isLoadingView = authLoading || dataLoading || previewMode === "loading";
  const isErrorView =
    !authLoading && !dataLoading && (loadError || previewMode === "error");

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell sidebar={<DashboardSidebar activeId="websites" />}>
        <SectionHeader
          badge={wp.badge}
          title={wp.title}
          subtitle={wp.subtitle}
        />

        {/* Defanged safety notice */}
        <div
          role="note"
          className="flex items-start gap-3 rounded-2xl border border-brand/25 bg-brand-soft/60 px-4 py-3.5 text-sm sm:px-5"
        >
          <LockIcon className="mt-0.5 h-5 w-5 shrink-0 text-brand" />
          <p className="font-medium text-ink">{wp.safetyBanner}</p>
        </div>

        {/* 3. Link Checker Demo */}
        <Card>
          <CardHeader>
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone="illustrative">{wp.checker.badge}</Badge>
            </div>
            <CardTitle className="pt-1 text-2xl">{wp.checker.heading}</CardTitle>
            <CardDescription>{wp.checker.description}</CardDescription>
          </CardHeader>

          <CardContent className="space-y-4">
            <form onSubmit={handleCheckerSubmit} className="space-y-3">
              <div className="flex flex-col gap-2 sm:flex-row sm:items-end">
                <div className="flex-1">
                  <Input
                    id="website-link-checker"
                    label={wp.checker.inputLabel}
                    type="text"
                    placeholder={wp.checker.inputPlaceholder}
                    value={linkInput}
                    onChange={(e) => setLinkInput(e.target.value)}
                    error={linkError ?? undefined}
                  />
                </div>
                <div className="flex gap-2 shrink-0">
                  <Button
                    type="submit"
                    variant="primary"
                    size="md"
                    disabled={checkingLink}
                  >
                    {checkingLink
                      ? wp.checker.checkingBtn
                      : wp.checker.submitBtn}
                  </Button>
                  {linkInput && (
                    <Button
                      variant="outline"
                      size="md"
                      onClick={() => {
                        setLinkInput("");
                        setLinkResult(null);
                        setLinkError(null);
                      }}
                    >
                      {wp.checker.clearBtn}
                    </Button>
                  )}
                </div>
              </div>
            </form>

            {/* 5 Sample link quick buttons */}
            <div className="space-y-2">
              <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                {wp.checker.samplesLabel}
              </p>
              <div className="flex flex-wrap gap-2">
                {wp.checker.samples.map((sample) => (
                  <Button
                    key={sample.id}
                    variant={
                      linkInput.trim() === sample.url ? "primary" : "outline"
                    }
                    size="sm"
                    onClick={() => {
                      setLinkInput(sample.url);
                      void runLinkCheck(sample.url);
                    }}
                  >
                    {sample.label}
                  </Button>
                ))}
              </div>
            </div>

            {linkResult && (
              <div
                role="status"
                className="rounded-2xl border border-border bg-surface-muted/75 p-4 space-y-3"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <VerdictBadge verdict={linkResult.verdict} />
                    <span className="text-sm font-bold text-ink">
                      {language === "hi"
                        ? linkResult.hint_label_hi
                        : linkResult.hint_label_en}
                    </span>
                  </div>
                  <code className="rounded-lg border border-border bg-surface px-2.5 py-1 font-mono text-xs font-semibold text-ink">
                    {linkResult.defanged_host}
                  </code>
                </div>

                <ul className="list-disc space-y-1 pl-5 text-sm leading-relaxed text-ink">
                  {(language === "hi"
                    ? linkResult.reasons_hi
                    : linkResult.reasons_en
                  ).map((reason) => (
                    <li key={reason}>{reason}</li>
                  ))}
                </ul>

                <p className="flex items-start gap-2 rounded-xl border border-border bg-surface px-3.5 py-2.5 text-sm font-bold text-ink">
                  <InfoIcon className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
                  <span>{wp.checker.hintDisclaimer}</span>
                </p>
              </div>
            )}

            <p className="text-xs text-ink-muted">{wp.checker.noStorageNote}</p>
          </CardContent>
        </Card>

        {/* Loading & Error states */}
        {isLoadingView && (
          <div className="space-y-3">
            <p className="text-sm font-medium text-ink-secondary">
              {wp.states.loadingLabel}
            </p>
            <LoadingSkeleton rows={3} label={wp.states.loadingLabel} />
          </div>
        )}

        {!isLoadingView && isErrorView && (
          <ErrorState
            title={wp.states.errorTitle}
            description={wp.states.errorBody}
            action={
              <Button
                variant="primary"
                size="sm"
                onClick={() => {
                  void handleRetry();
                }}
              >
                {wp.states.retryButton}
              </Button>
            }
          />
        )}

        {!isLoadingView && !isErrorView && (
          <>
            {/* 1. Trending suspicious websites (NEVER clickable links) */}
            <section aria-labelledby="trending-sites-heading" className="space-y-4">
              <SectionHeader
                headingId="trending-sites-heading"
                badge={t.illustrativeLabel}
                title={wp.trendingHeading}
                subtitle={wp.trendingSubtitle}
              />

              {trending.length === 0 ? (
                <EmptyState
                  title={wp.states.emptyTitle}
                  description={wp.states.emptyBody}
                />
              ) : (
                <div className="grid gap-5 md:grid-cols-2">
                {trending.map((site) => {
                  const category =
                    language === "hi" ? site.category_hi : site.category_en;
                  const reasons =
                    language === "hi" ? site.reasons_hi : site.reasons_en;
                  const explanation =
                    language === "hi"
                      ? site.explanation_hi
                      : site.explanation_en;

                  return (
                    <Card key={site.id}>
                      <CardHeader className="border-b border-border pb-4 space-y-2.5">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex flex-wrap items-center gap-2">
                            <Badge tone="illustrative">
                              {t.illustrativeLabel}
                            </Badge>
                            <Badge tone="neutral">{category}</Badge>
                          </div>
                          <VerdictBadge verdict={site.verdict} />
                        </div>

                        <div className="pt-1 space-y-1">
                          <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                            {wp.defangedLabel}
                          </p>
                          <p className="rounded-xl border border-border bg-surface-muted px-3 py-2 font-mono text-sm font-bold text-ink break-all">
                            {site.defanged_domain}
                          </p>
                        </div>

                        <CardDescription className="text-xs">
                          {site.site_hash} · {wp.dateAddedLabel}:{" "}
                          <time dateTime={site.flagged_at}>
                            {site.flagged_at}
                          </time>
                        </CardDescription>
                      </CardHeader>

                      <CardContent className="pt-4 space-y-3">
                        <div className="flex flex-wrap gap-2">
                          {reasons.map((r) => (
                            <Badge key={r} tone="neutral">
                              {r}
                            </Badge>
                          ))}
                        </div>
                        <p className="text-base leading-relaxed text-ink-secondary">
                          {explanation}
                        </p>
                      </CardContent>
                    </Card>
                  );
                })}
                </div>
              )}
            </section>

            {/* 2. Pages our members were warned about (hashed labels only) */}
            <section aria-labelledby="warned-pages-heading" className="space-y-4">
              <SectionHeader
                headingId="warned-pages-heading"
                title={wp.warnedHeading}
                subtitle={
                  profile?.role === "member"
                    ? wp.warnedSubtitleMember
                    : wp.warnedSubtitleGuardian
                }
              />

              {!profile ? (
                <EmptyState
                  title={wp.signInForWarnedTitle}
                  description={wp.signInForWarnedBody}
                  action={
                    <Link
                      href="/login"
                      className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-brand px-5 py-2.5 text-base font-semibold text-brand-fg hover:bg-brand-hover"
                    >
                      <span>{wp.signInForWarnedBtn}</span>
                      <ArrowRightIcon className="h-4 w-4" />
                    </Link>
                  }
                />
              ) : warnedEvents.length === 0 ? (
                <EmptyState
                  title={wp.states.emptyTitle}
                  description={wp.states.emptyBody}
                />
              ) : (
                <div className="grid gap-5 md:grid-cols-2">
                  {warnedEvents.map((evt) => {
                    const memberName =
                      memberNameById.get(evt.member_id) ?? evt.member_id;
                    const explanation =
                      language === "hi"
                        ? evt.explanation_hi
                        : evt.explanation_en;

                    return (
                      <Card key={evt.id} elevated={false}>
                        <CardHeader className="border-b border-border pb-4 space-y-2">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <Badge tone="illustrative">
                              {t.illustrativeLabel}
                            </Badge>
                            <VerdictBadge verdict={evt.verdict} />
                          </div>
                          <p className="text-sm font-bold text-brand">
                            {memberName}
                          </p>
                          <CardTitle className="text-lg">
                            {evt.scam_type}
                          </CardTitle>
                          <CardDescription className="text-xs">
                            <span className="font-mono font-semibold text-ink">
                              {evt.sender_hash}
                            </span>{" "}
                            ·{" "}
                            <time dateTime={evt.created_at}>
                              {formatEventTime(evt.created_at, language)}
                            </time>
                          </CardDescription>
                        </CardHeader>
                        <CardContent className="pt-4 space-y-3">
                          <div className="flex flex-wrap gap-2">
                            {evt.red_flags.map((flag) => (
                              <Badge key={flag} tone="neutral">
                                {flag}
                              </Badge>
                            ))}
                          </div>
                          <p className="text-base leading-relaxed text-ink-secondary">
                            {explanation}
                          </p>
                        </CardContent>
                      </Card>
                    );
                  })}
                </div>
              )}
            </section>
          </>
        )}

        {/* 4. How to spot a fake link tips card */}
        <Card elevated={false} className="border-brand/25 bg-brand-soft/45">
          <CardHeader>
            <CardTitle className="text-xl">{wp.tipsHeading}</CardTitle>
          </CardHeader>
          <CardContent>
            <ol className="space-y-2.5">
              {wp.tipsList.map((tip, index) => (
                <li
                  key={tip}
                  className="flex items-start gap-3 rounded-xl border border-border bg-surface p-3.5 text-base leading-relaxed text-ink"
                >
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-brand text-xs font-bold text-brand-fg">
                    {index + 1}
                  </span>
                  <span>{tip}</span>
                </li>
              ))}
            </ol>
          </CardContent>
        </Card>

        {/* Preview state controls */}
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
      </DashboardShell>
    </div>
  );
}
