"use client";

import { getDashboardPathForRole } from "@/lib/auth";
import { useAuth } from "@/lib/auth/AuthProvider";
import { useLanguage } from "@/lib/i18n";
import { Sidebar, type SidebarItem } from "./Sidebar";

export type DashboardSidebarId =
  | "dashboard"
  | "types"
  | "awareness"
  | "calls"
  | "websites"
  | "family";

export interface DashboardSidebarProps {
  activeId: DashboardSidebarId;
  dashboardBadge?: string;
}

export function DashboardSidebar({
  activeId,
  dashboardBadge,
}: DashboardSidebarProps) {
  const { profile } = useAuth();
  const { t } = useLanguage();
  const gd = t.guardianDashboard;

  const dashboardHref = profile
    ? getDashboardPathForRole(profile.role)
    : "/login";

  const items: SidebarItem[] = [
    {
      id: "dashboard",
      label: gd.sidebarLinks.dashboard,
      href: dashboardHref,
      active: activeId === "dashboard",
      badge: dashboardBadge,
    },
    {
      id: "types",
      label: gd.sidebarLinks.scamTypes,
      href: "/types",
      active: activeId === "types",
    },
    {
      id: "awareness",
      label: gd.sidebarLinks.howToAct,
      href: "/awareness",
      active: activeId === "awareness",
    },
    {
      id: "calls",
      label: gd.sidebarLinks.suspiciousCalls,
      href: "/calls",
      active: activeId === "calls",
    },
    {
      id: "websites",
      label: gd.sidebarLinks.suspiciousWebsites,
      href: "/websites",
      active: activeId === "websites",
    },
    {
      id: "family",
      label: gd.sidebarLinks.familyPairing,
      href: "/family",
      active: activeId === "family",
    },
  ];

  return (
    <Sidebar
      title={gd.sidebarTitle}
      items={items}
      footer={
        <p className="text-xs leading-relaxed text-ink-muted">{gd.trustNote}</p>
      }
    />
  );
}
