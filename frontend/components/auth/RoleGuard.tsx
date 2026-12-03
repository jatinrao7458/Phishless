"use client";

import { useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { getDashboardPathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/auth/AuthProvider";
import { useLanguage } from "@/lib/i18n";
import type { UserRole } from "@/types";
import { LoadingSkeleton } from "@/components/ui";

export interface RoleGuardProps {
  requiredRole: UserRole;
  children: ReactNode;
}

export function RoleGuard({ requiredRole, children }: RoleGuardProps) {
  const router = useRouter();
  const { t } = useLanguage();
  const { session, profile, loading } = useAuth();

  useEffect(() => {
    if (loading) return;

    if (!session || !profile) {
      router.replace("/login");
      return;
    }

    if (profile.role !== requiredRole) {
      router.replace(getDashboardPathForRole(profile.role));
    }
  }, [loading, session, profile, requiredRole, router]);

  if (loading || !session || !profile || profile.role !== requiredRole) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
        <p className="mb-3 text-sm font-semibold text-ink-secondary">
          {t.auth.guardChecking}
        </p>
        <LoadingSkeleton rows={2} label={t.auth.guardChecking} />
      </div>
    );
  }

  return <>{children}</>;
}
