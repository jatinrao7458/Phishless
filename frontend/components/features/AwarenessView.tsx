"use client";

import { useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { useLanguage } from "@/lib/i18n";
import type { AwarenessSectionId } from "@/types";
import { DashboardShell, DashboardSidebar } from "@/components/layout";
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  SafeIcon,
  ScamIcon,
  SectionHeader,
} from "@/components/ui";

type ActiveTab = "all" | AwarenessSectionId;

function parseSectionParam(value: string | null): AwarenessSectionId | null {
  if (value === "messages" || value === "calls" || value === "links") {
    return value;
  }
  return null;
}

export function AwarenessView() {
  const searchParams = useSearchParams();
  const { t } = useLanguage();
  const ap = t.awarenessPage;

  const sectionFromQuery = parseSectionParam(searchParams.get("section"));
  const [selectedTab, setSelectedTab] = useState<ActiveTab>("all");

  useEffect(() => {
    const hashRaw =
      typeof window !== "undefined"
        ? window.location.hash.replace("#", "")
        : "";
    const target =
      sectionFromQuery ?? parseSectionParam(hashRaw);

    if (target) {
      const element = document.getElementById(target);
      if (element) {
        element.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    }
  }, [sectionFromQuery]);

  const highlightedSection =
    selectedTab !== "all" ? selectedTab : sectionFromQuery;

  const visibleSections =
    selectedTab === "all"
      ? ap.sections
      : ap.sections.filter((section) => section.id === selectedTab);

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell sidebar={<DashboardSidebar activeId="awareness" />}>
        <SectionHeader
          badge={ap.badge}
          title={ap.title}
          subtitle={ap.subtitle}
          action={
            <Button
              variant="outline"
              size="md"
              onClick={() => window.print()}
              className="no-print"
            >
              {ap.printButton}
            </Button>
          }
        />

        {/* Quick tabs / deep-link switcher */}
        <div className="no-print rounded-2xl border border-border bg-surface p-4 shadow-[var(--shadow-card)]">
          <p className="mb-2.5 text-xs font-bold uppercase tracking-wider text-ink-muted">
            {ap.jumpLabel}
          </p>
          <div className="flex flex-wrap gap-2" role="tablist" aria-label={ap.jumpLabel}>
            {(
              [
                ["all", ap.sectionTabs.all],
                ["messages", ap.sectionTabs.messages],
                ["calls", ap.sectionTabs.calls],
                ["links", ap.sectionTabs.links],
              ] as const
            ).map(([tabId, label]) => (
              <Button
                key={tabId}
                role="tab"
                aria-selected={selectedTab === tabId}
                variant={selectedTab === tabId ? "primary" : "outline"}
                size="sm"
                onClick={() => {
                  setSelectedTab(tabId);
                }}
              >
                {label}
              </Button>
            ))}
          </div>
        </div>

        {/* 3 Step-by-Step Sections: Messages, Calls, Links */}
        <div className="space-y-6">
          {visibleSections.map((section) => {
            const isHighlighted = highlightedSection === section.id;
            return (
              <section
                key={section.id}
                id={section.id}
                aria-labelledby={`heading-${section.id}`}
                className="scroll-mt-24"
              >
                <Card
                  className={`print-card transition-colors ${
                    isHighlighted ? "border-2 border-brand" : ""
                  }`}
                >
                  <CardHeader className="border-b border-border pb-4">
                    <CardTitle className="text-2xl">
                      <span id={`heading-${section.id}`}>{section.title}</span>
                    </CardTitle>
                    <CardDescription>{section.subtitle}</CardDescription>
                  </CardHeader>

                  <CardContent className="pt-4 space-y-5">
                    <ol className="space-y-3">
                      {section.steps.map((step, index) => (
                        <li
                          key={step}
                          className="flex items-start gap-3 rounded-xl border border-border bg-canvas/75 p-3.5"
                        >
                          <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-brand text-xs font-bold text-brand-fg">
                            {index + 1}
                          </span>
                          <p className="text-base leading-relaxed text-ink">
                            {step}
                          </p>
                        </li>
                      ))}
                    </ol>

                    <div className="flex flex-wrap items-center gap-3 rounded-xl border border-scam-border bg-scam-bg/40 px-4 py-3 text-sm">
                      <a
                        href="https://cybercrime.gov.in"
                        target="_blank"
                        rel="noopener noreferrer"
                        className="font-bold text-brand underline underline-offset-4 hover:text-brand-hover"
                      >
                        {ap.reportLabel}
                      </a>
                      <span className="font-semibold text-ink">
                        · {ap.helplineLabel}
                      </span>
                    </div>
                  </CardContent>
                </Card>
              </section>
            );
          })}
        </div>

        {/* Family Code-Word Explainer Card */}
        <Card className="print-card border-brand/25 bg-brand-soft/45">
          <CardHeader>
            <Badge tone="brand">{ap.codeWordCard.badge}</Badge>
            <CardTitle className="pt-1 text-2xl">
              {ap.codeWordCard.title}
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="rounded-xl border border-border bg-surface p-4">
              <h3 className="text-base font-bold text-ink">
                {ap.codeWordCard.whatItIsTitle}
              </h3>
              <p className="mt-1 text-base leading-relaxed text-ink-secondary">
                {ap.codeWordCard.whatItIsBody}
              </p>
            </div>

            <div className="rounded-xl border border-border bg-surface p-4">
              <h3 className="text-base font-bold text-ink">
                {ap.codeWordCard.howToSetTitle}
              </h3>
              <ol className="mt-2 list-decimal space-y-1.5 pl-5 text-base leading-relaxed text-ink-secondary">
                {ap.codeWordCard.howToSetSteps.map((step) => (
                  <li key={step}>{step}</li>
                ))}
              </ol>
            </div>
          </CardContent>
        </Card>

        {/* Printable Do & Don't Checklist */}
        <section aria-labelledby="do-dont-heading" className="space-y-4">
          <SectionHeader
            headingId="do-dont-heading"
            title={ap.doDontHeading}
            subtitle={ap.doDontSubtitle}
          />

          <div className="grid gap-5 md:grid-cols-2">
            <Card className="print-card border-safe-border bg-safe-bg/45">
              <CardHeader>
                <div className="flex items-center gap-2 text-safe-fg">
                  <SafeIcon className="h-5 w-5" />
                  <CardTitle className="text-safe-fg">{ap.doHeading}</CardTitle>
                </div>
              </CardHeader>
              <CardContent>
                <ul className="space-y-2.5 text-base leading-relaxed text-ink">
                  {ap.doList.map((item) => (
                    <li key={item} className="flex items-start gap-2.5">
                      <SafeIcon className="mt-1 h-4 w-4 shrink-0 text-safe-fg" />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </CardContent>
            </Card>

            <Card className="print-card border-scam-border bg-scam-bg/45">
              <CardHeader>
                <div className="flex items-center gap-2 text-scam-fg">
                  <ScamIcon className="h-5 w-5" />
                  <CardTitle className="text-scam-fg">
                    {ap.dontHeading}
                  </CardTitle>
                </div>
              </CardHeader>
              <CardContent>
                <ul className="space-y-2.5 text-base leading-relaxed text-ink">
                  {ap.dontList.map((item) => (
                    <li key={item} className="flex items-start gap-2.5">
                      <ScamIcon className="mt-1 h-4 w-4 shrink-0 text-scam-fg" />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </CardContent>
            </Card>
          </div>
        </section>
      </DashboardShell>
    </div>
  );
}
