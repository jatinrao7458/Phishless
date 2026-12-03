"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import {
  deleteMemberEvent,
  getMemberDashboardData,
  resetMockDemoState,
  revokeFamilyLink,
} from "@/lib/data";
import { useLanguage } from "@/lib/i18n";
import type { FamilyLink, ScamEvent } from "@/types";
import {
  ArrowRightIcon,
  Badge,
  Button,
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  EmptyState,
  ErrorState,
  LanguageGlobeIcon,
  LoadingSkeleton,
  LockIcon,
  SafeIcon,
  ShieldBrandIcon,
  VerdictBadge,
} from "@/components/ui";

type PreviewStateMode = "live" | "loading" | "error";

export function MemberDashboard() {
  const { profile } = useAuth();
  const { language, t, setLanguage } = useLanguage();
  const md = t.memberDashboard;

  const [activeLink, setActiveLink] = useState<FamilyLink | null>(null);
  const [guardianName, setGuardianName] = useState<string | null>(null);
  const [events, setEvents] = useState<ScamEvent[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);

  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [confirmStopSharing, setConfirmStopSharing] = useState(false);
  const [revoking, setRevoking] = useState(false);

  const [statusNotice, setStatusNotice] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [previewMode, setPreviewMode] = useState<PreviewStateMode>("live");

  const memberId = profile?.id ?? "mem_maa";

  const fetchMemberData = useCallback(async () => {
    const data = await getMemberDashboardData(memberId);
    return data;
  }, [memberId]);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await fetchMemberData();
        if (!active) return;
        setActiveLink(data.activeLink);
        setGuardianName(data.guardianName);
        setEvents(data.events);
      } catch {
        if (active) setLoadError(true);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [fetchMemberData]);

  const handleRetry = useCallback(async () => {
    setPreviewMode("live");
    setLoading(true);
    setLoadError(false);
    try {
      const data = await fetchMemberData();
      setActiveLink(data.activeLink);
      setGuardianName(data.guardianName);
      setEvents(data.events);
    } catch {
      setLoadError(true);
    } finally {
      setLoading(false);
    }
  }, [fetchMemberData]);

  async function handleConfirmDelete(eventId: string) {
    setActionError(null);
    setDeletingId(eventId);
    const previousEvents = events;
    setEvents((curr) => curr.filter((e) => e.id !== eventId));
    setConfirmDeleteId(null);

    try {
      await deleteMemberEvent(eventId);
      setStatusNotice(md.deletedNotice);
    } catch {
      setEvents(previousEvents);
      setActionError(md.states.errorBody);
    } finally {
      setDeletingId(null);
    }
  }

  async function handleConfirmStopSharing() {
    if (!activeLink) return;
    setActionError(null);
    setRevoking(true);
    const previousLink = activeLink;
    const previousGuardian = guardianName;

    // Immediately show unlinked state upon confirmation
    setActiveLink(null);
    setGuardianName(null);
    setConfirmStopSharing(false);

    try {
      await revokeFamilyLink(previousLink.id);
      setStatusNotice(md.stoppedNotice);
    } catch {
      setActiveLink(previousLink);
      setGuardianName(previousGuardian);
      setActionError(md.states.errorBody);
    } finally {
      setRevoking(false);
    }
  }

  async function handleResetDemo() {
    await resetMockDemoState();
    setStatusNotice(null);
    setActionError(null);
    setConfirmDeleteId(null);
    setConfirmStopSharing(false);
    await handleRetry();
  }

  const isLoadingView = loading || previewMode === "loading";
  const isErrorView = !loading && (loadError || previewMode === "error");

  return (
    <div className="mx-auto max-w-3xl space-y-8 px-4 py-8 sm:px-6 sm:py-10">
      {/* Prominent English / हिंदी toggle */}
      <div className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4 shadow-[var(--shadow-card)] sm:flex-row sm:items-center sm:justify-between sm:p-5">
        <div className="flex items-center gap-2.5 text-base font-bold text-ink">
          <LanguageGlobeIcon className="h-5 w-5 shrink-0 text-brand" />
          <span>{md.languagePrompt}</span>
        </div>
        <div className="grid grid-cols-2 gap-2 sm:flex">
          <Button
            variant={language === "en" ? "primary" : "outline"}
            size="md"
            onClick={() => setLanguage("en")}
          >
            {t.languageNames.en}
          </Button>
          <Button
            variant={language === "hi" ? "primary" : "outline"}
            size="md"
            onClick={() => setLanguage("hi")}
          >
            {t.languageNames.hi}
          </Button>
        </div>
      </div>

      {/* 1. Friendly Status Header */}
      {!isLoadingView && !isErrorView && (
        <section aria-label={md.statusProtectedTitle}>
          {activeLink && guardianName ? (
            <div className="rounded-3xl border border-safe-border bg-safe-bg/65 p-6 sm:p-8 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-brand text-brand-fg">
                    <ShieldBrandIcon className="h-7 w-7" />
                  </span>
                  <h1 className="text-2xl font-extrabold tracking-tight text-ink sm:text-3xl">
                    {md.statusProtectedTitle}
                  </h1>
                </div>
                <span className="inline-flex items-center gap-1.5 rounded-full border border-safe-border bg-surface px-3.5 py-1.5 text-sm font-bold text-safe-fg">
                  <SafeIcon className="h-4 w-4 shrink-0" />
                  <span>{md.linkActiveBadge}</span>
                </span>
              </div>

              <p className="text-lg leading-relaxed text-ink sm:text-xl">
                {md.statusLinkedBody}{" "}
                <strong className="text-brand">{guardianName}</strong>
              </p>
            </div>
          ) : (
            <div className="rounded-3xl border border-suspicious-border bg-suspicious-bg/60 p-6 sm:p-8 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-surface text-ink border border-border-strong">
                    <ShieldBrandIcon className="h-7 w-7" />
                  </span>
                  <h1 className="text-2xl font-extrabold tracking-tight text-ink sm:text-3xl">
                    {md.statusUnlinkedTitle}
                  </h1>
                </div>
                <Badge tone="illustrative">{md.linkRevokedBadge}</Badge>
              </div>

              <p className="text-lg leading-relaxed text-ink sm:text-xl">
                {md.statusUnlinkedBody}
              </p>
            </div>
          )}
        </section>
      )}

      {/* Action status / error notifications */}
      {statusNotice && (
        <div
          role="status"
          className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-safe-border bg-safe-bg px-5 py-4 text-base font-semibold text-safe-fg"
        >
          <span>{statusNotice}</span>
          <button
            type="button"
            onClick={() => setStatusNotice(null)}
            className="text-sm font-bold underline cursor-pointer"
          >
            OK
          </button>
        </div>
      )}

      {actionError && (
        <div role="alert">
          <ErrorState title={md.states.errorTitle} description={actionError} />
        </div>
      )}

      {/* 6. Loading & Error States */}
      {isLoadingView && (
        <div className="space-y-4">
          <p className="text-lg font-semibold text-ink-secondary">
            {md.states.loadingLabel}
          </p>
          <LoadingSkeleton rows={3} label={md.states.loadingLabel} />
        </div>
      )}

      {!isLoadingView && isErrorView && (
        <ErrorState
          title={md.states.errorTitle}
          description={md.states.errorBody}
          action={
            <Button
              variant="primary"
              size="lg"
              onClick={() => {
                void handleRetry();
              }}
            >
              {md.states.retryButton}
            </Button>
          }
        />
      )}

      {/* 2. Messages we warned you about */}
      {!isLoadingView && !isErrorView && (
        <section aria-labelledby="member-warnings-heading" className="space-y-5">
          <div className="space-y-1.5">
            <h2
              id="member-warnings-heading"
              className="text-2xl font-extrabold tracking-tight text-ink sm:text-3xl"
            >
              {md.warningsHeading}
            </h2>
            <p className="text-lg leading-relaxed text-ink-secondary">
              {md.warningsSubtitle}
            </p>
          </div>

          {events.length === 0 ? (
            <EmptyState
              title={md.states.emptyTitle}
              description={md.states.emptyBody}
            />
          ) : (
            <div className="space-y-5">
              {events.map((evt) => {
                const explanation =
                  language === "hi" ? evt.explanation_hi : evt.explanation_en;
                const nextStepText = md.nextStepTextByKind[evt.kind];
                const isConfirmingDelete = confirmDeleteId === evt.id;

                return (
                  <Card key={evt.id} className="p-6 sm:p-7">
                    <CardHeader className="border-b border-border pb-4 space-y-3">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex flex-wrap items-center gap-2">
                          <Badge tone="illustrative">
                            {t.illustrativeLabel}
                          </Badge>
                          <Badge tone="neutral">
                            {t.eventCard.kindLabels[evt.kind]}
                          </Badge>
                        </div>
                        <VerdictBadge verdict={evt.verdict} />
                      </div>

                      <CardTitle className="text-2xl">{evt.scam_type}</CardTitle>
                    </CardHeader>

                    <CardContent className="pt-5 space-y-5">
                      <p className="text-lg leading-relaxed text-ink sm:text-xl">
                        {explanation}
                      </p>

                      {/* Clear next step box */}
                      <div className="rounded-2xl border border-brand/25 bg-brand-soft/65 p-4 sm:p-5">
                        <p className="text-xs font-bold uppercase tracking-wider text-brand">
                          {md.nextStepLabel}
                        </p>
                        <p className="mt-1 text-lg font-extrabold text-ink sm:text-xl">
                          {nextStepText}
                        </p>
                      </div>

                      {/* Delete from own history (with confirmation) */}
                      {isConfirmingDelete ? (
                        <div
                          role="alertdialog"
                          aria-label={md.deleteConfirmTitle}
                          className="rounded-2xl border border-scam-border bg-scam-bg/50 p-4 space-y-3"
                        >
                          <p className="text-lg font-bold text-ink">
                            {md.deleteConfirmTitle}
                          </p>
                          <p className="text-base text-ink-secondary">
                            {md.deleteConfirmBody}
                          </p>
                          <div className="flex flex-wrap gap-3">
                            <Button
                              variant="primary"
                              size="md"
                              disabled={deletingId === evt.id}
                              onClick={() => handleConfirmDelete(evt.id)}
                            >
                              {md.deleteConfirmYes}
                            </Button>
                            <Button
                              variant="outline"
                              size="md"
                              onClick={() => setConfirmDeleteId(null)}
                            >
                              {md.deleteConfirmCancel}
                            </Button>
                          </div>
                        </div>
                      ) : (
                        <div>
                          <Button
                            variant="outline"
                            size="md"
                            onClick={() => setConfirmDeleteId(evt.id)}
                          >
                            {md.deleteButton}
                          </Button>
                        </div>
                      )}
                    </CardContent>
                  </Card>
                );
              })}
            </div>
          )}
        </section>
      )}

      {/* 4. What is shared with my guardian */}
      <Card elevated={false} className="bg-surface-muted/70 p-6 sm:p-7">
        <CardHeader>
          <div className="flex items-center gap-2.5">
            <LockIcon className="h-5 w-5 text-brand" />
            <CardTitle className="text-xl sm:text-2xl">
              {md.whatIsSharedHeading}
            </CardTitle>
          </div>
        </CardHeader>
        <CardContent className="space-y-3 text-lg leading-relaxed text-ink">
          <p>{md.whatIsSharedYes}</p>
          <p className="font-semibold text-ink-secondary">{md.whatIsSharedNo}</p>
        </CardContent>
      </Card>

      {/* 3. Stop sharing section */}
      {!isLoadingView && !isErrorView && activeLink && (
        <Card className="border-border-strong p-6 sm:p-7">
          <CardHeader>
            <CardTitle className="text-xl sm:text-2xl">
              {md.stopSharingHeading}
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <p className="text-lg leading-relaxed text-ink-secondary">
              {md.stopSharingBody}
            </p>

            {confirmStopSharing ? (
              <div
                role="alertdialog"
                aria-label={md.stopSharingConfirmTitle}
                className="rounded-2xl border border-scam-border bg-scam-bg/50 p-5 space-y-4"
              >
                <p className="text-xl font-bold text-ink">
                  {md.stopSharingConfirmTitle}
                </p>
                <p className="text-lg leading-relaxed text-ink-secondary">
                  {md.stopSharingConfirmBody}
                </p>
                <div className="flex flex-wrap gap-3">
                  <Button
                    variant="primary"
                    size="lg"
                    disabled={revoking}
                    onClick={handleConfirmStopSharing}
                  >
                    {md.stopSharingConfirmYes}
                  </Button>
                  <Button
                    variant="outline"
                    size="lg"
                    onClick={() => setConfirmStopSharing(false)}
                  >
                    {md.stopSharingConfirmCancel}
                  </Button>
                </div>
              </div>
            ) : (
              <div>
                <Button
                  variant="outline"
                  size="lg"
                  onClick={() => setConfirmStopSharing(true)}
                >
                  {md.stopSharingButton}
                </Button>
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {/* 5. Quick links: How to act & Report */}
      <section aria-labelledby="member-quick-links" className="space-y-4">
        <h2
          id="member-quick-links"
          className="text-xl font-extrabold text-ink sm:text-2xl"
        >
          {md.quickLinksHeading}
        </h2>

        <div className="grid gap-4 sm:grid-cols-2">
          <Link
            href="/awareness"
            className="flex flex-col justify-between rounded-2xl border border-border-strong bg-surface p-5 shadow-[var(--shadow-card)] transition-colors hover:bg-surface-muted"
          >
            <div>
              <p className="text-xl font-bold text-ink">{md.howToActButton}</p>
              <p className="mt-1 text-base text-ink-secondary">
                {md.howToActDesc}
              </p>
            </div>
            <span className="mt-4 inline-flex items-center gap-2 text-base font-bold text-brand">
              <span>{md.howToActButton}</span>
              <ArrowRightIcon className="h-4 w-4" />
            </span>
          </Link>

          <a
            href="https://cybercrime.gov.in"
            target="_blank"
            rel="noopener noreferrer"
            className="flex flex-col justify-between rounded-2xl border border-scam-border bg-scam-bg/40 p-5 shadow-[var(--shadow-card)] transition-colors hover:bg-scam-bg/65"
          >
            <div>
              <p className="text-xl font-bold text-ink">{md.reportButton}</p>
              <p className="mt-1 text-base text-ink-secondary">
                {md.reportDesc}
              </p>
            </div>
            <p className="mt-4 text-lg font-extrabold text-scam-fg">
              {md.helplineLabel}
            </p>
          </a>
        </div>
      </section>

      {/* Demo preview / reset footer */}
      <aside className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-dashed border-border-strong bg-surface-muted/50 px-4 py-3 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          <span className="font-bold uppercase tracking-wider text-ink-muted">
            {t.guardianDashboard.states.previewLabel}:
          </span>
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

        <Button variant="ghost" size="sm" onClick={handleResetDemo}>
          {md.states.resetDemoButton}
        </Button>
      </aside>
    </div>
  );
}
