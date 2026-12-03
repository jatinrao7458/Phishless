export type UserRole = "supervisor" | "member";
export type LanguageCode = "en" | "hi";

export type FamilyLinkStatus = "pending" | "active" | "revoked";
export type ConsentType = "self" | "guardian";

export type EventKind = "sms" | "call" | "screen";
export type Verdict = "safe" | "suspicious" | "scam";

export interface Profile {
  id: string;
  name: string;
  role: UserRole;
  language: LanguageCode;
  is_illustrative?: boolean;
}

export interface FamilyLink {
  id: string;
  supervisor: string;
  member: string;
  status: FamilyLinkStatus;
  consent_type: ConsentType;
  consent_at: string | null;
  is_illustrative?: boolean;
}

/**
 * Privacy-by-design scam event.
 * Intentionally contains NO raw message text, call transcript, audio, or raw phone number.
 */
export interface ScamEvent {
  id: string;
  member_id: string;
  kind: EventKind;
  sender_hash: string;
  verdict: Verdict;
  confidence: number;
  scam_type: string;
  red_flags: string[];
  explanation_en: string;
  explanation_hi: string;
  created_at: string;
  is_illustrative?: boolean;
}

export type AwarenessSectionId = "messages" | "calls" | "links";

export interface ScamTypeInfo {
  id: string;
  slug: string;
  category: AwarenessSectionId;
  awareness_section: AwarenessSectionId;
  title_en: string;
  title_hi: string;
  summary_en: string;
  summary_hi: string;
  looks_like_en: string;
  looks_like_hi: string;
  red_flags_en: string[];
  red_flags_hi: string[];
  typical_verdict: Verdict;
  is_illustrative: true;
}

export interface ScamNewsItem {
  id: string;
  title_en: string;
  title_hi: string;
  summary_en: string;
  summary_hi: string;
  source_name_en: string;
  source_name_hi: string;
  published_date: string;
  url: string;
  is_illustrative: true;
}

export interface TrendingWebsite {
  id: string;
  site_hash: string;
  defanged_domain: string;
  category_en: string;
  category_hi: string;
  reasons_en: string[];
  reasons_hi: string[];
  verdict: Verdict;
  confidence: number;
  explanation_en: string;
  explanation_hi: string;
  flagged_at: string;
  is_illustrative: true;
}

export interface LinkCheckResult {
  defanged_host: string;
  verdict: Verdict;
  hint_label_en: string;
  hint_label_hi: string;
  reasons_en: string[];
  reasons_hi: string[];
  is_demo_rule_check: true;
}

export interface CallSummary {
  id: string;
  member_id: string;
  caller_hash: string;
  verdict: Verdict;
  confidence: number;
  scam_type: string;
  red_flags: string[];
  explanation_en: string;
  explanation_hi: string;
  advice_en: string;
  advice_hi: string;
  duration_seconds: number;
  created_at: string;
  is_illustrative: true;
}

export interface MemberCodeWordStatus {
  member_id: string;
  member_name: string;
  is_set: boolean;
  is_illustrative: true;
}

export interface PairingCodeInfo {
  code: string;
  supervisor_id: string;
  supervisor_name: string;
  expires_at: string;
  used: boolean;
}

export interface PairingPreview {
  code: string;
  supervisor_id: string;
  supervisor_name: string;
  is_illustrative?: boolean;
}

export interface EnrichedFamilyLink {
  link: FamilyLink;
  member_name: string;
  guardian_name: string;
}
