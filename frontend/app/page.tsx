import { getFlaggedEvents } from "@/lib/data";
import { LandingPage } from "@/components/features/LandingPage";

export default async function HomePage() {
  const events = await getFlaggedEvents();
  const sampleEvent = events[0] ?? null;

  return <LandingPage sampleEvent={sampleEvent} />;
}
