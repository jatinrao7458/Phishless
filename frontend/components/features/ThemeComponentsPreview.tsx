"use client";

import { useState } from "react";
import { useLanguage } from "@/lib/i18n";
import type { FamilyLink, Profile, ScamEvent } from "@/types";
import { DashboardShell, Sidebar } from "@/components/layout";
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  EmptyState,
  ErrorState,
  Input,
  LoadingSkeleton,
  SectionHeader,
  VerdictBadge,
} from "@/components/ui";

export interface ThemeComponentsPreviewProps {
  members: Profile[];
  links: FamilyLink[];
  events: ScamEvent[];
}

function formatEventTime(isoString: string, locale: "en" | "hi"): string {
  try {
    return new Intl.DateTimeFormat(locale === "hi" ? "hi-IN" : "en-IN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(isoString));
  } catch {
    return isoString;
  }
}

export function ThemeComponentsPreview({
  members,
  links,
  events,
}: ThemeComponentsPreviewProps) {
  const { language, t, setLanguage } = useLanguage();
  const [buttonMessage, setButtonMessage] = useState<string | null>(null);
  const [sampleCode, setSampleCode] = useState("");

  const memberNameById = new Map(members.map((m) => [m.id, m.name]));
  const activeCount = links.filter((l) => l.status === "active").length;
  const revokedCount = links.filter((l) => l.status === "revoked").length;

  const swatches = [
    { name: "Canvas", hex: "#faf7f2", boxClass: "bg-canvas border border-border" },
    { name: "Surface", hex: "#ffffff", boxClass: "bg-surface border border-border" },
    { name: "Brand", hex: "#1b4965", boxClass: "bg-brand" },
    { name: "Safe", hex: "#166534", boxClass: "bg-safe-bg border border-safe-border" },
    { name: "Suspicious", hex: "#92400e", boxClass: "bg-suspicious-bg border border-suspicious-border" },
    { name: "Likely scam", hex: "#991b1b", boxClass: "bg-scam-bg border border-scam-border" },
  ];

  return (
    <div className="mx-auto max-w-6xl space-y-12 px-4 py-8 sm:px-6 sm:py-12">
      {/* Intro + Live English / Hindi Switcher */}
      <header className="space-y-4">
        <div className="flex flex-wrap items-center gap-2">
          <Badge tone="brand">{t.preview.badge}</Badge>
          <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
        </div>

        <h1 className="text-3xl font-extrabold tracking-tight text-ink sm:text-4xl">
          {t.preview.title}
        </h1>
        <p className="max-w-3xl text-lg leading-relaxed text-ink-secondary">
          {t.preview.subtitle}
        </p>

        <Card elevated={false} className="border-brand/25 bg-brand-soft/60">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div className="space-y-1">
              <p className="text-base font-bold text-ink">
                {t.preview.langBannerTitle}
              </p>
              <p className="text-sm text-ink-secondary">
                {t.preview.langBannerBody}
              </p>
            </div>
            <div className="flex shrink-0 gap-2">
              <Button
                variant={language === "en" ? "primary" : "outline"}
                size="sm"
                onClick={() => setLanguage("en")}
              >
                {t.languageNames.en}
              </Button>
              <Button
                variant={language === "hi" ? "primary" : "outline"}
                size="sm"
                onClick={() => setLanguage("hi")}
              >
                {t.languageNames.hi}
              </Button>
            </div>
          </div>
        </Card>
      </header>

      {/* 1. Theme Tokens & Typography */}
      <section aria-labelledby="tokens-heading" className="space-y-5">
        <SectionHeader
          headingId="tokens-heading"
          title={t.preview.tokensSectionTitle}
          subtitle={t.preview.tokensSectionSubtitle}
        />

        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>{t.preview.colorsLabel}</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
                {swatches.map((swatch) => (
                  <div
                    key={swatch.name}
                    className="rounded-xl border border-border bg-canvas/70 p-3 space-y-2"
                  >
                    <div className={`h-10 w-full rounded-lg ${swatch.boxClass}`} />
                    <div>
                      <p className="text-sm font-bold text-ink">{swatch.name}</p>
                      <p className="font-mono text-xs text-ink-muted">
                        {swatch.hex}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>{t.preview.typographyLabel}</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              <p className="text-3xl font-extrabold tracking-tight text-ink">
                Heading XL · 30px
              </p>
              <p className="text-2xl font-bold text-ink">
                Section Title · 24px
              </p>
              <p className="text-lg font-semibold text-ink">
                Card Title · 18px
              </p>
              <p className="text-base text-ink-secondary">
                Body text · 16px (1.65 line-height for effortless reading)
              </p>
              <p className="font-mono text-sm text-ink-muted">
                Sender #A3F9 · Monospace hash label
              </p>
            </CardContent>
          </Card>
        </div>
      </section>

      {/* 2. Buttons & Form Input */}
      <section aria-labelledby="buttons-heading" className="space-y-5">
        <SectionHeader
          headingId="buttons-heading"
          title={t.preview.buttonsSectionTitle}
          subtitle={t.preview.buttonsSectionSubtitle}
        />

        <Card>
          <CardContent className="space-y-6">
            <div className="flex flex-wrap items-center gap-3">
              <Button
                variant="primary"
                onClick={() => setButtonMessage(t.preview.clickedFeedback)}
              >
                {t.preview.primaryBtn}
              </Button>
              <Button
                variant="secondary"
                onClick={() => setButtonMessage(t.preview.clickedFeedback)}
              >
                {t.preview.secondaryBtn}
              </Button>
              <Button
                variant="outline"
                onClick={() => setButtonMessage(t.preview.clickedFeedback)}
              >
                {t.preview.outlineBtn}
              </Button>
              <Button
                variant="ghost"
                onClick={() => setButtonMessage(null)}
              >
                {t.preview.ghostBtn}
              </Button>
              <Button variant="outline" disabled>
                {t.preview.disabledBtn}
              </Button>
            </div>

            {buttonMessage && (
              <p role="status" className="text-sm font-semibold text-brand">
                {buttonMessage}
              </p>
            )}

            <div className="max-w-md border-t border-border pt-5">
              <Input
                id="preview-family-code"
                label={t.preview.inputLabel}
                placeholder={t.preview.inputPlaceholder}
                hint={t.preview.inputHint}
                value={sampleCode}
                onChange={(e) => setSampleCode(e.target.value)}
                inputMode="numeric"
                maxLength={6}
              />
            </div>
          </CardContent>
        </Card>
      </section>

      {/* 3. Verdict Badges */}
      <section aria-labelledby="verdicts-heading" className="space-y-5">
        <SectionHeader
          headingId="verdicts-heading"
          title={t.preview.verdictsSectionTitle}
          subtitle={t.preview.verdictsSectionSubtitle}
        />

        <div className="grid gap-4 md:grid-cols-3">
          {(["safe", "suspicious", "scam"] as const).map((verdict) => (
            <Card key={verdict} elevated={false}>
              <CardHeader>
                <VerdictBadge verdict={verdict} />
              </CardHeader>
              <CardContent>
                <p className="text-base text-ink-secondary">
                  {t.verdicts[verdict].description}
                </p>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* 4. Privacy-Safe ScamEvent Cards */}
      <section aria-labelledby="events-heading" className="space-y-5">
        <SectionHeader
          headingId="events-heading"
          title={t.preview.privacyEventSectionTitle}
          subtitle={t.preview.privacyEventSectionSubtitle}
        />

        <div className="grid gap-5 md:grid-cols-2">
          {events.map((evt) => {
            const memberName = memberNameById.get(evt.member_id) ?? evt.member_id;
            const explanation =
              language === "hi" ? evt.explanation_hi : evt.explanation_en;
            const confidencePct = Math.round(evt.confidence * 100);

            return (
              <Card key={evt.id}>
                <CardHeader className="border-b border-border pb-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge tone="illustrative">{t.illustrativeLabel}</Badge>
                      <Badge tone="neutral">
                        {t.eventCard.kindLabels[evt.kind]}
                      </Badge>
                    </div>
                    <VerdictBadge verdict={evt.verdict} />
                  </div>

                  <CardTitle className="pt-2">{evt.scam_type}</CardTitle>
                  <CardDescription className="text-sm">
                    <strong>{memberName}</strong> · {t.eventCard.senderLabel}:{" "}
                    <span className="font-mono text-xs font-semibold text-ink">
                      {evt.sender_hash}
                    </span>{" "}
                    · {formatEventTime(evt.created_at, language)}
                  </CardDescription>
                </CardHeader>

                <CardContent className="pt-4 space-y-3">
                  <p className="text-sm font-semibold text-ink-secondary">
                    {t.eventCard.confidenceLabel}:{" "}
                    <span className="font-bold text-ink">{confidencePct}%</span>
                  </p>

                  {evt.red_flags.length > 0 && (
                    <div>
                      <p className="mb-1.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
                        {t.eventCard.redFlagsLabel}
                      </p>
                      <div className="flex flex-wrap gap-2">
                        {evt.red_flags.map((flag) => (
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
                </CardContent>
              </Card>
            );
          })}
        </div>
      </section>

      {/* 5. Consent Gate Proof */}
      <section aria-labelledby="consent-heading" className="space-y-5">
        <SectionHeader
          headingId="consent-heading"
          title={t.preview.consentSectionTitle}
          subtitle={t.preview.consentSectionSubtitle}
        />

        <Card elevated={false}>
          <CardContent className="space-y-3">
            <div className="flex flex-wrap gap-4 text-base">
              <p>
                {t.preview.activeLinksLabel}:{" "}
                <strong className="text-safe-fg">{activeCount}</strong>
              </p>
              <p>
                {t.preview.revokedLinksLabel}:{" "}
                <strong className="text-scam-fg">{revokedCount}</strong>
              </p>
            </div>
            <p className="text-sm text-ink-secondary">
              {t.preview.consentNotice}
            </p>
          </CardContent>
        </Card>
      </section>

      {/* 6. Shared UI States */}
      <section aria-labelledby="states-heading" className="space-y-5">
        <SectionHeader
          headingId="states-heading"
          title={t.preview.statesSectionTitle}
          subtitle={t.preview.statesSectionSubtitle}
        />

        <div className="grid gap-6 lg:grid-cols-3">
          <EmptyState
            title={t.preview.emptyTitle}
            description={t.preview.emptyBody}
            action={
              <Button
                variant="outline"
                size="sm"
                onClick={() => setButtonMessage(t.preview.clickedFeedback)}
              >
                {t.preview.emptyAction}
              </Button>
            }
          />

          <div className="space-y-2">
            <p className="text-sm font-bold text-ink-secondary">
              {t.preview.loadingTitle}
            </p>
            <LoadingSkeleton rows={2} label={t.preview.loadingTitle} />
          </div>

          <ErrorState
            title={t.preview.errorTitle}
            description={t.preview.errorBody}
            action={
              <Button
                variant="primary"
                size="sm"
                onClick={() => setButtonMessage(t.preview.clickedFeedback)}
              >
                {t.preview.errorRetry}
              </Button>
            }
          />
        </div>
      </section>

      {/* 7. DashboardShell & Sidebar Preview */}
      <section aria-labelledby="shell-heading" className="space-y-5">
        <SectionHeader
          headingId="shell-heading"
          title={t.preview.shellSectionTitle}
          subtitle={t.preview.shellSectionSubtitle}
        />

        <DashboardShell
          sidebar={
            <Sidebar
              title={t.preview.sidebarSampleTitle}
              items={[
                {
                  id: "s1",
                  label: t.preview.sidebarSampleItems[0],
                  active: true,
                  badge: String(events.length),
                },
                {
                  id: "s2",
                  label: t.preview.sidebarSampleItems[1],
                },
                {
                  id: "s3",
                  label: t.preview.sidebarSampleItems[2],
                },
              ]}
            />
          }
        >
          <Card elevated={false}>
            <CardHeader>
              <CardTitle>{t.preview.sidebarSampleItems[0]}</CardTitle>
              <CardDescription>
                {t.preview.shellSectionSubtitle}
              </CardDescription>
            </CardHeader>
          </Card>
        </DashboardShell>
      </section>
    </div>
  );
}
