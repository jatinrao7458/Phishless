"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { getDashboardPathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/auth/AuthProvider";
import { useLanguage } from "@/lib/i18n";
import { LoadingSkeleton } from "@/components/ui";

export default function DashboardRedirectPage() {
  const router = useRouter();
  const { t } = useLanguage();
  const { session, profile, loading } = useAuth();

  useEffect(() => {
    if (loading) return;
    if (!session || !profile) {
      router.replace("/login");
      return;
    }
    router.replace(getDashboardPathForRole(profile.role));
  }, [loading, session, profile, router]);

  return (
    <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
      <LoadingSkeleton rows={2} label={t.auth.guardChecking} />
    </div>
  );
}
