import type { ScamEvent } from "@/types";

/**
 * 12 illustrative flagged events (verdict: scam or suspicious) across 3 active members,
 * plus 1 safe item and 1 revoked-link item (both filtered out by lib/data/getFlaggedEvents).
 * Zero raw message text, call transcripts, audio, or raw phone numbers.
 */
export const MOCK_SCAM_EVENTS: ScamEvent[] = [
  {
    id: "evt_101",
    member_id: "mem_maa",
    kind: "sms",
    sender_hash: "Sender #A3F9",
    verdict: "scam",
    confidence: 0.93,
    scam_type: "Utility Cut-off Threat",
    red_flags: ["Tonight cut-off panic", "Unfamiliar sender", "Urgent callback"],
    explanation_en:
      "Likely scam: warns of an urgent electricity disconnection tonight and pressures the reader to contact an unfamiliar number.",
    explanation_hi:
      "संभावित धोखाधड़ी: आज रात बिजली कटने की चेतावनी देकर एक अनजान नंबर पर संपर्क करने का दबाव डाला गया है।",
    created_at: "2026-12-03T11:25:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_102",
    member_id: "mem_papa",
    kind: "screen",
    sender_hash: "Site #B82D",
    verdict: "scam",
    confidence: 0.91,
    scam_type: "Fake Bank KYC",
    red_flags: ["Lookalike web address", "Urgent KYC freeze", "Requests OTP"],
    explanation_en:
      "Likely scam: mimics a bank KYC update portal on an unofficial website address and asks for an OTP.",
    explanation_hi:
      "संभावित धोखाधड़ी: यह एक अनौपचारिक वेबसाइट पर बैंक केवाईसी अपडेट पेज की नकल करता है और ओटीपी मांगता है।",
    created_at: "2026-12-03T10:15:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_103",
    member_id: "mem_dadi",
    kind: "call",
    sender_hash: "Caller #K72B",
    verdict: "scam",
    confidence: 0.89,
    scam_type: "Fake Official / Impersonation",
    red_flags: ["Authority claim", "Secrecy demand", "Urgent transfer"],
    explanation_en:
      "Likely scam: an unfamiliar caller claimed to be an officer and asked for urgent money while discouraging checking with family.",
    explanation_hi:
      "संभावित धोखाधड़ी: एक अनजान कॉलर ने अधिकारी बनकर तुरंत पैसे भेजने को कहा और परिवार से बात न करने का दबाव बनाया।",
    created_at: "2026-12-03T08:40:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_104",
    member_id: "mem_maa",
    kind: "sms",
    sender_hash: "Sender #D18C",
    verdict: "suspicious",
    confidence: 0.74,
    scam_type: "Fake Bank KYC",
    red_flags: ["Shortened link", "Account freeze wording"],
    explanation_en:
      "Suspicious: claims a bank account needs urgent KYC renewal through a shortened web link.",
    explanation_hi:
      "संदिग्ध: एक छोटे लिंक के माध्यम से तुरंत बैंक केवाईसी नवीनीकरण करने का दावा किया गया है।",
    created_at: "2026-12-02T19:30:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_105",
    member_id: "mem_papa",
    kind: "call",
    sender_hash: "Caller #M49L",
    verdict: "scam",
    confidence: 0.87,
    scam_type: "Fake Bank KYC",
    red_flags: ["OTP request", "Pension anxiety", "Unknown caller"],
    explanation_en:
      "Likely scam: caller asked for a 6-digit verification code over the phone to keep senior-citizen banking active.",
    explanation_hi:
      "संभावित धोखाधड़ी: कॉलर ने वरिष्ठ नागरिक बैंकिंग चालू रखने के नाम पर फोन पर 6-अंकीय कोड बताने को कहा।",
    created_at: "2026-12-02T16:10:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_106",
    member_id: "mem_dadi",
    kind: "sms",
    sender_hash: "Sender #R55T",
    verdict: "suspicious",
    confidence: 0.78,
    scam_type: "Courier & Customs Fee",
    red_flags: ["Small fee bait", "Unfamiliar link"],
    explanation_en:
      "Suspicious: asks for a small redelivery payment on an unfamiliar page for an unexpected parcel.",
    explanation_hi:
      "संदिग्ध: किसी अनपेक्षित पार्सल की डिलीवरी के लिए एक अनजान पेज पर छोटा शुल्क भरने को कहा गया है।",
    created_at: "2026-12-02T11:20:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_107",
    member_id: "mem_maa",
    kind: "screen",
    sender_hash: "Site #P20W",
    verdict: "scam",
    confidence: 0.90,
    scam_type: "Prize & Lottery Bait",
    red_flags: ["Unexpected prize", "Asks for UPI PIN", "Countdown pressure"],
    explanation_en:
      "Likely scam: festive reward banner claims a cash win and asks to approve a UPI request to receive it.",
    explanation_hi:
      "संभावित धोखाधड़ी: त्योहार इनाम बैनर में नकद जीत का दावा करके पैसे पाने के लिए यूपीआई पिन मंजूरी मांगी जा रही है।",
    created_at: "2026-12-01T18:05:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_108",
    member_id: "mem_papa",
    kind: "screen",
    sender_hash: "Site #N64J",
    verdict: "suspicious",
    confidence: 0.71,
    scam_type: "Fake Bank KYC",
    red_flags: ["Missing HTTPS", "Asks for Aadhaar details"],
    explanation_en:
      "Suspicious: unencrypted web page opened from a search ad asking for Aadhaar and banking details.",
    explanation_hi:
      "संदिग्ध: खोज विज्ञापन से खुला बिना एन्क्रिप्शन वाला पेज जो आधार और बैंक विवरण मांग रहा है।",
    created_at: "2026-12-01T14:45:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_109",
    member_id: "mem_dadi",
    kind: "call",
    sender_hash: "Caller #V83Q",
    verdict: "scam",
    confidence: 0.86,
    scam_type: "Relative in Trouble",
    red_flags: ["Emergency panic", "New unknown caller", "Urgent UPI plea"],
    explanation_en:
      "Likely scam: unfamiliar caller pretended to be a relative in an emergency asking for immediate money without verifying.",
    explanation_hi:
      "संभावित धोखाधड़ी: अनजान कॉलर ने आपात स्थिति में रिश्तेदार बनकर बिना जांच के तुरंत पैसे भेजने का अनुरोध किया।",
    created_at: "2026-11-30T20:10:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_110",
    member_id: "mem_maa",
    kind: "call",
    sender_hash: "Caller #T91H",
    verdict: "suspicious",
    confidence: 0.69,
    scam_type: "Utility Cut-off Threat",
    red_flags: ["Remote app suggestion", "Bill deadline claim"],
    explanation_en:
      "Suspicious: caller suggested installing a screen-sharing helper app to verify a household utility bill.",
    explanation_hi:
      "संदिग्ध: कॉलर ने बिजली बिल जांचने के नाम पर स्क्रीन-शेयरिंग ऐप इंस्टॉल करने का सुझाव दिया।",
    created_at: "2026-11-29T15:30:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_111",
    member_id: "mem_papa",
    kind: "sms",
    sender_hash: "Sender #G37X",
    verdict: "suspicious",
    confidence: 0.73,
    scam_type: "Courier & Customs Fee",
    red_flags: ["Customs hold claim", "Unusual domain ending"],
    explanation_en:
      "Suspicious: claims an international parcel is held and links to an unfamiliar payment domain.",
    explanation_hi:
      "संदिग्ध: दावा किया गया कि पार्सल कस्टम में रुका है और एक असामान्य वेबसाइट लिंक दिया गया है।",
    created_at: "2026-11-28T12:00:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_112",
    member_id: "mem_dadi",
    kind: "screen",
    sender_hash: "Site #L08Z",
    verdict: "scam",
    confidence: 0.90,
    scam_type: "Prize & Lottery Bait",
    red_flags: ["Fake virus alert", "Unverified download prompt"],
    explanation_en:
      "Likely scam: pop-up on a video page warned of device viruses and pushed an unverified app download.",
    explanation_hi:
      "संभावित धोखाधड़ी: वीडियो पेज पर पॉप-अप ने फोन में वायरस की चेतावनी देकर एक अनजान ऐप डाउनलोड करने को कहा।",
    created_at: "2026-11-22T10:00:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_113_safe_excluded",
    member_id: "mem_papa",
    kind: "sms",
    sender_hash: "Sender #C41E",
    verdict: "safe",
    confidence: 0.95,
    scam_type: "Routine Delivery Notice",
    red_flags: [],
    explanation_en:
      "Looks safe: routine notice with no payment link or urgency pressure.",
    explanation_hi:
      "सुरक्षित प्रतीत होता है: सामान्य सूचना, इसमें कोई भुगतान लिंक या दबाव नहीं है।",
    created_at: "2026-12-03T07:00:00+05:30",
    is_illustrative: true,
  },
  {
    id: "evt_114_revoked_excluded",
    member_id: "mem_revoked_example",
    kind: "sms",
    sender_hash: "Sender #Z99Q",
    verdict: "suspicious",
    confidence: 0.76,
    scam_type: "Unverified Prize Offer",
    red_flags: ["Prize bait", "Unfamiliar sender"],
    explanation_en:
      "Suspicious: illustrative event for a revoked member link (must not appear to guardian).",
    explanation_hi:
      "संदिग्ध: रद्द किए गए लिंक वाले सदस्य का उदाहरण (अभिभावक को नहीं दिखना चाहिए)।",
    created_at: "2026-12-03T06:00:00+05:30",
    is_illustrative: true,
  },
];
