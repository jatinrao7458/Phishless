import {
  MOCK_CALL_SUMMARIES,
  MOCK_CODE_WORD_STATUSES,
  MOCK_FAMILY_LINKS,
  MOCK_PROFILES,
  MOCK_SCAM_EVENTS,
  MOCK_SCAM_NEWS,
  MOCK_SCAM_TYPES,
  MOCK_TRENDING_WEBSITES,
} from "@/data/mock";
import type {
  CallSummary,
  ConsentType,
  EnrichedFamilyLink,
  FamilyLink,
  LinkCheckResult,
  MemberCodeWordStatus,
  PairingCodeInfo,
  PairingPreview,
  Profile,
  ScamEvent,
  ScamNewsItem,
  ScamTypeInfo,
  TrendingWebsite,
  UserRole,
  Verdict,
} from "@/types";

const DEFAULT_SUPERVISOR_ID = "sup_guardian_1";
const SAFE_OVERRIDES_KEY = "phishless_marked_safe_ids_v1";
const REVOKED_LINKS_KEY = "phishless_revoked_link_ids_v1";
const MEMBER_DELETED_KEY = "phishless_member_deleted_ids_v1";
const PAIRING_CODES_KEY = "phishless_pairing_codes_v1";
const CREATED_LINKS_KEY = "phishless_created_links_v1";
const EXTRA_PROFILES_KEY = "phishless_extra_profiles_v1";
const PAIRING_ATTEMPTS_KEY = "phishless_pairing_attempts_v1";

const inMemorySafeIds = new Set<string>();
const inMemoryRevokedLinkIds = new Set<string>();
const inMemoryMemberDeletedIds = new Set<string>();
let inMemoryPairingCodes: PairingCodeInfo[] = [];
let inMemoryCreatedLinks: FamilyLink[] = [];
let inMemoryExtraProfiles: Profile[] = [];
let inMemoryPairingAttempts: { count: number; lockedUntil: number } = {
  count: 0,
  lockedUntil: 0,
};

function readIdSet(key: string, memorySet: Set<string>): Set<string> {
  const combined = new Set(memorySet);
  if (typeof window !== "undefined") {
    try {
      const raw = window.sessionStorage.getItem(key);
      if (raw) {
        const parsed = JSON.parse(raw) as string[];
        if (Array.isArray(parsed)) {
          for (const id of parsed) combined.add(id);
        }
      }
    } catch {
      // Ignore storage restrictions
    }
  }
  return combined;
}

function persistId(key: string, memorySet: Set<string>, id: string) {
  memorySet.add(id);
  if (typeof window !== "undefined") {
    try {
      const next = Array.from(readIdSet(key, memorySet));
      window.sessionStorage.setItem(key, JSON.stringify(next));
    } catch {
      // Ignore storage restrictions
    }
  }
}

function readExtraProfiles(): Profile[] {
  if (typeof window === "undefined") return inMemoryExtraProfiles;
  try {
    const raw = window.sessionStorage.getItem(EXTRA_PROFILES_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Profile[];
      if (Array.isArray(parsed)) return parsed;
    }
  } catch {
    // Ignore storage restrictions
  }
  return inMemoryExtraProfiles;
}

function saveExtraProfile(profile: Profile) {
  const existing = readExtraProfiles().filter((p) => p.id !== profile.id);
  const next = [...existing, profile];
  inMemoryExtraProfiles = next;
  if (typeof window !== "undefined") {
    try {
      window.sessionStorage.setItem(EXTRA_PROFILES_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage restrictions
    }
  }
}

function getAllProfilesMerged(): Profile[] {
  const extras = readExtraProfiles();
  const extraIds = new Set(extras.map((p) => p.id));
  return [
    ...MOCK_PROFILES.filter((p) => !extraIds.has(p.id)),
    ...extras,
  ];
}

function getEffectiveLinks(): FamilyLink[] {
  const revokedIds = readIdSet(REVOKED_LINKS_KEY, inMemoryRevokedLinkIds);
  let createdLinks = inMemoryCreatedLinks;
  if (typeof window !== "undefined") {
    try {
      const raw = window.sessionStorage.getItem(CREATED_LINKS_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as FamilyLink[];
        if (Array.isArray(parsed)) createdLinks = parsed;
      }
    } catch {
      // Ignore storage restrictions
    }
  }

  // Latest created link for a (supervisor, member) pair supersedes earlier mock link
  const overriddenPairs = new Set(
    createdLinks.map((l) => `${l.supervisor}::${l.member}`)
  );
  const baseLinks = MOCK_FAMILY_LINKS.filter(
    (l) => !overriddenPairs.has(`${l.supervisor}::${l.member}`)
  );

  const combined = [...baseLinks, ...createdLinks];
  return combined.map((link) =>
    revokedIds.has(link.id) ? { ...link, status: "revoked" } : link
  );
}

function getActiveMemberIdSet(
  links: FamilyLink[],
  supervisorId: string
): Set<string> {
  return new Set(
    links
      .filter(
        (link) =>
          link.supervisor === supervisorId && link.status === "active"
      )
      .map((link) => link.member)
  );
}

/**
 * Returns family links for the guardian, reflecting any live revocations.
 */
export async function getLinks(
  supervisorId: string = DEFAULT_SUPERVISOR_ID
): Promise<FamilyLink[]> {
  return getEffectiveLinks().filter(
    (link) => link.supervisor === supervisorId
  );
}

/**
 * Returns only family members with an active, consented link (Rule 4).
 */
export async function getMembers(
  supervisorId: string = DEFAULT_SUPERVISOR_ID
): Promise<Profile[]> {
  const activeMemberIds = getActiveMemberIdSet(
    getEffectiveLinks(),
    supervisorId
  );
  return getAllProfilesMerged().filter(
    (profile) =>
      profile.role === "member" && activeMemberIds.has(profile.id)
  );
}

/**
 * Returns ONLY flagged events (verdict: suspicious or scam) strictly for
 * members with an active consented link (Rule 4). Safe items are never listed.
 */
export async function getFlaggedEvents(
  supervisorId: string = DEFAULT_SUPERVISOR_ID
): Promise<ScamEvent[]> {
  const activeMemberIds = getActiveMemberIdSet(
    getEffectiveLinks(),
    supervisorId
  );
  const safeOverrides = readIdSet(SAFE_OVERRIDES_KEY, inMemorySafeIds);

  return MOCK_SCAM_EVENTS.filter(
    (event) =>
      activeMemberIds.has(event.member_id) &&
      (event.verdict === "suspicious" || event.verdict === "scam") &&
      !safeOverrides.has(event.id)
  ).sort(
    (a, b) =>
      new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  );
}

/**
 * Marks a flagged event as safe so it is removed from the guardian's flagged feed.
 */
export async function markEventAsSafe(
  eventId: string
): Promise<{ ok: true; eventId: string }> {
  persistId(SAFE_OVERRIDES_KEY, inMemorySafeIds, eventId);
  return { ok: true, eventId };
}

export interface MemberDashboardData {
  activeLink: FamilyLink | null;
  guardianName: string | null;
  events: ScamEvent[];
}

/**
 * Fetches a member's own active guardian link (name only) and their own
 * flagged warnings (suspicious or scam only, minus any removed from history).
 */
export async function getMemberDashboardData(
  memberId: string
): Promise<MemberDashboardData> {
  const effectiveLinks = getEffectiveLinks();
  const activeLink =
    effectiveLinks.find(
      (link) => link.member === memberId && link.status === "active"
    ) ?? null;

  const guardianProfile = activeLink
    ? MOCK_PROFILES.find((p) => p.id === activeLink.supervisor) ?? null
    : null;

  const safeOverrides = readIdSet(SAFE_OVERRIDES_KEY, inMemorySafeIds);
  const memberDeleted = readIdSet(
    MEMBER_DELETED_KEY,
    inMemoryMemberDeletedIds
  );

  const events = MOCK_SCAM_EVENTS.filter(
    (event) =>
      event.member_id === memberId &&
      (event.verdict === "suspicious" || event.verdict === "scam") &&
      !safeOverrides.has(event.id) &&
      !memberDeleted.has(event.id)
  ).sort(
    (a, b) =>
      new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  );

  return {
    activeLink,
    guardianName: guardianProfile?.name ?? null,
    events,
  };
}

/**
 * Revokes an active family link immediately (Rule 4).
 */
export async function revokeFamilyLink(
  linkId: string
): Promise<{ ok: true; linkId: string }> {
  persistId(REVOKED_LINKS_KEY, inMemoryRevokedLinkIds, linkId);
  return { ok: true, linkId };
}

/**
 * Removes an event from the member's own warning history.
 */
export async function deleteMemberEvent(
  eventId: string
): Promise<{ ok: true; eventId: string }> {
  persistId(MEMBER_DELETED_KEY, inMemoryMemberDeletedIds, eventId);
  return { ok: true, eventId };
}

/**
 * Helper to restore mock demo link/event overrides during testing.
 */
export async function resetMockDemoState(): Promise<void> {
  inMemorySafeIds.clear();
  inMemoryRevokedLinkIds.clear();
  inMemoryMemberDeletedIds.clear();
  inMemoryPairingCodes = [];
  inMemoryCreatedLinks = [];
  inMemoryExtraProfiles = [];
  inMemoryPairingAttempts = { count: 0, lockedUntil: 0 };
  if (typeof window !== "undefined") {
    try {
      window.sessionStorage.removeItem(SAFE_OVERRIDES_KEY);
      window.sessionStorage.removeItem(REVOKED_LINKS_KEY);
      window.sessionStorage.removeItem(MEMBER_DELETED_KEY);
      window.sessionStorage.removeItem(PAIRING_CODES_KEY);
      window.sessionStorage.removeItem(CREATED_LINKS_KEY);
      window.sessionStorage.removeItem(EXTRA_PROFILES_KEY);
      window.sessionStorage.removeItem(PAIRING_ATTEMPTS_KEY);
    } catch {
      // Ignore storage restrictions
    }
  }
}

export async function getScamTypes(): Promise<ScamTypeInfo[]> {
  return MOCK_SCAM_TYPES;
}

export async function getScamNews(): Promise<ScamNewsItem[]> {
  return MOCK_SCAM_NEWS;
}

export async function getTrendingWebsites(): Promise<TrendingWebsite[]> {
  return MOCK_TRENDING_WEBSITES;
}

export async function getCallSummaries(
  supervisorId: string = DEFAULT_SUPERVISOR_ID
): Promise<CallSummary[]> {
  const activeMemberIds = getActiveMemberIdSet(
    getEffectiveLinks(),
    supervisorId
  );
  return MOCK_CALL_SUMMARIES.filter(
    (call) =>
      activeMemberIds.has(call.member_id) &&
      (call.verdict === "suspicious" || call.verdict === "scam")
  ).sort(
    (a, b) =>
      new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  );
}

export interface CallsPageData {
  calls: CallSummary[];
  members: Profile[];
  codeWordStatuses: MemberCodeWordStatus[];
}

/**
 * Fetches role-scoped flagged call summaries (NO transcripts or audio)
 * and family code-word status per visible member.
 */
export async function getCallsPageData(
  userId: string,
  role: UserRole
): Promise<CallsPageData> {
  if (role === "supervisor") {
    const activeMemberIds = getActiveMemberIdSet(getEffectiveLinks(), userId);
    const members = MOCK_PROFILES.filter(
      (p) => p.role === "member" && activeMemberIds.has(p.id)
    );
    const calls = MOCK_CALL_SUMMARIES.filter(
      (call) =>
        activeMemberIds.has(call.member_id) &&
        (call.verdict === "suspicious" || call.verdict === "scam")
    ).sort(
      (a, b) =>
        new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
    );
    const codeWordStatuses = MOCK_CODE_WORD_STATUSES.filter((cw) =>
      activeMemberIds.has(cw.member_id)
    );
    return { calls, members, codeWordStatuses };
  }

  const memberProfile = MOCK_PROFILES.find((p) => p.id === userId) ?? null;
  const calls = MOCK_CALL_SUMMARIES.filter(
    (call) =>
      call.member_id === userId &&
      (call.verdict === "suspicious" || call.verdict === "scam")
  ).sort(
    (a, b) =>
      new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  );
  const codeWordStatuses = MOCK_CODE_WORD_STATUSES.filter(
    (cw) => cw.member_id === userId
  );

  return {
    calls,
    members: memberProfile ? [memberProfile] : [],
    codeWordStatuses,
  };
}

export interface WarnedWebsitesData {
  events: ScamEvent[];
  members: Profile[];
}

/**
 * Returns flagged website/screen events (kind === "screen") scoped by role
 * and active consented links (Rule 4).
 */
export async function getWarnedWebsitesForUser(
  userId: string,
  role: UserRole
): Promise<WarnedWebsitesData> {
  const safeOverrides = readIdSet(SAFE_OVERRIDES_KEY, inMemorySafeIds);

  if (role === "supervisor") {
    const activeMemberIds = getActiveMemberIdSet(getEffectiveLinks(), userId);
    const members = MOCK_PROFILES.filter(
      (p) => p.role === "member" && activeMemberIds.has(p.id)
    );
    const events = MOCK_SCAM_EVENTS.filter(
      (evt) =>
        evt.kind === "screen" &&
        activeMemberIds.has(evt.member_id) &&
        (evt.verdict === "suspicious" || evt.verdict === "scam") &&
        !safeOverrides.has(evt.id)
    ).sort(
      (a, b) =>
        new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
    );
    return { events, members };
  }

  const memberDeleted = readIdSet(
    MEMBER_DELETED_KEY,
    inMemoryMemberDeletedIds
  );
  const memberProfile = MOCK_PROFILES.find((p) => p.id === userId) ?? null;
  const events = MOCK_SCAM_EVENTS.filter(
    (evt) =>
      evt.kind === "screen" &&
      evt.member_id === userId &&
      (evt.verdict === "suspicious" || evt.verdict === "scam") &&
      !safeOverrides.has(evt.id) &&
      !memberDeleted.has(evt.id)
  ).sort(
    (a, b) =>
      new Date(b.created_at).getTime() - new Date(a.created_at).getTime()
  );

  return {
    events,
    members: memberProfile ? [memberProfile] : [],
  };
}

const OFFICIAL_INDIAN_BRAND_DOMAINS = [
  "sbi.co.in",
  "onlinesbi.sbi",
  "hdfcbank.com",
  "icicibank.com",
  "axisbank.com",
  "kotak.com",
  "pnbindia.in",
  "bankofbaroda.in",
  "paytm.com",
  "phonepe.com",
  "npci.org.in",
  "uidai.gov.in",
  "epfindia.gov.in",
  "irctc.co.in",
  "indiapost.gov.in",
  "cybercrime.gov.in",
];

const LINK_SHORTENER_DOMAINS = [
  "bit.ly",
  "tinyurl.com",
  "t.co",
  "rb.gy",
  "is.gd",
  "cutt.ly",
  "shorturl.at",
  "ow.ly",
];

const UNUSUAL_ENDINGS = [
  ".xyz",
  ".top",
  ".click",
  ".loan",
  ".buzz",
  ".tk",
  ".ml",
  ".gq",
  ".cf",
  ".work",
  ".online",
  ".site",
  ".support",
];

const INDIAN_BRAND_KEYWORDS = [
  "sbi",
  "onlinesbi",
  "hdfc",
  "icici",
  "axis",
  "kotak",
  "pnb",
  "paytm",
  "phonepe",
  "gpay",
  "upi",
  "npci",
  "aadhaar",
  "uidai",
  "epfo",
  "irctc",
  "indiapost",
  "lic",
];

function isHostMatch(host: string, domain: string): boolean {
  return host === domain || host.endsWith(`.${domain}`);
}

function defangHost(host: string): string {
  return host.replaceAll(".", "[.]");
}

/**
 * Evaluates a pasted link using local in-browser rules in mock mode.
 * Does NOT call any third-party service and does NOT store pasted links.
 * Ready to be swapped for a backend API call later.
 */
export async function checkLink(rawInput: string): Promise<LinkCheckResult> {
  const trimmed = rawInput.trim();
  const explicitHttp = /^http:\/\//i.test(trimmed);
  const candidate = /^https?:\/\//i.test(trimmed)
    ? trimmed
    : `https://${trimmed}`;

  let parsed: URL;
  try {
    parsed = new URL(candidate);
  } catch {
    return {
      defanged_host: "invalid-link",
      verdict: "suspicious",
      hint_label_en: "Suspicious",
      hint_label_hi: "संदिग्ध",
      reasons_en: ["Could not read a valid website address from this text."],
      reasons_hi: ["इस पाठ से कोई मान्य वेबसाइट पता नहीं पढ़ा जा सका।"],
      is_demo_rule_check: true,
    };
  }

  const host = parsed.hostname.toLowerCase();
  const safeDefanged = defangHost(host);
  const isOfficialBrandDomain = OFFICIAL_INDIAN_BRAND_DOMAINS.some((domain) =>
    isHostMatch(host, domain)
  );

  const reasonsEn: string[] = [];
  const reasonsHi: string[] = [];
  let score = 0;

  // 1. Missing HTTPS
  if (explicitHttp || parsed.protocol === "http:") {
    score += 2;
    reasonsEn.push("Missing secure HTTPS connection (uses plain http://).");
    reasonsHi.push("सुरक्षित HTTPS कनेक्शन नहीं है (केवल http:// उपयोग करता है)।");
  }

  // 2. Link shortener
  if (LINK_SHORTENER_DOMAINS.some((s) => isHostMatch(host, s))) {
    score += 2;
    reasonsEn.push(
      "Uses a link shortener that hides the real destination website."
    );
    reasonsHi.push(
      "यह एक लिंक शॉर्टनर का उपयोग करता है जो असली वेबसाइट का पता छिपाता है।"
    );
  }

  // 3. Unusual ending
  if (UNUSUAL_ENDINGS.some((tld) => host.endsWith(tld))) {
    score += 2;
    reasonsEn.push(
      "Uses an unusual website ending often seen in temporary scam pages."
    );
    reasonsHi.push(
      "यह एक असामान्य वेबसाइट समाप्ति उपयोग करता है जो अक्सर अस्थायी धोखाधड़ी पेजों में दिखती है।"
    );
  }

  // 4. Lots of digits in host
  const digitCount = (host.match(/\d/g) ?? []).length;
  if (digitCount >= 4 && !isOfficialBrandDomain) {
    score += 2;
    reasonsEn.push(
      `Contains many digits in the web address (${digitCount} numbers), which is uncommon for official portals.`
    );
    reasonsHi.push(
      `वेब पते में कई अंक (${digitCount} संख्याएँ) हैं, जो आधिकारिक पोर्टल में सामान्य नहीं हैं।`
    );
  }

  // 5. Lookalike of well-known Indian brand
  const matchedBrand = INDIAN_BRAND_KEYWORDS.find((kw) => host.includes(kw));
  if (matchedBrand && !isOfficialBrandDomain) {
    score += 3;
    reasonsEn.push(
      `Contains "${matchedBrand.toUpperCase()}" in the address, but does not match the official Indian brand domain.`
    );
    reasonsHi.push(
      `पते में "${matchedBrand.toUpperCase()}" नाम शामिल है, लेकिन यह आधिकारिक भारतीय ब्रांड डोमेन से मेल नहीं खाता।`
    );
  }

  let verdict: Verdict = "safe";
  let hintEn = "Likely safe";
  let hintHi = "संभवतः सुरक्षित";

  if (score >= 3) {
    verdict = "scam";
    hintEn = "Likely scam";
    hintHi = "संभावित धोखाधड़ी";
  } else if (score >= 1) {
    verdict = "suspicious";
    hintEn = "Suspicious";
    hintHi = "संदिग्ध";
  } else if (isOfficialBrandDomain) {
    reasonsEn.push(
      "Uses HTTPS and matches a recognized official Indian service domain."
    );
    reasonsHi.push(
      "HTTPS का उपयोग करता है और एक मान्यता प्राप्त आधिकारिक भारतीय सेवा डोमेन से मेल खाता है।"
    );
  } else {
    reasonsEn.push(
      "Uses HTTPS and did not trigger shortener, unusual ending, digit, or lookalike rules."
    );
    reasonsHi.push(
      "HTTPS का उपयोग करता है और इसमें शॉर्टनर, असामान्य समाप्ति, अधिक अंक या नकली नाम के संकेत नहीं मिले।"
    );
  }

  return {
    defanged_host: safeDefanged,
    verdict,
    hint_label_en: hintEn,
    hint_label_hi: hintHi,
    reasons_en: reasonsEn,
    reasons_hi: reasonsHi,
    is_demo_rule_check: true,
  };
}

// ---------------------------------------------------------------------------
// Pairing & Consent Flow (matches future backend API shape)
// ---------------------------------------------------------------------------

const MAX_PAIRING_ATTEMPTS = 4;
const LOCKOUT_DURATION_MS = 5 * 60 * 1000;
const CODE_TTL_MS = 10 * 60 * 1000;

function readPairingCodes(): PairingCodeInfo[] {
  if (typeof window === "undefined") return inMemoryPairingCodes;
  try {
    const raw = window.sessionStorage.getItem(PAIRING_CODES_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as PairingCodeInfo[];
      if (Array.isArray(parsed)) return parsed;
    }
  } catch {
    // Ignore storage restrictions
  }
  return inMemoryPairingCodes;
}

function writePairingCodes(codes: PairingCodeInfo[]) {
  inMemoryPairingCodes = codes;
  if (typeof window !== "undefined") {
    try {
      window.sessionStorage.setItem(PAIRING_CODES_KEY, JSON.stringify(codes));
    } catch {
      // Ignore storage restrictions
    }
  }
}

function readPairingAttempts(): { count: number; lockedUntil: number } {
  if (typeof window === "undefined") return inMemoryPairingAttempts;
  try {
    const raw = window.sessionStorage.getItem(PAIRING_ATTEMPTS_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as {
        count?: number;
        lockedUntil?: number;
      };
      return {
        count: typeof parsed.count === "number" ? parsed.count : 0,
        lockedUntil:
          typeof parsed.lockedUntil === "number" ? parsed.lockedUntil : 0,
      };
    }
  } catch {
    // Ignore storage restrictions
  }
  return inMemoryPairingAttempts;
}

function writePairingAttempts(state: { count: number; lockedUntil: number }) {
  inMemoryPairingAttempts = state;
  if (typeof window !== "undefined") {
    try {
      window.sessionStorage.setItem(
        PAIRING_ATTEMPTS_KEY,
        JSON.stringify(state)
      );
    } catch {
      // Ignore storage restrictions
    }
  }
}

function recordFailedPairingAttempt(): boolean {
  const prev = readPairingAttempts();
  const now = Date.now();
  const baseCount = prev.lockedUntil > 0 && now >= prev.lockedUntil ? 0 : prev.count;
  const nextCount = baseCount + 1;
  const lockedUntil =
    nextCount >= MAX_PAIRING_ATTEMPTS ? now + LOCKOUT_DURATION_MS : 0;
  writePairingAttempts({ count: nextCount, lockedUntil });
  return lockedUntil > now;
}

/**
 * Guardian creates a single-use 6-digit pairing code valid for 10 minutes.
 */
export async function createPairingCode(
  supervisorId: string,
  supervisorName: string
): Promise<PairingCodeInfo> {
  const code = String(Math.floor(100000 + Math.random() * 900000));
  const created: PairingCodeInfo = {
    code,
    supervisor_id: supervisorId,
    supervisor_name: supervisorName,
    expires_at: new Date(Date.now() + CODE_TTL_MS).toISOString(),
    used: false,
  };

  // Mark older unused codes for this supervisor as superseded and store new one
  const existing = readPairingCodes().map((item) =>
    item.supervisor_id === supervisorId && !item.used
      ? { ...item, used: true }
      : item
  );
  writePairingCodes([...existing, created]);
  return created;
}

export interface PreviewPairingResponse {
  ok: boolean;
  errorReason: "invalid_or_expired" | "locked_out" | null;
  preview: PairingPreview | null;
}

/**
 * Member previews who is asking and what is shared BEFORE consenting.
 * Never discloses whether a wrong code was non-existent, expired, or used.
 */
export async function previewPairingCode(
  rawCode: string
): Promise<PreviewPairingResponse> {
  const attempts = readPairingAttempts();
  const now = Date.now();
  if (attempts.lockedUntil > now) {
    return { ok: false, errorReason: "locked_out", preview: null };
  }

  const normalized = rawCode.replace(/\D/g, "").slice(0, 6);
  const codes = readPairingCodes();
  const match = codes.find(
    (c) =>
      c.code === normalized &&
      !c.used &&
      new Date(c.expires_at).getTime() > now
  );

  if (!match) {
    const lockedOut = recordFailedPairingAttempt();
    return {
      ok: false,
      errorReason: lockedOut ? "locked_out" : "invalid_or_expired",
      preview: null,
    };
  }

  writePairingAttempts({ count: 0, lockedUntil: 0 });
  return {
    ok: true,
    errorReason: null,
    preview: {
      code: match.code,
      supervisor_id: match.supervisor_id,
      supervisor_name: match.supervisor_name,
      is_illustrative: true,
    },
  };
}

export interface AcceptPairingInput {
  code: string;
  memberId: string;
  memberName: string;
  memberLanguage: Profile["language"];
  consentType: ConsentType;
}

export interface AcceptPairingResponse {
  ok: boolean;
  errorReason: "invalid_or_expired" | "locked_out" | null;
  link: FamilyLink | null;
}

/**
 * Member accepts consent and links with the guardian (single-use code).
 */
export async function acceptPairingCode({
  code,
  memberId,
  memberName,
  memberLanguage,
  consentType,
}: AcceptPairingInput): Promise<AcceptPairingResponse> {
  const attempts = readPairingAttempts();
  const now = Date.now();
  if (attempts.lockedUntil > now) {
    return { ok: false, errorReason: "locked_out", link: null };
  }

  const normalized = code.replace(/\D/g, "").slice(0, 6);
  const codes = readPairingCodes();
  const matchIndex = codes.findIndex(
    (c) =>
      c.code === normalized &&
      !c.used &&
      new Date(c.expires_at).getTime() > now
  );

  if (matchIndex === -1) {
    const lockedOut = recordFailedPairingAttempt();
    return {
      ok: false,
      errorReason: lockedOut ? "locked_out" : "invalid_or_expired",
      link: null,
    };
  }

  const match = codes[matchIndex];
  const updatedCodes = codes.map((c, idx) =>
    idx === matchIndex ? { ...c, used: true } : c
  );
  writePairingCodes(updatedCodes);
  writePairingAttempts({ count: 0, lockedUntil: 0 });

  saveExtraProfile({
    id: memberId,
    name: memberName,
    role: "member",
    language: memberLanguage,
    is_illustrative: true,
  });

  const newLink: FamilyLink = {
    id: `link_pair_${Date.now()}`,
    supervisor: match.supervisor_id,
    member: memberId,
    status: "active",
    consent_type: consentType,
    consent_at: new Date().toISOString(),
    is_illustrative: true,
  };

  let createdLinks = inMemoryCreatedLinks;
  if (typeof window !== "undefined") {
    try {
      const raw = window.sessionStorage.getItem(CREATED_LINKS_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as FamilyLink[];
        if (Array.isArray(parsed)) createdLinks = parsed;
      }
    } catch {
      // Ignore storage restrictions
    }
  }

  const nextCreated = [
    ...createdLinks.filter(
      (l) => !(l.supervisor === match.supervisor_id && l.member === memberId)
    ),
    newLink,
  ];
  inMemoryCreatedLinks = nextCreated;
  if (typeof window !== "undefined") {
    try {
      window.sessionStorage.setItem(
        CREATED_LINKS_KEY,
        JSON.stringify(nextCreated)
      );
    } catch {
      // Ignore storage restrictions
    }
  }

  return { ok: true, errorReason: null, link: newLink };
}

/**
 * Lists family links (pending, active, revoked) with display names only.
 */
export async function listLinks(
  userId: string,
  role: UserRole
): Promise<EnrichedFamilyLink[]> {
  const profiles = getAllProfilesMerged();
  const profileNameById = new Map(profiles.map((p) => [p.id, p.name]));
  const allLinks = getEffectiveLinks();

  const relevant =
    role === "supervisor"
      ? allLinks.filter((l) => l.supervisor === userId)
      : allLinks.filter((l) => l.member === userId);

  return relevant.map((link) => ({
    link,
    member_name: profileNameById.get(link.member) ?? "Family Member",
    guardian_name: profileNameById.get(link.supervisor) ?? "Guardian",
  }));
}

/**
 * Revokes a link immediately (alias matching backend plan name).
 */
export async function revokeLink(
  linkId: string
): Promise<{ ok: true; linkId: string }> {
  return revokeFamilyLink(linkId);
}

/**
 * Mock helper so expiry can be tested immediately without waiting 10 minutes.
 */
export async function expireMockPairingCode(code: string): Promise<void> {
  const updated = readPairingCodes().map((c) =>
    c.code === code
      ? { ...c, expires_at: new Date(Date.now() - 1000).toISOString() }
      : c
  );
  writePairingCodes(updated);
}
