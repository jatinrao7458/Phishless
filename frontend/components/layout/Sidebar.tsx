import Link from "next/link";
import type { ReactNode } from "react";

export interface SidebarItem {
  id: string;
  label: string;
  href?: string;
  active?: boolean;
  badge?: string;
}

export interface SidebarProps {
  title: string;
  items: SidebarItem[];
  footer?: ReactNode;
}

export function Sidebar({ title, items, footer }: SidebarProps) {
  return (
    <aside
      aria-label={title}
      className="rounded-2xl border border-border bg-surface p-4 shadow-[var(--shadow-card)] lg:sticky lg:top-20"
    >
      <p className="mb-3 px-2 text-xs font-bold uppercase tracking-wider text-ink-muted">
        {title}
      </p>
      <ul className="grid grid-cols-1 gap-1.5 sm:grid-cols-2 lg:grid-cols-1">
        {items.map((item) => {
          const itemClass = `flex min-h-11 items-center justify-between gap-2 rounded-xl px-3.5 py-2 text-sm font-semibold transition-colors ${
            item.active
              ? "bg-brand-soft text-brand"
              : "text-ink-secondary hover:bg-surface-muted hover:text-ink"
          }`;

          const content = (
            <>
              <span className="truncate">{item.label}</span>
              {item.badge && (
                <span className="shrink-0 rounded-full bg-surface-muted px-2 py-0.5 text-xs font-bold text-ink-muted">
                  {item.badge}
                </span>
              )}
            </>
          );

          return (
            <li key={item.id}>
              {item.href ? (
                <Link
                  href={item.href}
                  aria-current={item.active ? "page" : undefined}
                  className={itemClass}
                >
                  {content}
                </Link>
              ) : (
                <div className={itemClass}>{content}</div>
              )}
            </li>
          );
        })}
      </ul>
      {footer && (
        <div className="mt-4 border-t border-border pt-3">{footer}</div>
      )}
    </aside>
  );
}
