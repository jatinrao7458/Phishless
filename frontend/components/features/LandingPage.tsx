"use client";

import Link from "next/link";
import { useLanguage } from "@/lib/i18n";
import type { ScamEvent } from "@/types";
import {
  ArrowRightIcon,
  Badge,
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
  EmptyState,
  InfoIcon,
  LockIcon,
  SafeIcon,
  SectionHeader,
  VerdictBadge,
} from "@/components/ui";

export interface LandingPageProps {
  sampleEvent: ScamEvent | null;
}

const linkBtnPrimary =
  "inline-flex min-h-12 items-center justify-center gap-2.5 rounded-xl bg-brand px-6 py-3 text-base font-semibold text-brand-fg shadow-xs transition-colors hover:bg-brand-hover";

const linkBtnOutline =
  "inline-flex min-h-12 items-center justify-center gap-2 rounded-xl border border-border-strong bg-surface px-6 py-3 text-base font-semibold text-ink transition-colors hover:bg-surface-muted";

function formatSampleTime(iso: string, locale: "en" | "hi"): string {
  try {
    return new Intl.DateTimeFormat(locale === "hi" ? "hi-IN" : "en-IN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

export function LandingPage({ sampleEvent }: LandingPageProps) {
  const { language, t } = useLanguage();
  const L = t.landing;

  const explanation = sampleEvent
    ? language === "hi"
      ? sampleEvent.explanation_hi
      : sampleEvent.explanation_en
    : "";
  const confidencePercent = sampleEvent
    ? Math.round(sampleEvent.confidence * 100)
    : 0;

  return (
    <div className="space-y-16 pb-16 sm:space-y-20 sm:pb-20">
      {/* 1. Hero */}
      <section className="mx-auto max-w-6xl px-4 pt-8 sm:px-6 sm:pt-12 lg:pt-16">
        <div className="grid items-start gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="animate-fade-up space-y-6 lg:col-span-6 lg:pt-3">
            <Badge tone="brand">{L.heroBadge}</Badge>

            <h1 className="text-3xl font-extrabold tracking-tight text-ink sm:text-4xl lg:text-[2.75rem] lg:leading-[1.15]">
              {L.heroHeadline}
            </h1>

            <p className="max-w-xl text-lg leading-relaxed text-ink-secondary">
              {L.heroSubheadline}
            </p>

            <div className="flex flex-wrap items-center gap-3 pt-1">
              <Link href="/login" className={linkBtnPrimary}>
                <span>{L.getStartedCta}</span>
                <ArrowRightIcon className="h-4 w-4" />
              </Link>
              <a href="#how-it-works" className={linkBtnOutline}>
                {L.howItWorksCta}
              </a>
            </div>
          </div>

          {/* Privacy-safe flagged alert card (NO message text, labeled illustrative) */}
          <div className="animate-fade-up lg:col-span-6">
            {!sampleEvent ? (
              <EmptyState
                title={t.preview.emptyTitle}
                description={t.preview.emptyBody}
              />
            ) : (
              <Card className="border-border-strong">
                <CardHeader className="border-b border-border pb-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
                      <Badge tone="neutral">
                        {t.eventCard.kindLabels[sampleEvent.kind]}
                      </Badge>
                    </div>
                    <VerdictBadge verdict={sampleEvent.verdict} />
                  </div>

                  <p className="pt-2 text-xs font-bold uppercase tracking-wider text-ink-muted">
                    {L.heroCardTitle}
                  </p>
                  <CardTitle>{sampleEvent.scam_type}</CardTitle>
                  <CardDescription className="text-sm">
                    {t.eventCard.senderLabel}:{" "}
                    <span className="font-mono text-xs font-semibold text-ink">
                      {sampleEvent.sender_hash}
                    </span>{" "}
                    · {formatSampleTime(sampleEvent.created_at, language)}
                  </CardDescription>
                </CardHeader>

                <CardContent className="pt-4 space-y-4">
                  <p className="text-sm font-semibold text-ink-secondary">
                    {t.eventCard.confidenceLabel}:{" "}
                    <span className="font-bold text-ink">
                      {confidencePercent}%
                    </span>
                  </p>

                  <div>
                    <p className="mb-1.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
                      {t.eventCard.redFlagsLabel}
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {sampleEvent.red_flags.map((flag) => (
                        <Badge key={flag} tone="neutral">
                          {flag}
                        </Badge>
                      ))}
                    </div>
                  </div>

                  <div className="rounded-xl border border-brand/25 bg-brand-soft/60 p-4">
                    <p className="text-xs font-bold uppercase tracking-wider text-brand">
                      {t.eventCard.explanationLabel}
                    </p>
                    <p className="mt-1.5 text-base leading-relaxed text-ink">
                      {explanation}
                    </p>
                  </div>

                  <p className="flex items-start gap-2 text-xs leading-relaxed text-ink-muted">
                    <LockIcon className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                    <span>{L.heroCardNoTextNote}</span>
                  </p>
                </CardContent>
              </Card>
            )}
          </div>
        </div>
      </section>

      {/* 2. The Problem (Story-style, zero invented statistics) */}
      <section
        aria-labelledby="problem-heading"
        className="border-y border-border bg-surface-muted/60 py-14 sm:py-16"
      >
        <div className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6">
          <SectionHeader
            headingId="problem-heading"
            badge={L.problemBadge}
            title={L.problemHeading}
          />

          <div className="grid gap-6 lg:grid-cols-12">
            <div className="space-y-4 text-base leading-relaxed text-ink-secondary sm:text-lg lg:col-span-8">
              <p>{L.problemStoryParagraph1}</p>
              <p>{L.problemStoryParagraph2}</p>
            </div>

            <div className="lg:col-span-4">
              <div
                role="note"
                className="flex h-full items-start gap-3 rounded-2xl border border-dashed border-border-strong bg-surface p-5 text-sm"
              >
                <InfoIcon className="mt-0.5 h-5 w-5 shrink-0 text-brand" />
                <div className="space-y-1">
                  <p className="font-bold text-ink">
                    {L.problemStatPlaceholderLabel}
                  </p>
                  <p className="leading-relaxed text-ink-secondary">
                    {L.problemStatPlaceholderText}
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 3. How It Works (4 steps) */}
      <section
        id="how-it-works"
        aria-labelledby="how-heading"
        className="mx-auto max-w-6xl space-y-8 px-4 sm:px-6"
      >
        <SectionHeader
          headingId="how-heading"
          badge={L.howItWorksBadge}
          title={L.howItWorksHeading}
          subtitle={L.howItWorksSubtitle}
        />

        <ol className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {L.steps.map((step) => (
            <li
              key={step.number}
              className="flex flex-col rounded-2xl border border-border bg-surface p-5 shadow-[var(--shadow-card)]"
            >
              <span className="inline-flex w-fit rounded-full bg-brand px-3 py-1 font-mono text-xs font-bold text-brand-fg">
                {step.number}
              </span>
              <h3 className="mt-4 text-lg font-bold text-ink">{step.title}</h3>
              <p className="mt-2 text-base leading-relaxed text-ink-secondary">
                {step.description}
              </p>
            </li>
          ))}
        </ol>
      </section>

      {/* 4. For Whom */}
      <section
        aria-labelledby="for-whom-heading"
        className="mx-auto max-w-6xl space-y-8 px-4 sm:px-6"
      >
        <SectionHeader
          headingId="for-whom-heading"
          badge={L.forWhomBadge}
          title={L.forWhomHeading}
          subtitle={L.forWhomSubtitle}
        />

        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {L.audiences.map((audience) => (
            <Card key={audience.id} elevated={false}>
              <CardHeader>
                <CardTitle className="text-lg">{audience.title}</CardTitle>
              </CardHeader>
              <CardContent>
                <p className="text-base leading-relaxed text-ink-secondary">
                  {audience.description}
                </p>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* 5. Privacy and Trust Promise */}
      <section
        aria-labelledby="trust-heading"
        className="mx-auto max-w-6xl px-4 sm:px-6"
      >
        <div className="rounded-3xl border border-border bg-surface p-6 shadow-[var(--shadow-card)] sm:p-10 space-y-8">
          <SectionHeader
            headingId="trust-heading"
            badge={L.trustBadge}
            title={L.trustHeading}
            subtitle={L.trustSubtitle}
          />

          <ul className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {L.trustPromises.map((promise) => (
              <li
                key={promise.id}
                className="flex items-start gap-3 rounded-2xl border border-border bg-canvas/75 p-4"
              >
                <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-safe-bg text-safe-fg border border-safe-border">
                  <SafeIcon className="h-4 w-4" />
                </span>
                <div>
                  <h3 className="text-base font-bold text-ink">
                    {promise.title}
                  </h3>
                  <p className="mt-1 text-sm leading-relaxed text-ink-secondary">
                    {promise.description}
                  </p>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </section>

      {/* 6. What You Will Find Inside */}
      <section
        aria-labelledby="inside-heading"
        className="mx-auto max-w-6xl space-y-8 px-4 sm:px-6"
      >
        <SectionHeader
          headingId="inside-heading"
          badge={L.insideBadge}
          title={L.insideHeading}
          subtitle={L.insideSubtitle}
        />

        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {L.insideCards.map((item) => (
            <Card key={item.id} className="flex flex-col justify-between">
              <div>
                <CardHeader>
                  <CardTitle className="text-lg">{item.title}</CardTitle>
                  <CardDescription>{item.description}</CardDescription>
                </CardHeader>
              </div>
              <CardFooter>
                <Link
                  href={item.href}
                  className="inline-flex min-h-10 w-full items-center justify-between rounded-xl border border-border-strong bg-surface-muted px-4 py-2 text-sm font-semibold text-ink transition-colors hover:bg-surface-subtle"
                >
                  <span>{item.linkLabel}</span>
                  <ArrowRightIcon className="h-4 w-4 shrink-0" />
                </Link>
              </CardFooter>
            </Card>
          ))}
        </div>
      </section>

      {/* 7. Final Call to Action */}
      <section
        aria-labelledby="final-cta-heading"
        className="mx-auto max-w-6xl px-4 sm:px-6"
      >
        <div className="rounded-3xl border border-brand/25 bg-brand-soft/65 p-6 sm:p-10">
          <div className="flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
            <div className="max-w-2xl space-y-2">
              <h2
                id="final-cta-heading"
                className="text-2xl font-bold tracking-tight text-ink sm:text-3xl"
              >
                {L.finalCtaHeading}
              </h2>
              <p className="text-base leading-relaxed text-ink-secondary sm:text-lg">
                {L.finalCtaBody}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-3 shrink-0">
              <Link href="/login" className={linkBtnPrimary}>
                <span>{L.getStartedCta}</span>
                <ArrowRightIcon className="h-4 w-4" />
              </Link>
              <a href="#how-it-works" className={linkBtnOutline}>
                {L.howItWorksCta}
              </a>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
