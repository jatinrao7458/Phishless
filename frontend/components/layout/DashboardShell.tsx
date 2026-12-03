import type { ReactNode } from "react";

export interface DashboardShellProps {
  sidebar: ReactNode;
  children: ReactNode;
}

export function DashboardShell({ sidebar, children }: DashboardShellProps) {
  return (
    <div className="grid gap-6 lg:grid-cols-12">
      <div className="lg:col-span-3">{sidebar}</div>
      <div className="space-y-6 lg:col-span-9">{children}</div>
    </div>
  );
}
