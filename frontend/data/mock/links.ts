import type { FamilyLink } from "@/types";

export const MOCK_FAMILY_LINKS: FamilyLink[] = [
  {
    id: "link_1",
    supervisor: "sup_guardian_1",
    member: "mem_maa",
    status: "active",
    consent_type: "self",
    consent_at: "2026-11-18T10:15:00+05:30",
    is_illustrative: true,
  },
  {
    id: "link_2",
    supervisor: "sup_guardian_1",
    member: "mem_papa",
    status: "active",
    consent_type: "self",
    consent_at: "2026-11-20T14:30:00+05:30",
    is_illustrative: true,
  },
  {
    id: "link_3",
    supervisor: "sup_guardian_1",
    member: "mem_dadi",
    status: "active",
    consent_type: "guardian",
    consent_at: "2026-11-24T09:00:00+05:30",
    is_illustrative: true,
  },
  {
    id: "link_4",
    supervisor: "sup_guardian_1",
    member: "mem_revoked_example",
    status: "revoked",
    consent_type: "self",
    consent_at: null,
    is_illustrative: true,
  },
  {
    id: "link_5_pending",
    supervisor: "sup_guardian_1",
    member: "mem_kabir_pending",
    status: "pending",
    consent_type: "guardian",
    consent_at: null,
    is_illustrative: true,
  },
];
