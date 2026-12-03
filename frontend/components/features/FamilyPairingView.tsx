"use client";

import Link from "next/link";
import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import {
  acceptPairingCode,
  createPairingCode,
  expireMockPairingCode,
  listLinks,
  previewPairingCode,
  resetMockDemoState,
  revokeLink,
} from "@/lib/data";
import { useLanguage } from "@/lib/i18n";
import type {
  ConsentType,
  EnrichedFamilyLink,
  FamilyLinkStatus,
  PairingCodeInfo,
  PairingPreview,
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
  LoadingSkeleton,
  LockIcon,
  OtpCodeInput,
  SafeIcon,
  ScamIcon,
  SectionHeader,
  SuspiciousIcon,
} from "@/components/ui";

function formatCountdown(totalSeconds: number): string {
  const mins = Math.floor(totalSeconds / 60);
  const secs = totalSeconds % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function LinkStatusBadge({
  status,
  label,
}: {
  status: FamilyLinkStatus;
  label: string;
}) {
  const styles: Record<FamilyLinkStatus, string> = {
    active: "border-safe-border bg-safe-bg text-safe-fg",
    pending: "border-suspicious-border bg-suspicious-bg text-suspicious-fg",
    revoked: "border-scam-border bg-scam-bg text-scam-fg",
  };

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-bold ${styles[status]}`}
    >
      {status === "active" && <SafeIcon className="h-3.5 w-3.5 shrink-0" />}
      {status === "pending" && (
        <SuspiciousIcon className="h-3.5 w-3.5 shrink-0" />
      )}
      {status === "revoked" && <ScamIcon className="h-3.5 w-3.5 shrink-0" />}
      <span>{label}</span>
    </span>
  );
}

export function FamilyPairingView() {
  const { profile, loading: authLoading } = useAuth();
  const { t } = useLanguage();
  const fp = t.familyPage;

  const [links, setLinks] = useState<EnrichedFamilyLink[]>([]);
  const [linksLoading, setLinksLoading] = useState(true);
  const [linksError, setLinksError] = useState(false);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);
  const [errorBanner, setErrorBanner] = useState<string | null>(null);

  // Guardian state
  const [activeCode, setActiveCode] = useState<PairingCodeInfo | null>(null);
  const [secondsLeft, setSecondsLeft] = useState<number>(0);
  const [creatingCode, setCreatingCode] = useState(false);
  const [copied, setCopied] = useState(false);
  const [confirmRemoveLinkId, setConfirmRemoveLinkId] = useState<string | null>(
    null
  );

  // Member state
  const [otpCode, setOtpCode] = useState("");
  const [checkingCode, setCheckingCode] = useState(false);
  const [codeError, setCodeError] = useState<string | null>(null);
  const [preview, setPreview] = useState<PairingPreview | null>(null);
  const [agreedConsent, setAgreedConsent] = useState(false);
  const [isChildConsent, setIsChildConsent] = useState(false);
  const [consentError, setConsentError] = useState<string | null>(null);
  const [acceptingLink, setAcceptingLink] = useState(false);
  const [confirmStopLinkId, setConfirmStopLinkId] = useState<string | null>(
    null
  );

  const reloadLinks = useCallback(async () => {
    if (!profile) return [];
    return listLinks(profile.id, profile.role);
  }, [profile]);

  useEffect(() => {
    if (authLoading) return;
    let active = true;
    (async () => {
      try {
        const result = await reloadLinks();
        if (active) {
          setLinks(result);
          setLinksError(false);
        }
      } catch {
        if (active) setLinksError(true);
      } finally {
        if (active) setLinksLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [authLoading, reloadLinks]);

  async function handleRetryLinks() {
    setLinksLoading(true);
    setLinksError(false);
    try {
      const result = await reloadLinks();
      setLinks(result);
    } catch {
      setLinksError(true);
    } finally {
      setLinksLoading(false);
    }
  }

  // 10-minute countdown timer for active Guardian pairing code
  useEffect(() => {
    if (!activeCode || secondsLeft <= 0) return;
    const timer = window.setInterval(() => {
      setSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [activeCode, secondsLeft]);

  async function handleCreateCode() {
    if (!profile) return;
    setCreatingCode(true);
    setCopied(false);
    setStatusNotice(null);
    try {
      const generated = await createPairingCode(profile.id, profile.name);
      setActiveCode(generated);
      setSecondsLeft(600);
    } finally {
      setCreatingCode(false);
    }
  }

  async function handleCopyCode() {
    if (!activeCode || secondsLeft <= 0) return;
    try {
      await navigator.clipboard.writeText(activeCode.code);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2500);
    } catch {
      setCopied(false);
    }
  }

  async function handleSimulateExpiry() {
    if (!activeCode) return;
    await expireMockPairingCode(activeCode.code);
    setSecondsLeft(0);
  }

  async function handleConfirmRemoveLink(linkId: string) {
    setErrorBanner(null);
    await revokeLink(linkId);
    setConfirmRemoveLinkId(null);
    const updated = await reloadLinks();
    setLinks(updated);
    setStatusNotice(fp.guardian.removedNotice);
  }

  async function handlePreviewCode(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setCodeError(null);
    setConsentError(null);
    setStatusNotice(null);

    if (otpCode.length !== 6) {
      setCodeError(fp.member.incompleteCodeError);
      return;
    }

    setCheckingCode(true);
    try {
      const response = await previewPairingCode(otpCode);
      if (!response.ok || !response.preview) {
        setPreview(null);
        setCodeError(
          response.errorReason === "locked_out"
            ? fp.member.lockoutError
            : fp.member.genericInvalidError
        );
        return;
      }
      setPreview(response.preview);
      setAgreedConsent(false);
      setIsChildConsent(false);
    } finally {
      setCheckingCode(false);
    }
  }

  async function handleAcceptConsent() {
    if (!profile || !preview) return;
    setConsentError(null);
    setCodeError(null);

    if (!agreedConsent) {
      setConsentError(fp.member.agreeRequiredError);
      return;
    }

    setAcceptingLink(true);
    try {
      const consentType: ConsentType = isChildConsent ? "guardian" : "self";
      const result = await acceptPairingCode({
        code: preview.code,
        memberId: profile.id,
        memberName: profile.name,
        memberLanguage: profile.language,
        consentType,
      });

      if (!result.ok || !result.link) {
        setPreview(null);
        setCodeError(
          result.errorReason === "locked_out"
            ? fp.member.lockoutError
            : fp.member.genericInvalidError
        );
        return;
      }

      setPreview(null);
      setOtpCode("");
      setAgreedConsent(false);
      setIsChildConsent(false);
      const updated = await reloadLinks();
      setLinks(updated);
      setStatusNotice(fp.member.linkedSuccessNotice);
    } finally {
      setAcceptingLink(false);
    }
  }

  async function handleStopSharing(linkId: string) {
    await revokeLink(linkId);
    setConfirmStopLinkId(null);
    const updated = await reloadLinks();
    setLinks(updated);
    setStatusNotice(fp.member.stoppedNotice);
  }

  async function handleResetDemo() {
    await resetMockDemoState();
    setActiveCode(null);
    setSecondsLeft(0);
    setPreview(null);
    setOtpCode("");
    setCodeError(null);
    setConsentError(null);
    setStatusNotice(null);
    setConfirmRemoveLinkId(null);
    setConfirmStopLinkId(null);
    const updated = await reloadLinks();
    setLinks(updated);
  }

  const subtitle =
    profile?.role === "member" ? fp.subtitleMember : fp.subtitleGuardian;

  const isCodeExpired = Boolean(activeCode) && secondsLeft <= 0;
  const activeMemberLinks = links.filter(
    (entry) => entry.link.status === "active"
  );

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <DashboardShell sidebar={<DashboardSidebar activeId="family" />}>
        <SectionHeader
          badge={fp.badge}
          title={fp.title}
          subtitle={subtitle}
        />

        {statusNotice && (
          <div
            role="status"
            className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-safe-border bg-safe-bg px-4 py-3 text-sm font-semibold text-safe-fg"
          >
            <span>{statusNotice}</span>
            <button
              type="button"
              onClick={() => setStatusNotice(null)}
              className="text-xs font-bold underline cursor-pointer"
            >
              OK
            </button>
          </div>
        )}

        {errorBanner && (
          <div role="alert">
            <ErrorState title={fp.title} description={errorBanner} />
          </div>
        )}

        {/* Logged-out prompt */}
        {!authLoading && !profile && (
          <EmptyState
            title={fp.signInPromptTitle}
            description={fp.signInPromptBody}
            action={
              <Link
                href="/login"
                className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-brand px-5 py-2.5 text-base font-semibold text-brand-fg hover:bg-brand-hover"
              >
                <span>{fp.signInPromptBtn}</span>
                <ArrowRightIcon className="h-4 w-4" />
              </Link>
            }
          />
        )}

        {authLoading && <LoadingSkeleton rows={2} />}

        {/* GUARDIAN SIDE */}
        {!authLoading && profile?.role === "supervisor" && (
          <div className="space-y-8">
            {/* Add a family member -> 6-digit single-use code with 10-min timer */}
            <Card>
              <CardHeader>
                <CardTitle className="text-2xl">
                  {fp.guardian.addMemberHeading}
                </CardTitle>
                <CardDescription>{fp.guardian.addMemberDesc}</CardDescription>
              </CardHeader>

              <CardContent className="space-y-5">
                {!activeCode && (
                  <Button
                    variant="primary"
                    size="lg"
                    disabled={creatingCode}
                    onClick={handleCreateCode}
                  >
                    {creatingCode
                      ? fp.guardian.creatingBtn
                      : fp.guardian.addMemberBtn}
                  </Button>
                )}

                {activeCode && !isCodeExpired && (
                  <div className="rounded-2xl border border-brand/30 bg-brand-soft/60 p-5 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-xs font-bold uppercase tracking-wider text-brand">
                        {fp.guardian.codeLabel}
                      </span>
                      <Badge tone="brand">
                        {fp.guardian.expiresInLabel}:{" "}
                        <span className="font-mono font-bold">
                          {formatCountdown(secondsLeft)}
                        </span>
                      </Badge>
                    </div>

                    <p
                      aria-live="polite"
                      className="font-mono text-4xl font-extrabold tracking-[0.22em] text-ink sm:text-5xl"
                    >
                      {activeCode.code}
                    </p>

                    <p className="text-sm text-ink-secondary">
                      {fp.guardian.singleUseNote}
                    </p>

                    <div className="flex flex-wrap gap-3">
                      <Button
                        variant="primary"
                        size="md"
                        onClick={handleCopyCode}
                      >
                        {copied ? fp.guardian.copiedBtn : fp.guardian.copyBtn}
                      </Button>
                      <Button
                        variant="outline"
                        size="md"
                        onClick={handleCreateCode}
                      >
                        {fp.guardian.createNewBtn}
                      </Button>
                    </div>
                  </div>
                )}

                {activeCode && isCodeExpired && (
                  <div
                    role="status"
                    className="rounded-2xl border border-scam-border bg-scam-bg/50 p-5 space-y-3"
                  >
                    <p className="text-lg font-bold text-scam-fg">
                      {fp.guardian.expiredMessage}
                    </p>
                    <Button
                      variant="primary"
                      size="md"
                      onClick={handleCreateCode}
                    >
                      {fp.guardian.createNewBtn}
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>

            {/* Linked family members list */}
            <section aria-labelledby="linked-members-heading" className="space-y-4">
              <SectionHeader
                headingId="linked-members-heading"
                badge={t.illustrativeLabel}
                title={fp.guardian.linksHeading}
                subtitle={fp.guardian.linksSubtitle}
              />

              {linksLoading ? (
                <LoadingSkeleton rows={3} />
              ) : linksError ? (
                <ErrorState
                  title={t.guardianDashboard.states.errorTitle}
                  description={t.guardianDashboard.states.errorBody}
                  action={
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => {
                        void handleRetryLinks();
                      }}
                    >
                      {t.guardianDashboard.states.retryButton}
                    </Button>
                  }
                />
              ) : links.length === 0 ? (
                <EmptyState
                  title={fp.guardian.emptyLinksTitle}
                  description={fp.guardian.emptyLinksBody}
                />
              ) : (
                <div className="space-y-3">
                  {links.map(({ link, member_name }) => {
                    const isConfirming = confirmRemoveLinkId === link.id;
                    const canRemove =
                      link.status === "active" || link.status === "pending";

                    return (
                      <Card key={link.id} elevated={false}>
                        <CardContent className="space-y-3">
                          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                            <div className="space-y-1">
                              <div className="flex flex-wrap items-center gap-2">
                                <p className="text-lg font-bold text-ink">
                                  {member_name}
                                </p>
                                <LinkStatusBadge
                                  status={link.status}
                                  label={fp.guardian.statusLabels[link.status]}
                                />
                              </div>
                              <p className="text-sm text-ink-secondary">
                                {fp.guardian.consentLabels[link.consent_type]}
                              </p>
                            </div>

                            {canRemove && !isConfirming && (
                              <Button
                                variant="outline"
                                size="sm"
                                onClick={() => setConfirmRemoveLinkId(link.id)}
                              >
                                {fp.guardian.removeLinkBtn}
                              </Button>
                            )}
                          </div>

                          {isConfirming && (
                            <div
                              role="alertdialog"
                              aria-label={fp.guardian.removeConfirmTitle}
                              className="rounded-xl border border-scam-border bg-scam-bg/45 p-4 space-y-3"
                            >
                              <p className="text-base font-bold text-ink">
                                {fp.guardian.removeConfirmTitle}
                              </p>
                              <p className="text-sm text-ink-secondary">
                                {fp.guardian.removeConfirmBody}
                              </p>
                              <div className="flex flex-wrap gap-2">
                                <Button
                                  variant="primary"
                                  size="sm"
                                  onClick={() =>
                                    handleConfirmRemoveLink(link.id)
                                  }
                                >
                                  {fp.guardian.removeConfirmYes}
                                </Button>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  onClick={() => setConfirmRemoveLinkId(null)}
                                >
                                  {fp.guardian.removeConfirmCancel}
                                </Button>
                              </div>
                            </div>
                          )}
                        </CardContent>
                      </Card>
                    );
                  })}
                </div>
              )}
            </section>
          </div>
        )}

        {/* MEMBER SIDE */}
        {!authLoading && profile?.role === "member" && (
          <div className="space-y-8">
            {/* Enter guardian's 6-digit code */}
            <Card>
              <CardHeader>
                <CardTitle className="text-2xl">
                  {fp.member.enterCodeHeading}
                </CardTitle>
                <CardDescription>{fp.member.enterCodeDesc}</CardDescription>
              </CardHeader>

              <CardContent className="space-y-5">
                {!preview ? (
                  <form onSubmit={handlePreviewCode} className="space-y-4">
                    <OtpCodeInput
                      value={otpCode}
                      onChange={setOtpCode}
                      legend={fp.member.otpLegend}
                      digitLabelPrefix={fp.member.digitLabelPrefix}
                      disabled={checkingCode}
                      hasError={Boolean(codeError)}
                    />

                    {codeError && (
                      <div role="alert">
                        <ErrorState
                          title={fp.member.enterCodeHeading}
                          description={codeError}
                        />
                      </div>
                    )}

                    <Button
                      type="submit"
                      variant="primary"
                      size="lg"
                      disabled={checkingCode}
                    >
                      {checkingCode
                        ? fp.member.checkingBtn
                        : fp.member.checkCodeBtn}
                    </Button>
                  </form>
                ) : (
                  /* Preview before anything is shared */
                  <div className="rounded-2xl border-2 border-brand bg-brand-soft/45 p-5 space-y-5">
                    <div className="space-y-1">
                      <Badge tone="brand">{fp.member.previewBadge}</Badge>
                      <h2 className="pt-1 text-xl font-extrabold text-ink">
                        {fp.member.previewHeading}
                      </h2>
                    </div>

                    <div className="rounded-xl border border-border bg-surface p-4 space-y-1">
                      <p className="text-xs font-bold uppercase tracking-wider text-ink-muted">
                        {fp.member.askingLabel}
                      </p>
                      <p className="text-xl font-bold text-brand">
                        {preview.supervisor_name}
                      </p>
                    </div>

                    <div className="rounded-xl border border-border bg-surface p-4 space-y-2">
                      <div className="flex items-center gap-2 text-sm font-bold text-ink">
                        <LockIcon className="h-4 w-4 text-brand" />
                        <span>{fp.member.whatSharedHeading}</span>
                      </div>
                      <p className="text-base leading-relaxed text-ink">
                        {fp.member.whatSharedBody}
                      </p>
                      <p className="text-sm font-semibold text-safe-fg">
                        {fp.member.stopAnytimeNote}
                      </p>
                    </div>

                    <div className="space-y-3">
                      <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-border bg-surface p-3.5 text-base text-ink">
                        <input
                          type="checkbox"
                          checked={agreedConsent}
                          onChange={(e) => setAgreedConsent(e.target.checked)}
                          className="mt-1 h-5 w-5 rounded accent-brand"
                        />
                        <span className="font-semibold">
                          {fp.member.agreeCheckboxLabel}
                        </span>
                      </label>

                      <div className="rounded-xl border border-border bg-surface p-3.5 space-y-2">
                        <label className="flex cursor-pointer items-start gap-3 text-base text-ink">
                          <input
                            type="checkbox"
                            checked={isChildConsent}
                            onChange={(e) =>
                              setIsChildConsent(e.target.checked)
                            }
                            className="mt-1 h-5 w-5 rounded accent-brand"
                          />
                          <span className="font-medium">
                            {fp.member.childConsentCheckboxLabel}
                          </span>
                        </label>
                        <p className="flex items-start gap-2 pl-8 text-xs leading-relaxed text-ink-secondary">
                          <InfoIcon className="mt-0.5 h-3.5 w-3.5 shrink-0 text-brand" />
                          <span>{fp.member.childConsentGentleNote}</span>
                        </p>
                      </div>
                    </div>

                    {consentError && (
                      <p
                        role="alert"
                        className="rounded-xl border border-scam-border bg-scam-bg px-4 py-2.5 text-sm font-semibold text-scam-fg"
                      >
                        {consentError}
                      </p>
                    )}

                    <div className="flex flex-wrap gap-3">
                      <Button
                        variant="primary"
                        size="lg"
                        disabled={acceptingLink}
                        onClick={handleAcceptConsent}
                      >
                        {acceptingLink
                          ? fp.member.linkingBtn
                          : fp.member.agreeAndLinkBtn}
                      </Button>
                      <Button
                        variant="outline"
                        size="lg"
                        onClick={() => {
                          setPreview(null);
                          setConsentError(null);
                        }}
                      >
                        {fp.member.cancelPreviewBtn}
                      </Button>
                    </div>
                  </div>
                )}
              </CardContent>
            </Card>

            {/* Active guardian link + Stop sharing */}
            {!linksLoading && activeMemberLinks.length > 0 && (
              <section
                aria-labelledby="member-active-links"
                className="space-y-3"
              >
                <h2
                  id="member-active-links"
                  className="text-xl font-bold text-ink"
                >
                  {fp.member.activeLinksHeading}
                </h2>
                {activeMemberLinks.map(({ link, guardian_name }) => {
                  const isStopping = confirmStopLinkId === link.id;
                  return (
                    <Card key={link.id}>
                      <CardContent className="space-y-4">
                        <div className="flex flex-wrap items-center justify-between gap-3">
                          <div className="space-y-1">
                            <p className="text-lg font-bold text-ink">
                              {guardian_name}
                            </p>
                            <p className="text-sm text-ink-secondary">
                              {fp.guardian.consentLabels[link.consent_type]}
                            </p>
                          </div>
                          <LinkStatusBadge
                            status={link.status}
                            label={fp.guardian.statusLabels[link.status]}
                          />
                        </div>

                        {isStopping ? (
                          <div
                            role="alertdialog"
                            aria-label={fp.member.stopConfirmTitle}
                            className="rounded-xl border border-scam-border bg-scam-bg/45 p-4 space-y-3"
                          >
                            <p className="text-base font-bold text-ink">
                              {fp.member.stopConfirmTitle}
                            </p>
                            <p className="text-sm text-ink-secondary">
                              {fp.member.stopConfirmBody}
                            </p>
                            <div className="flex flex-wrap gap-2">
                              <Button
                                variant="primary"
                                size="sm"
                                onClick={() => handleStopSharing(link.id)}
                              >
                                {fp.member.stopConfirmYes}
                              </Button>
                              <Button
                                variant="outline"
                                size="sm"
                                onClick={() => setConfirmStopLinkId(null)}
                              >
                                {fp.member.stopConfirmCancel}
                              </Button>
                            </div>
                          </div>
                        ) : (
                          <div>
                            <Button
                              variant="outline"
                              size="md"
                              onClick={() => setConfirmStopLinkId(link.id)}
                            >
                              {fp.member.stopSharingBtn}
                            </Button>
                          </div>
                        )}
                      </CardContent>
                    </Card>
                  );
                })}
              </section>
            )}
          </div>
        )}

        {/* Mock testing helpers */}
        {profile && (
          <aside className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-dashed border-border-strong bg-surface-muted/50 px-4 py-3 text-xs">
            <div className="flex flex-wrap gap-2">
              {profile.role === "supervisor" &&
                activeCode &&
                !isCodeExpired && (
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handleSimulateExpiry}
                  >
                    {fp.guardian.simulateExpiryBtn}
                  </Button>
                )}
            </div>
            <Button variant="ghost" size="sm" onClick={handleResetDemo}>
              {fp.resetDemoBtn}
            </Button>
          </aside>
        )}
      </DashboardShell>
    </div>
  );
}
