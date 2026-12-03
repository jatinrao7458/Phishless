"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { useLanguage } from "@/lib/i18n";
import type { AwarenessSectionId, ScamNewsItem, ScamTypeInfo } from "@/types";
import { DashboardShell, DashboardSidebar } from "@/components/layout";
import {
  ArrowRightIcon,
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
  EmptyState,
  InfoIcon,
  Input,
  SectionHeader,
  VerdictBadge,
} from "@/components/ui";

export interface TypesAndNewsViewProps {
  scamTypes: ScamTypeInfo[];
  newsItems: ScamNewsItem[];
}

type CategoryFilter = "all" | AwarenessSectionId;

export function TypesAndNewsView({
  scamTypes,
  newsItems,
}: TypesAndNewsViewProps) {
  const { language, t } = useLanguage();
  const tn = t.typesAndNews;

  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<CategoryFilter>("all");

  const filteredScamTypes = useMemo(() => {
    const q = query.trim().toLowerCase();
    return scamTypes.filter((item) => {
      if (category !== "all" && item.category !== category) {
        return false;
      }
      if (!q) return true;

      const haystack = [
        item.title_en,
        item.title_hi,
        item.summary_en,
        item.summary_hi,
        item.looks_like_en,
        item.looks_like_hi,
        ...item.red_flags_en,
        ...item.red_flags_hi,
      ]
        .join(" ")
        .toLowerCase();

      return haystack.includes(q);
    });
  }, [scamTypes, query, category]);

  function resetFilters() {
    setQuery("");
    setCategory("all");
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell sidebar={<DashboardSidebar activeId="types" />}>
        <SectionHeader
          badge={tn.badge}
          title={tn.title}
          subtitle={tn.subtitle}
        />

        {/* Search & Category Filter */}
        <Card elevated={false}>
          <CardContent className="space-y-4">
            <div className="flex flex-col gap-2 sm:flex-row sm:items-end">
              <div className="flex-1">
                <Input
                  id="scam-types-search"
                  label={tn.searchLabel}
                  type="search"
                  placeholder={tn.searchPlaceholder}
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                />
              </div>
              {query && (
                <Button
                  variant="secondary"
                  size="md"
                  onClick={() => setQuery("")}
                  className="shrink-0"
                >
                  {tn.clearSearch}
                </Button>
              )}
            </div>

            <div className="border-t border-border pt-4">
              <p className="mb-2 text-xs font-bold uppercase tracking-wider text-ink-muted">
                {tn.categoryLabel}
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    ["all", tn.categories.all],
                    ["messages", tn.categories.messages],
                    ["calls", tn.categories.calls],
                    ["links", tn.categories.links],
                  ] as const
                ).map(([value, label]) => (
                  <Button
                    key={value}
                    variant={category === value ? "primary" : "outline"}
                    size="sm"
                    aria-pressed={category === value}
                    onClick={() => setCategory(value)}
                  >
                    {label}
                  </Button>
                ))}
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Scam Types Grid */}
        {filteredScamTypes.length === 0 ? (
          <EmptyState
            title={tn.emptyTitle}
            description={tn.emptyBody}
            action={
              <Button variant="outline" size="sm" onClick={resetFilters}>
                {tn.resetButton}
              </Button>
            }
          />
        ) : (
          <div className="grid gap-5 md:grid-cols-2">
            {filteredScamTypes.map((scam) => {
              const title = language === "hi" ? scam.title_hi : scam.title_en;
              const summary =
                language === "hi" ? scam.summary_hi : scam.summary_en;
              const looksLike =
                language === "hi" ? scam.looks_like_hi : scam.looks_like_en;
              const flags =
                language === "hi" ? scam.red_flags_hi : scam.red_flags_en;

              const awarenessHref = `/awareness?section=${scam.awareness_section}#${scam.awareness_section}`;

              return (
                <Card key={scam.id} className="flex flex-col justify-between">
                  <div>
                    <CardHeader className="border-b border-border pb-4 space-y-2.5">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
                        <VerdictBadge verdict={scam.typical_verdict} />
                      </div>
                      <CardTitle className="pt-1">{title}</CardTitle>
                      <CardDescription>{summary}</CardDescription>
                    </CardHeader>

                    <CardContent className="pt-4 space-y-4">
                      <div className="rounded-xl border border-border bg-surface-muted/70 p-3.5">
                        <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                          {tn.looksLikeLabel}
                        </p>
                        <p className="mt-1 text-base leading-relaxed text-ink">
                          {looksLike}
                        </p>
                      </div>

                      <div>
                        <p className="mb-1.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
                          {tn.warningSignsLabel}
                        </p>
                        <div className="flex flex-wrap gap-2">
                          {flags.map((flag) => (
                            <Badge key={flag} tone="neutral">
                              {flag}
                            </Badge>
                          ))}
                        </div>
                      </div>
                    </CardContent>
                  </div>

                  <CardFooter>
                    <Link
                      href={awarenessHref}
                      className="inline-flex min-h-11 w-full items-center justify-between rounded-xl bg-brand px-4 py-2.5 text-sm font-semibold text-brand-fg shadow-xs transition-colors hover:bg-brand-hover"
                    >
                      <span>{tn.whatToDoButton}</span>
                      <ArrowRightIcon className="h-4 w-4 shrink-0" />
                    </Link>
                  </CardFooter>
                </Card>
              );
            })}
          </div>
        )}

        {/* Recent Scam News Section */}
        <section aria-labelledby="news-heading" className="space-y-4 pt-4">
          <SectionHeader
            headingId="news-heading"
            badge={t.illustrativeLabel}
            title={tn.newsHeading}
            subtitle={tn.newsSubtitle}
          />

          <div
            role="note"
            className="flex items-start gap-2.5 rounded-2xl border border-dashed border-border-strong bg-surface-muted/60 px-4 py-3 text-sm text-ink-secondary"
          >
            <InfoIcon className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
            <span>{tn.newsPlaceholderNote}</span>
          </div>

          {newsItems.length === 0 ? (
            <EmptyState
              title={tn.emptyTitle}
              description={tn.emptyBody}
            />
          ) : (
            <div className="space-y-4">
              {newsItems.map((item) => {
                const title = language === "hi" ? item.title_hi : item.title_en;
                const summary =
                  language === "hi" ? item.summary_hi : item.summary_en;
                const sourceName =
                  language === "hi" ? item.source_name_hi : item.source_name_en;

                return (
                  <Card key={item.id} elevated={false}>
                    <CardHeader>
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
                        <time
                          dateTime={item.published_date}
                          className="text-xs font-semibold text-ink-muted"
                        >
                          {item.published_date}
                        </time>
                      </div>
                      <CardTitle className="pt-1 text-lg">{title}</CardTitle>
                      <p className="text-xs font-semibold text-brand">
                        {sourceName}
                      </p>
                    </CardHeader>
                    <CardContent>
                      <p className="text-base leading-relaxed text-ink-secondary">
                        {summary}
                      </p>
                    </CardContent>
                    <CardFooter>
                      <a
                        href={item.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex min-h-10 items-center gap-2 rounded-xl border border-border-strong bg-surface-muted px-4 py-2 text-sm font-semibold text-ink hover:bg-surface-subtle"
                      >
                        <span>{tn.newsReadMore}</span>
                        <ArrowRightIcon className="h-4 w-4 shrink-0" />
                      </a>
                    </CardFooter>
                  </Card>
                );
              })}
            </div>
          )}
        </section>
      </DashboardShell>
    </div>
  );
}
