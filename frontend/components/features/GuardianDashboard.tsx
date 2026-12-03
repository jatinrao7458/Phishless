"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import {
  getFlaggedEvents,
  getLinks,
  getMembers,
  markEventAsSafe,
} from "@/lib/data";
import { useLanguage } from "@/lib/i18n";
import type {
  EventKind,
  FamilyLink,
  Profile,
  ScamEvent,
} from "@/types";
import { DashboardShell, DashboardSidebar } from "@/components/layout";
import {
  Button,
  Card,
  CardContent,
  EmptyState,
  ErrorState,
  InfoIcon,
  LoadingSkeleton,
  SafeIcon,
  SectionHeader,
} from "@/components/ui";
import { GuardianEventCard } from "./GuardianEventCard";

type VerdictFilter = "all" | "scam" | "suspicious";
type KindFilter = "all" | EventKind;
type DateRangeFilter = "all" | "24h" | "7d" | "30d";
type PreviewStateMode = "live" | "loading" | "error";

const PAGE_SIZE = 6;
const ONE_DAY_MS = 24 * 60 * 60 * 1000;

export function GuardianDashboard() {
  const { profile } = useAuth();
  const { t } = useLanguage();
  const gd = t.guardianDashboard;

  const [members, setMembers] = useState<Profile[]>([]);
  const [links, setLinks] = useState<FamilyLink[]>([]);
  const [events, setEvents] = useState<ScamEvent[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);

  const [selectedMemberId, setSelectedMemberId] = useState<string>("all");
  const [verdictFilter, setVerdictFilter] = useState<VerdictFilter>("all");
  const [scamTypeFilter, setScamTypeFilter] = useState<string>("all");
  const [kindFilter, setKindFilter] = useState<KindFilter>("all");
  const [dateRangeFilter, setDateRangeFilter] =
    useState<DateRangeFilter>("all");
  const [visibleCount, setVisibleCount] = useState<number>(PAGE_SIZE);

  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [previewMode, setPreviewMode] = useState<PreviewStateMode>("live");
  const [referenceNow, setReferenceNow] = useState<number>(() => Date.now());

  const supervisorId = profile?.id ?? "sup_guardian_1";

  const loadFromDataLayer = useCallback(async () => {
    const [loadedMembers, loadedLinks, loadedEvents] = await Promise.all([
      getMembers(supervisorId),
      getLinks(supervisorId),
      getFlaggedEvents(supervisorId),
    ]);
    return { loadedMembers, loadedLinks, loadedEvents };
  }, [supervisorId]);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const { loadedMembers, loadedLinks, loadedEvents } =
          await loadFromDataLayer();
        if (!active) return;
        setMembers(loadedMembers);
        setLinks(loadedLinks);
        setEvents(loadedEvents);
        setReferenceNow(Date.now());
      } catch {
        if (active) setLoadError(true);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [loadFromDataLayer]);

  const handleRetry = useCallback(async () => {
    setPreviewMode("live");
    setLoading(true);
    setLoadError(false);
    try {
      const { loadedMembers, loadedLinks, loadedEvents } =
        await loadFromDataLayer();
      setMembers(loadedMembers);
      setLinks(loadedLinks);
      setEvents(loadedEvents);
      setReferenceNow(Date.now());
    } catch {
      setLoadError(true);
    } finally {
      setLoading(false);
    }
  }, [loadFromDataLayer]);

  // Computed summary stats from real loaded data (never invented)
  const summaryStats = useMemo(() => {
    const flaggedThisWeek = events.filter(
      (evt) =>
        referenceNow - new Date(evt.created_at).getTime() <= 7 * ONE_DAY_MS
    ).length;

    const countsByType = new Map<string, number>();
    for (const evt of events) {
      countsByType.set(
        evt.scam_type,
        (countsByType.get(evt.scam_type) ?? 0) + 1
      );
    }

    let mostCommonType = gd.summaryStrip.noneYet;
    let highestCount = 0;
    for (const [type, count] of countsByType.entries()) {
      if (count > highestCount) {
        highestCount = count;
        mostCommonType = `${type} (${count})`;
      }
    }

    return {
      flaggedThisWeek,
      linkedMembersCount: members.length,
      mostCommonType,
    };
  }, [events, members.length, referenceNow, gd.summaryStrip.noneYet]);

  const uniqueScamTypes = useMemo(() => {
    return Array.from(new Set(events.map((evt) => evt.scam_type))).sort();
  }, [events]);

  const memberNameById = useMemo(
    () => new Map(members.map((m) => [m.id, m.name])),
    [members]
  );

  const activeLinkMemberIds = useMemo(
    () =>
      new Set(
        links.filter((l) => l.status === "active").map((l) => l.member)
      ),
    [links]
  );

  const memberEventCounts = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const evt of events) {
      counts[evt.member_id] = (counts[evt.member_id] ?? 0) + 1;
    }
    return counts;
  }, [events]);

  const filteredEvents = useMemo(() => {
    return events.filter((evt) => {
      if (selectedMemberId !== "all" && evt.member_id !== selectedMemberId) {
        return false;
      }
      if (verdictFilter !== "all" && evt.verdict !== verdictFilter) {
        return false;
      }
      if (scamTypeFilter !== "all" && evt.scam_type !== scamTypeFilter) {
        return false;
      }
      if (kindFilter !== "all" && evt.kind !== kindFilter) {
        return false;
      }
      if (dateRangeFilter !== "all") {
        const ageMs = referenceNow - new Date(evt.created_at).getTime();
        if (dateRangeFilter === "24h" && ageMs > ONE_DAY_MS) return false;
        if (dateRangeFilter === "7d" && ageMs > 7 * ONE_DAY_MS) return false;
        if (dateRangeFilter === "30d" && ageMs > 30 * ONE_DAY_MS) return false;
      }
      return true;
    });
  }, [
    events,
    referenceNow,
    selectedMemberId,
    verdictFilter,
    scamTypeFilter,
    kindFilter,
    dateRangeFilter,
  ]);

  const visibleEvents = useMemo(
    () => filteredEvents.slice(0, visibleCount),
    [filteredEvents, visibleCount]
  );

  const hasMore = visibleEvents.length < filteredEvents.length;
  const remainingCount = filteredEvents.length - visibleEvents.length;

  function resetAllFilters() {
    setSelectedMemberId("all");
    setVerdictFilter("all");
    setScamTypeFilter("all");
    setKindFilter("all");
    setDateRangeFilter("all");
    setVisibleCount(PAGE_SIZE);
  }

  async function handleMarkSafe(eventId: string) {
    setActionError(null);
    const previousEvents = events;

    // Optimistic UI update: safe events are never listed in this dashboard
    setEvents((curr) => curr.filter((e) => e.id !== eventId));
    setStatusMessage(gd.actions.markedSafeToast);

    try {
      await markEventAsSafe(eventId);
    } catch {
      setEvents(previousEvents);
      setStatusMessage(null);
      setActionError(gd.actions.markSafeError);
    }
  }

  const isLoadingView = loading || previewMode === "loading";
  const isErrorView = !loading && (loadError || previewMode === "error");

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell
        sidebar={
          <DashboardSidebar
            activeId="dashboard"
            dashboardBadge={String(events.length)}
          />
        }
      >
        {/* Header & Trust Note */}
        <SectionHeader
          badge={t.illustrativeLabel}
          title={gd.title}
          subtitle={gd.subtitle}
        />

        <div
          role="note"
          className="flex items-start gap-2.5 rounded-2xl border border-brand/25 bg-brand-soft/60 px-4 py-3 text-sm font-medium text-ink"
        >
          <InfoIcon className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
          <span>{gd.trustNote}</span>
        </div>

        {/* 1. Top Summary Strip */}
        <section aria-label="Dashboard summary">
          <div className="grid gap-4 sm:grid-cols-3">
            <Card elevated={false}>
              <CardContent className="space-y-1">
                <p className="text-sm font-semibold text-ink-secondary">
                  {gd.summaryStrip.flaggedThisWeek}
                </p>
                <p className="text-3xl font-extrabold tabular-nums text-ink">
                  {summaryStats.flaggedThisWeek}
                </p>
              </CardContent>
            </Card>

            <Card elevated={false}>
              <CardContent className="space-y-1">
                <p className="text-sm font-semibold text-ink-secondary">
                  {gd.summaryStrip.linkedMembers}
                </p>
                <p className="text-3xl font-extrabold tabular-nums text-ink">
                  {summaryStats.linkedMembersCount}
                </p>
              </CardContent>
            </Card>

            <Card elevated={false}>
              <CardContent className="space-y-1">
                <p className="text-sm font-semibold text-ink-secondary">
                  {gd.summaryStrip.mostCommonType}
                </p>
                <p className="text-lg font-bold text-ink">
                  {summaryStats.mostCommonType}
                </p>
              </CardContent>
            </Card>
          </div>
        </section>

        {/* 2. Family Member Tabs */}
        <section
          aria-label={gd.memberFilter.label}
          className="rounded-2xl border border-border bg-surface p-4 shadow-[var(--shadow-card)] sm:p-5 space-y-4"
        >
          <div>
            <p className="mb-2.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
              {gd.memberFilter.label}
            </p>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                aria-pressed={selectedMemberId === "all"}
                onClick={() => {
                  setSelectedMemberId("all");
                  setVisibleCount(PAGE_SIZE);
                }}
                className={`inline-flex min-h-11 items-center gap-2 rounded-xl border px-4 py-2 text-sm font-semibold transition-colors cursor-pointer ${
                  selectedMemberId === "all"
                    ? "border-brand bg-brand text-brand-fg"
                    : "border-border-strong bg-surface text-ink hover:bg-surface-muted"
                }`}
              >
                <span>{gd.memberFilter.allMembers}</span>
                <span className="rounded-full bg-surface-subtle px-2 py-0.5 text-xs font-bold text-ink">
                  {events.length}
                </span>
              </button>

              {members.map((member) => {
                const selected = selectedMemberId === member.id;
                const hasActiveLink = activeLinkMemberIds.has(member.id);
                return (
                  <button
                    key={member.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => {
                      setSelectedMemberId(member.id);
                      setVisibleCount(PAGE_SIZE);
                    }}
                    className={`inline-flex min-h-11 flex-wrap items-center gap-2 rounded-xl border px-3.5 py-2 text-left text-sm font-semibold transition-colors cursor-pointer ${
                      selected
                        ? "border-brand bg-brand-soft text-brand"
                        : "border-border-strong bg-surface text-ink hover:bg-surface-muted"
                    }`}
                  >
                    <span>{member.name}</span>
                    {hasActiveLink && (
                      <span className="inline-flex items-center gap-1 rounded-full border border-safe-border bg-safe-bg px-2 py-0.5 text-xs font-semibold text-safe-fg">
                        <SafeIcon className="h-3 w-3" />
                        <span>{gd.memberFilter.activeLinkLabel}</span>
                      </span>
                    )}
                    <span className="text-xs text-ink-muted">
                      ({memberEventCounts[member.id] ?? 0})
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* 5. Filters: Verdict, Scam type, Kind, Date range */}
          <div className="grid gap-3 border-t border-border pt-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="space-y-1.5">
              <label
                htmlFor="filter-verdict"
                className="block text-xs font-bold uppercase tracking-wider text-ink-muted"
              >
                {gd.filters.verdictLabel}
              </label>
              <select
                id="filter-verdict"
                value={verdictFilter}
                onChange={(e) => {
                  setVerdictFilter(e.target.value as VerdictFilter);
                  setVisibleCount(PAGE_SIZE);
                }}
                className="min-h-11 w-full rounded-xl border border-border-strong bg-canvas px-3 text-sm font-medium text-ink"
              >
                <option value="all">{gd.filters.allFlagged}</option>
                <option value="scam">{t.verdicts.scam.label}</option>
                <option value="suspicious">{t.verdicts.suspicious.label}</option>
              </select>
            </div>

            <div className="space-y-1.5">
              <label
                htmlFor="filter-scam-type"
                className="block text-xs font-bold uppercase tracking-wider text-ink-muted"
              >
                {gd.filters.scamTypeLabel}
              </label>
              <select
                id="filter-scam-type"
                value={scamTypeFilter}
                onChange={(e) => {
                  setScamTypeFilter(e.target.value);
                  setVisibleCount(PAGE_SIZE);
                }}
                className="min-h-11 w-full rounded-xl border border-border-strong bg-canvas px-3 text-sm font-medium text-ink"
              >
                <option value="all">{gd.filters.allScamTypes}</option>
                {uniqueScamTypes.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <label
                htmlFor="filter-kind"
                className="block text-xs font-bold uppercase tracking-wider text-ink-muted"
              >
                {gd.filters.kindLabel}
              </label>
              <select
                id="filter-kind"
                value={kindFilter}
                onChange={(e) => {
                  setKindFilter(e.target.value as KindFilter);
                  setVisibleCount(PAGE_SIZE);
                }}
                className="min-h-11 w-full rounded-xl border border-border-strong bg-canvas px-3 text-sm font-medium text-ink"
              >
                <option value="all">{gd.filters.allKinds}</option>
                <option value="sms">{t.eventCard.kindLabels.sms}</option>
                <option value="call">{t.eventCard.kindLabels.call}</option>
                <option value="screen">{t.eventCard.kindLabels.screen}</option>
              </select>
            </div>

            <div className="space-y-1.5">
              <label
                htmlFor="filter-date-range"
                className="block text-xs font-bold uppercase tracking-wider text-ink-muted"
              >
                {gd.filters.dateRangeLabel}
              </label>
              <select
                id="filter-date-range"
                value={dateRangeFilter}
                onChange={(e) => {
                  setDateRangeFilter(e.target.value as DateRangeFilter);
                  setVisibleCount(PAGE_SIZE);
                }}
                className="min-h-11 w-full rounded-xl border border-border-strong bg-canvas px-3 text-sm font-medium text-ink"
              >
                <option value="all">{gd.filters.dateAll}</option>
                <option value="24h">{gd.filters.date24h}</option>
                <option value="7d">{gd.filters.date7d}</option>
                <option value="30d">{gd.filters.date30d}</option>
              </select>
            </div>
          </div>
        </section>

        {/* Feedback notifications */}
        {statusMessage && (
          <div
            role="status"
            className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-safe-border bg-safe-bg px-4 py-3 text-sm font-medium text-safe-fg"
          >
            <span>{statusMessage}</span>
            <button
              type="button"
              onClick={() => setStatusMessage(null)}
              className="text-xs font-bold underline cursor-pointer"
            >
              OK
            </button>
          </div>
        )}

        {actionError && (
          <div role="alert">
            <ErrorState title={gd.states.errorTitle} description={actionError} />
          </div>
        )}

        {/* 6. Loading, Error, Empty, or Feed */}
        {isLoadingView && (
          <div className="space-y-3">
            <p className="text-sm font-medium text-ink-secondary">
              {gd.states.loadingLabel}
            </p>
            <LoadingSkeleton rows={3} label={gd.states.loadingLabel} />
          </div>
        )}

        {!isLoadingView && isErrorView && (
          <ErrorState
            title={gd.states.errorTitle}
            description={gd.states.errorBody}
            action={
              <Button
                variant="primary"
                size="sm"
                onClick={() => {
                  void handleRetry();
                }}
              >
                {gd.states.retryButton}
              </Button>
            }
          />
        )}

        {!isLoadingView && !isErrorView && filteredEvents.length === 0 && (
          <EmptyState
            title={gd.states.emptyTitle}
            description={gd.states.emptyBody}
            action={
              (selectedMemberId !== "all" ||
                verdictFilter !== "all" ||
                scamTypeFilter !== "all" ||
                kindFilter !== "all" ||
                dateRangeFilter !== "all") && (
                <Button variant="outline" size="sm" onClick={resetAllFilters}>
                  {gd.filters.resetFilters}
                </Button>
              )
            }
          />
        )}

        {!isLoadingView && !isErrorView && visibleEvents.length > 0 && (
          <section aria-label="Flagged events feed" className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2 text-sm text-ink-muted">
              <p>
                {gd.pagination.showingPrefix} {visibleEvents.length}{" "}
                {gd.pagination.ofLabel} {filteredEvents.length}{" "}
                {gd.pagination.flaggedAlertsLabel}
              </p>
            </div>

            <div className="grid gap-5 md:grid-cols-2">
              {visibleEvents.map((evt) => (
                <GuardianEventCard
                  key={evt.id}
                  event={evt}
                  memberName={memberNameById.get(evt.member_id) ?? evt.member_id}
                  referenceNow={referenceNow}
                  onMarkSafe={handleMarkSafe}
                />
              ))}
            </div>

            {hasMore && (
              <div className="flex justify-center pt-2">
                <Button
                  variant="outline"
                  size="md"
                  onClick={() => setVisibleCount((prev) => prev + PAGE_SIZE)}
                >
                  {gd.pagination.loadMore} ({remainingCount}{" "}
                  {gd.pagination.remainingSuffix})
                </Button>
              </div>
            )}
          </section>
        )}

        {/* Small preview-state bar to test Loading & Error UI states cleanly */}
        <aside
          aria-label={gd.states.previewLabel}
          className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-dashed border-border-strong bg-surface-muted/50 px-4 py-3 text-xs"
        >
          <span className="font-bold uppercase tracking-wider text-ink-muted">
            {gd.states.previewLabel}
          </span>
          <div className="flex flex-wrap gap-2">
            {(
              [
                ["live", gd.states.previewNormal],
                ["loading", gd.states.previewLoading],
                ["error", gd.states.previewError],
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
