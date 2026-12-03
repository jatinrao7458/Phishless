import { LoadingSkeleton } from "@/components/ui";

export default function TypesLoading() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
      <LoadingSkeleton rows={4} />
    </div>
  );
}
