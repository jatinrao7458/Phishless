"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import {
  getDashboardPathForRole,
  isMockAuthEnabled,
  type AuthErrorCode,
} from "@/lib/auth";
import { useAuth } from "@/lib/auth/AuthProvider";
import { MOCK_DEMO_ACCOUNTS } from "@/lib/auth/mockProvider";
import { useLanguage } from "@/lib/i18n";
import type { LanguageCode, UserRole } from "@/types";
import {
  Badge,
  Button,
  Card,
  CardContent,
  ErrorState,
  EyeIcon,
  EyeOffIcon,
  Input,
  LoadingSkeleton,
  ShieldBrandIcon,
} from "@/components/ui";

type AuthTab = "signin" | "signup";

interface FieldErrors {
  name?: string;
  email?: string;
  password?: string;
}

export function LoginView() {
  const router = useRouter();
  const { language, t, setLanguage } = useLanguage();
  const { profile, loading: authLoading, signIn, signUp } = useAuth();

  const [tab, setTab] = useState<AuthTab>("signin");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [preferredLanguage, setPreferredLanguage] =
    useState<LanguageCode>(language);
  const [role, setRole] = useState<UserRole>("supervisor");
  const [showPassword, setShowPassword] = useState(false);

  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [infoMessage, setInfoMessage] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const mockMode = isMockAuthEnabled();

  useEffect(() => {
    if (!authLoading && profile) {
      router.replace(getDashboardPathForRole(profile.role));
    }
  }, [authLoading, profile, router]);

  function mapErrorMessage(code: AuthErrorCode): string {
    if (code === "config_missing") return t.auth.errorConfigMissing;
    if (code === "signup_failed") return t.auth.errorSignUpFailed;
    return t.auth.errorInvalidCredentials;
  }

  function handleTabChange(nextTab: AuthTab) {
    setTab(nextTab);
    setFieldErrors({});
    setFormError(null);
    setInfoMessage(null);
  }

  function validateForm(): boolean {
    const errors: FieldErrors = {};

    if (tab === "signup" && !name.trim()) {
      errors.name = t.auth.validationNameRequired;
    }

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      errors.email = t.auth.validationEmailInvalid;
    }

    if (password.length < 8) {
      errors.password = t.auth.validationPasswordShort;
    }

    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFormError(null);
    setInfoMessage(null);

    if (!validateForm()) return;

    setSubmitting(true);
    try {
      if (tab === "signin") {
        const result = await signIn({ email, password });
        if (result.errorCode) {
          setFormError(mapErrorMessage(result.errorCode));
          return;
        }
        if (result.profile) {
          router.replace(getDashboardPathForRole(result.profile.role));
        }
        return;
      }

      const result = await signUp({
        name,
        email,
        password,
        language: preferredLanguage,
        role,
      });

      if (result.errorCode) {
        setFormError(mapErrorMessage(result.errorCode));
        return;
      }

      if (result.session && result.profile) {
        router.replace(getDashboardPathForRole(result.profile.role));
        return;
      }

      // Live Supabase projects with email confirmation enabled return user without immediate session
      setInfoMessage(t.auth.confirmEmailNotice);
    } finally {
      setSubmitting(false);
    }
  }

  function handleFillDemo(targetRole: UserRole) {
    const demoAccount = MOCK_DEMO_ACCOUNTS.find((a) => a.role === targetRole);
    if (!demoAccount) return;
    setTab("signin");
    setEmail(demoAccount.email);
    setPassword("demo1234");
    setFieldErrors({});
    setFormError(null);
    setInfoMessage(null);
  }

  if (authLoading || profile) {
    return (
      <div className="mx-auto max-w-md px-4 py-12 sm:px-6">
        <LoadingSkeleton rows={2} label={t.auth.guardChecking} />
      </div>
    );
  }

  const isSignUp = tab === "signup";

  return (
    <div className="mx-auto max-w-lg px-4 py-8 sm:px-6 sm:py-12">
      <div className="space-y-6">
        <div className="space-y-2 text-center">
          <div className="flex justify-center">
            <Badge tone={mockMode ? "illustrative" : "brand"}>
              {mockMode ? t.auth.badgeMock : t.auth.badgeLive}
            </Badge>
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight text-ink sm:text-4xl">
            {t.auth.pageTitle}
          </h1>
          <p className="text-base text-ink-secondary">{t.auth.pageSubtitle}</p>
        </div>

        <Card>
          <CardContent className="space-y-6">
            {/* Sign in / Sign up tabs */}
            <div
              role="tablist"
              aria-label={t.auth.pageTitle}
              className="grid grid-cols-2 gap-2 rounded-xl border border-border bg-surface-muted p-1"
            >
              <button
                type="button"
                role="tab"
                id="tab-signin"
                aria-selected={tab === "signin"}
                aria-controls="panel-auth"
                onClick={() => handleTabChange("signin")}
                className={`min-h-11 rounded-lg px-4 py-2 text-sm font-bold transition-colors cursor-pointer ${
                  tab === "signin"
                    ? "bg-surface text-brand shadow-xs"
                    : "text-ink-secondary hover:text-ink"
                }`}
              >
                {t.auth.signInTab}
              </button>
              <button
                type="button"
                role="tab"
                id="tab-signup"
                aria-selected={tab === "signup"}
                aria-controls="panel-auth"
                onClick={() => handleTabChange("signup")}
                className={`min-h-11 rounded-lg px-4 py-2 text-sm font-bold transition-colors cursor-pointer ${
                  tab === "signup"
                    ? "bg-surface text-brand shadow-xs"
                    : "text-ink-secondary hover:text-ink"
                }`}
              >
                {t.auth.signUpTab}
              </button>
            </div>

            <div
              id="panel-auth"
              role="tabpanel"
              aria-labelledby={isSignUp ? "tab-signup" : "tab-signin"}
            >
              <form onSubmit={handleSubmit} noValidate className="space-y-4">
                {isSignUp && (
                  <Input
                    id="auth-name"
                    label={t.auth.nameLabel}
                    type="text"
                    autoComplete="name"
                    placeholder={t.auth.namePlaceholder}
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    error={fieldErrors.name}
                    disabled={submitting}
                  />
                )}

                <Input
                  id="auth-email"
                  label={t.auth.emailLabel}
                  type="email"
                  autoComplete="email"
                  placeholder={t.auth.emailPlaceholder}
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  error={fieldErrors.email}
                  disabled={submitting}
                />

                {/* Password field with accessible show/hide toggle */}
                <div className="space-y-1.5">
                  <label
                    htmlFor="auth-password"
                    className="block text-sm font-bold text-ink"
                  >
                    {t.auth.passwordLabel}
                  </label>
                  <div className="relative">
                    <input
                      id="auth-password"
                      type={showPassword ? "text" : "password"}
                      autoComplete={
                        isSignUp ? "new-password" : "current-password"
                      }
                      placeholder={
                        isSignUp
                          ? t.auth.passwordPlaceholderSignUp
                          : t.auth.passwordPlaceholderSignIn
                      }
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      disabled={submitting}
                      aria-invalid={fieldErrors.password ? true : undefined}
                      aria-describedby={
                        fieldErrors.password
                          ? "auth-password-error"
                          : "auth-password-hint"
                      }
                      className={`min-h-12 w-full rounded-xl border bg-surface pl-4 pr-12 text-base text-ink placeholder:text-ink-muted ${
                        fieldErrors.password
                          ? "border-scam-border"
                          : "border-border-strong"
                      }`}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((prev) => !prev)}
                      aria-label={
                        showPassword ? t.auth.hidePassword : t.auth.showPassword
                      }
                      className="absolute right-2 top-1/2 inline-flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-ink-secondary hover:bg-surface-muted hover:text-ink cursor-pointer"
                    >
                      {showPassword ? (
                        <EyeOffIcon className="h-4 w-4" />
                      ) : (
                        <EyeIcon className="h-4 w-4" />
                      )}
                    </button>
                  </div>
                  {fieldErrors.password ? (
                    <p
                      id="auth-password-error"
                      role="alert"
                      className="text-sm font-medium text-scam-fg"
                    >
                      {fieldErrors.password}
                    </p>
                  ) : (
                    <p id="auth-password-hint" className="text-sm text-ink-muted">
                      {t.auth.passwordHint}
                    </p>
                  )}
                </div>

                {isSignUp && (
                  <>
                    {/* Preferred language */}
                    <fieldset className="space-y-2 pt-1">
                      <legend className="text-sm font-bold text-ink">
                        {t.auth.languageLabel}
                      </legend>
                      <div className="grid grid-cols-2 gap-2.5">
                        {(["en", "hi"] as const).map((langOption) => {
                          const selected = preferredLanguage === langOption;
                          return (
                            <label
                              key={langOption}
                              className={`flex min-h-11 cursor-pointer items-center justify-center gap-2 rounded-xl border px-3 py-2 text-sm font-semibold transition-colors focus-within:outline-3 focus-within:outline-offset-2 focus-within:outline-[var(--focus-ring)] ${
                                selected
                                  ? "border-brand bg-brand-soft text-brand"
                                  : "border-border-strong bg-surface text-ink-secondary hover:bg-surface-muted"
                              }`}
                            >
                              <input
                                type="radio"
                                name="preferred-language"
                                value={langOption}
                                checked={selected}
                                onChange={() => {
                                  setPreferredLanguage(langOption);
                                  setLanguage(langOption);
                                }}
                                className="sr-only"
                              />
                              <span>{t.languageNames[langOption]}</span>
                            </label>
                          );
                        })}
                      </div>
                    </fieldset>

                    {/* Role selection explained in plain words */}
                    <fieldset className="space-y-2 pt-1">
                      <legend className="text-sm font-bold text-ink">
                        {t.auth.roleLabel}
                      </legend>
                      <div className="space-y-2.5">
                        {(
                          [
                            {
                              value: "supervisor" as const,
                              title: t.auth.roleGuardianTitle,
                              desc: t.auth.roleGuardianDesc,
                            },
                            {
                              value: "member" as const,
                              title: t.auth.roleMemberTitle,
                              desc: t.auth.roleMemberDesc,
                            },
                          ] as const
                        ).map((option) => {
                          const selected = role === option.value;
                          return (
                            <label
                              key={option.value}
                              className={`block cursor-pointer rounded-xl border p-3.5 transition-colors ${
                                selected
                                  ? "border-brand bg-brand-soft/60"
                                  : "border-border-strong bg-canvas/70 hover:bg-surface-muted"
                              }`}
                            >
                              <div className="flex items-start gap-3">
                                <input
                                  type="radio"
                                  name="account-role"
                                  value={option.value}
                                  checked={selected}
                                  onChange={() => setRole(option.value)}
                                  className="mt-1 h-4 w-4 accent-brand"
                                />
                                <div>
                                  <p className="text-base font-bold text-ink">
                                    {option.title}
                                  </p>
                                  <p className="mt-0.5 text-sm leading-relaxed text-ink-secondary">
                                    {option.desc}
                                  </p>
                                </div>
                              </div>
                            </label>
                          );
                        })}
                      </div>
                    </fieldset>
                  </>
                )}

                {formError && (
                  <div role="alert">
                    <ErrorState
                      title={isSignUp ? t.auth.signUpTab : t.auth.signInTab}
                      description={formError}
                    />
                  </div>
                )}

                {infoMessage && (
                  <div
                    role="status"
                    className="rounded-xl border border-brand/25 bg-brand-soft/60 p-4 text-sm font-medium text-ink"
                  >
                    {infoMessage}
                  </div>
                )}

                <div className="pt-2">
                  <Button
                    type="submit"
                    variant="primary"
                    size="lg"
                    disabled={submitting}
                    className="w-full"
                  >
                    <ShieldBrandIcon className="h-4 w-4" />
                    <span>
                      {submitting
                        ? isSignUp
                          ? t.auth.signingUpSubmit
                          : t.auth.signingInSubmit
                        : isSignUp
                          ? t.auth.signUpSubmit
                          : t.auth.signInSubmit}
                    </span>
                  </Button>
                </div>
              </form>
            </div>
          </CardContent>
        </Card>

        {/* Quick-fill helper for mock testing */}
        {mockMode && (
          <Card
            elevated={false}
            className="border-dashed border-border-strong bg-surface-muted/60"
          >
            <CardContent className="space-y-3">
              <p className="text-sm font-bold text-ink">
                {t.auth.mockHelperHeading}
              </p>
              <p className="text-sm text-ink-secondary">
                {t.auth.mockHelperNote}
              </p>
              <div className="grid gap-2 sm:grid-cols-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => handleFillDemo("supervisor")}
                >
                  {t.auth.useMockGuardian}
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => handleFillDemo("member")}
                >
                  {t.auth.useMockMember}
                </Button>
              </div>
            </CardContent>
          </Card>
        )}
      </div>
    </div>
  );
}
