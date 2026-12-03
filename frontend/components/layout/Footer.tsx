"use client";

import { useLanguage } from "@/lib/i18n";
import { LockIcon, ShieldBrandIcon } from "@/components/ui";

export function Footer() {
  const { t } = useLanguage();

  return (
    <footer className="mt-auto border-t border-border bg-surface-muted/75">
      <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <div className="grid gap-8 md:grid-cols-12">
          <div className="space-y-2.5 md:col-span-4">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand text-brand-fg">
                <ShieldBrandIcon className="h-5 w-5" />
              </span>
              <span className="text-lg font-bold text-ink">{t.brandName}</span>
            </div>
            <p className="text-sm text-ink-secondary">{t.brandTagline}</p>
            <p className="inline-flex items-center gap-1.5 text-xs font-medium text-ink-muted">
              <LockIcon className="h-3.5 w-3.5 shrink-0" />
              <span>{t.illustrativeLabel}</span>
            </p>
          </div>

          <div className="md:col-span-8">
            <h2 className="mb-3 text-xs font-bold uppercase tracking-wider text-ink-muted">
              {t.footer.promisesHeading}
            </h2>
            <ul className="space-y-2 text-sm leading-relaxed text-ink-secondary">
              <li>{t.footer.warnOnlyRule}</li>
              <li>{t.footer.privacyRule}</li>
              <li>{t.footer.consentRule}</li>
            </ul>
          </div>
        </div>

        <div className="mt-8 flex flex-col gap-3 border-t border-border pt-5 text-sm text-ink-secondary sm:flex-row sm:items-center sm:justify-between">
          <p className="font-semibold text-ink">
            {t.footer.reportCybercrimePrefix}{" "}
            <a
              href="https://cybercrime.gov.in"
              target="_blank"
              rel="noopener noreferrer"
              className="text-brand underline underline-offset-4 hover:text-brand-hover"
            >
              cybercrime.gov.in
            </a>
            , {t.footer.reportCybercrimeHelpline}
          </p>
          <p className="text-xs text-ink-muted">{t.footer.prototypeNote}</p>
        </div>
      </div>
    </footer>
  );
}
