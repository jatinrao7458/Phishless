import { Suspense } from "react";
import { AwarenessView } from "@/components/features/AwarenessView";
import { LoadingSkeleton } from "@/components/ui";

export default function AwarenessPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
          <LoadingSkeleton rows={3} />
        </div>
      }
    >
      <AwarenessView />
    </Suspense>
  );
}
