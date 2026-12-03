import type { Profile } from "@/types";

export const MOCK_PROFILES: Profile[] = [
  {
    id: "sup_guardian_1",
    name: "Aarav (Guardian)",
    role: "supervisor",
    language: "en",
    is_illustrative: true,
  },
  {
    id: "mem_maa",
    name: "Asha (Maa)",
    role: "member",
    language: "hi",
    is_illustrative: true,
  },
  {
    id: "mem_papa",
    name: "Ramesh (Papa)",
    role: "member",
    language: "en",
    is_illustrative: true,
  },
  {
    id: "mem_dadi",
    name: "Meera (Dadi)",
    role: "member",
    language: "hi",
    is_illustrative: true,
  },
  {
    id: "mem_revoked_example",
    name: "Vikram (Link Revoked)",
    role: "member",
    language: "en",
    is_illustrative: true,
  },
  {
    id: "mem_kabir_pending",
    name: "Kabir (Teen)",
    role: "member",
    language: "en",
    is_illustrative: true,
  },
];
