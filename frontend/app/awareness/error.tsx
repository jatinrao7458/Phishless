"use client";

import { useLanguage } from "@/lib/i18n";
import { Button, ErrorState } from "@/components/ui";

export default function AwarenessError({
  reset,
}: {
  error: Error;
  reset: () => void;
}) {
  const { t } = useLanguage();

  return (
    <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
      <ErrorState
        title={t.guardianDashboard.states.errorTitle}
        description={t.guardianDashboard.states.errorBody}
        action={
          <Button variant="primary" size="sm" onClick={reset}>
            {t.guardianDashboard.states.retryButton}
          </Button>
        }
      />
    </div>
  );
}
