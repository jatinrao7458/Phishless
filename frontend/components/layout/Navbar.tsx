"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { getDashboardPathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/auth/AuthProvider";
import { useLanguage } from "@/lib/i18n";
import {
  Badge,
  Button,
  CloseIcon,
  LanguageGlobeIcon,
  MenuIcon,
  ShieldBrandIcon,
} from "@/components/ui";

export function Navbar() {
  const pathname = usePathname();
  const router = useRouter();
  const { language, t, toggleLanguage } = useLanguage();
  const { profile, loading, signOut } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);

  const nextLanguageLabel =
    language === "en" ? t.languageNames.hi : t.languageNames.en;

  const dashboardHref = profile
    ? getDashboardPathForRole(profile.role)
    : "/login";

  async function handleSignOut() {
    await signOut();
    setMobileOpen(false);
    router.push("/login");
  }

  return (
    <header className="sticky top-0 z-40 border-b border-border bg-surface/95 backdrop-blur-sm">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-3 focus:z-50 focus:rounded-lg focus:bg-brand focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-brand-fg"
      >
        {t.skipToContent}
      </a>

      <div className="mx-auto flex max-w-6xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <Link
          href="/"
          className="flex min-w-0 items-center gap-2.5 rounded-xl py-1 pr-2 text-ink hover:opacity-90"
        >
          <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand text-brand-fg shadow-xs">
            <ShieldBrandIcon className="h-5 w-5" />
          </span>
          <span className="flex min-w-0 flex-col leading-tight">
            <span className="truncate text-lg font-bold tracking-tight text-ink">
              {t.brandName}
            </span>
            <span className="hidden truncate text-xs font-medium text-ink-muted sm:block">
              {t.brandTagline}
            </span>
          </span>
        </Link>

        {/* Desktop navigation */}
        <nav
          aria-label={t.nav.ariaLabel}
          className="hidden items-center gap-2 md:flex"
        >
          <Link
            href="/"
            aria-current={pathname === "/" ? "page" : undefined}
            className={`rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
              pathname === "/"
                ? "bg-brand-soft text-brand"
                : "text-ink-secondary hover:bg-surface-muted hover:text-ink"
            }`}
          >
            {t.nav.previewLink}
          </Link>

          {profile && (
            <Link
              href={dashboardHref}
              aria-current={
                pathname.startsWith("/dashboard") ? "page" : undefined
              }
              className={`rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
                pathname.startsWith("/dashboard")
                  ? "bg-brand-soft text-brand"
                  : "text-ink-secondary hover:bg-surface-muted hover:text-ink"
              }`}
            >
              {t.nav.dashboardLink}
            </Link>
          )}
        </nav>

        <div className="flex shrink-0 items-center gap-2">
          <button
            type="button"
            onClick={toggleLanguage}
            aria-label={`${t.languageSwitchLabel}: ${nextLanguageLabel}`}
            className="inline-flex min-h-10 items-center gap-1.5 rounded-xl border border-border-strong bg-surface px-2.5 py-1.5 text-sm font-semibold text-ink transition-colors hover:bg-surface-muted sm:gap-2 sm:px-3.5 cursor-pointer"
          >
            <LanguageGlobeIcon className="h-4 w-4 shrink-0 text-brand" />
            <span className="hidden sm:inline">
              {t.languageNames.en} / {t.languageNames.hi}
            </span>
            <span className="sm:hidden">{nextLanguageLabel}</span>
            <span className="rounded-md bg-brand-soft px-2 py-0.5 text-xs font-bold text-brand">
              {language.toUpperCase()}
            </span>
          </button>

          {/* Desktop auth controls */}
          {!loading && !profile && (
            <Link
              href="/login"
              aria-current={pathname === "/login" ? "page" : undefined}
              className="hidden min-h-10 items-center justify-center rounded-xl bg-brand px-4 py-2 text-sm font-semibold text-brand-fg shadow-xs transition-colors hover:bg-brand-hover md:inline-flex"
            >
              {t.nav.loginButton}
            </Link>
          )}

          {!loading && profile && (
            <div className="hidden items-center gap-2 md:flex">
              <Link
                href={dashboardHref}
                className="inline-flex items-center gap-2 rounded-xl border border-border bg-surface-muted px-3 py-1.5 text-sm font-semibold text-ink hover:bg-surface-subtle"
              >
                <span className="max-w-32 truncate">{profile.name}</span>
                <Badge tone="brand">{t.auth.roleNames[profile.role]}</Badge>
              </Link>
              <Button variant="outline" size="sm" onClick={handleSignOut}>
                {t.nav.signOutButton}
              </Button>
            </div>
          )}

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-expanded={mobileOpen}
            aria-controls="mobile-nav-menu"
            aria-label={mobileOpen ? t.nav.closeMenu : t.nav.openMenu}
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-border bg-surface text-ink hover:bg-surface-muted md:hidden cursor-pointer"
          >
            {mobileOpen ? (
              <CloseIcon className="h-5 w-5" />
            ) : (
              <MenuIcon className="h-5 w-5" />
            )}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <nav
          id="mobile-nav-menu"
          aria-label={t.nav.ariaLabel}
          className="border-t border-border bg-surface px-4 pb-5 pt-3 md:hidden"
        >
          <div className="space-y-2">
            <Link
              href="/"
              aria-current={pathname === "/" ? "page" : undefined}
              onClick={() => setMobileOpen(false)}
              className={`flex min-h-11 items-center rounded-xl px-4 py-2 text-base font-semibold ${
                pathname === "/"
                  ? "bg-brand-soft text-brand"
                  : "text-ink-secondary hover:bg-surface-muted"
              }`}
            >
              {t.nav.previewLink}
            </Link>

            {profile && (
              <Link
                href={dashboardHref}
                aria-current={
                  pathname.startsWith("/dashboard") ? "page" : undefined
                }
                onClick={() => setMobileOpen(false)}
                className={`flex min-h-11 items-center justify-between rounded-xl px-4 py-2 text-base font-semibold ${
                  pathname.startsWith("/dashboard")
                    ? "bg-brand-soft text-brand"
                    : "text-ink-secondary hover:bg-surface-muted"
                }`}
              >
                <span>{t.nav.dashboardLink}</span>
                <Badge tone="brand">{t.auth.roleNames[profile.role]}</Badge>
              </Link>
            )}

            <div className="border-t border-border pt-3">
              {!loading && !profile && (
                <Link
                  href="/login"
                  onClick={() => setMobileOpen(false)}
                  className="flex min-h-11 w-full items-center justify-center rounded-xl bg-brand px-4 py-2.5 text-base font-semibold text-brand-fg hover:bg-brand-hover"
                >
                  {t.nav.loginButton}
                </Link>
              )}

              {!loading && profile && (
                <div className="space-y-3">
                  <p className="px-1 text-sm font-semibold text-ink">
                    {profile.name} ·{" "}
                    <span className="text-brand">
                      {t.auth.roleNames[profile.role]}
                    </span>
                  </p>
                  <Button
                    variant="outline"
                    size="md"
                    className="w-full"
                    onClick={handleSignOut}
                  >
                    {t.nav.signOutButton}
                  </Button>
                </div>
              )}
            </div>
          </div>
        </nav>
      )}
    </header>
  );
}
