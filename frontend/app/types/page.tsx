import { getScamNews, getScamTypes } from "@/lib/data";
import { TypesAndNewsView } from "@/components/features/TypesAndNewsView";

export default async function TypesPage() {
  const [scamTypes, newsItems] = await Promise.all([
    getScamTypes(),
    getScamNews(),
  ]);

  return <TypesAndNewsView scamTypes={scamTypes} newsItems={newsItems} />;
}
