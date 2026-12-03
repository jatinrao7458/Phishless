export interface LoadingSkeletonProps {
  rows?: number;
  label?: string;
}

export function LoadingSkeleton({
  rows = 2,
  label = "Loading…",
}: LoadingSkeletonProps) {
  return (
    <div role="status" aria-busy="true" aria-label={label} className="space-y-3">
      {Array.from({ length: rows }).map((_, index) => (
        <div
          key={index}
          className="space-y-3 rounded-2xl border border-border bg-surface p-5"
        >
          <div className="flex items-center justify-between gap-4">
            <div className="h-5 w-44 rounded-lg bg-surface-muted" />
            <div className="h-7 w-24 rounded-full bg-surface-muted" />
          </div>
          <div className="h-4 w-full rounded-lg bg-surface-muted" />
          <div className="h-4 w-2/3 rounded-lg bg-surface-muted" />
        </div>
      ))}
    </div>
  );
}
