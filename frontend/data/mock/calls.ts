import type { CallSummary, MemberCodeWordStatus } from "@/types";

/**
 * Privacy-by-design flagged call summaries.
 * Strictly NO transcripts, audio, or raw phone numbers.
 */
export const MOCK_CALL_SUMMARIES: CallSummary[] = [
  {
    id: "call_01",
    member_id: "mem_dadi",
    caller_hash: "Caller #K72B",
    verdict: "scam",
    confidence: 0.91,
    scam_type: "Fake police or authority call",
    red_flags: ["Authority claim", "Urgency", "Secrecy", "Money request"],
    explanation_en:
      "Likely scam: caller claimed to be a cyber officer, warned of arrest over a parcel, and urged secrecy while asking for money.",
    explanation_hi:
      "संभावित धोखाधड़ी: कॉलर ने साइबर अधिकारी बनकर पार्सल मामले में गिरफ्तारी का डर दिखाया और परिवार से छिपाकर पैसे भेजने को कहा।",
    advice_en:
      "Reassure Dadi that real police or courts never demand money or secrecy on a call. Hang up and verify with family.",
    advice_hi:
      "दादी को बताएं कि असली पुलिस या अदालत कभी कॉल पर पैसे या गोपनीयता नहीं मांगती। फोन काटें और परिवार से बात करें।",
    duration_seconds: 135,
    created_at: "2026-12-03T10:20:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_02",
    member_id: "mem_maa",
    caller_hash: "Caller #T91H",
    verdict: "scam",
    confidence: 0.89,
    scam_type: "Electricity disconnection call",
    red_flags: ["Urgency", "Remote-app request", "Money request"],
    explanation_en:
      "Likely scam: caller warned power would be cut tonight and asked Maa to install a screen-sharing app to verify her bill.",
    explanation_hi:
      "संभावित धोखाधड़ी: कॉलर ने आज रात बिजली कटने की चेतावनी दी और बिल जांचने के नाम पर स्क्रीन-शेयरिंग ऐप इंस्टॉल करने को कहा।",
    advice_en:
      "Check the electricity bill only on the official provider app. Never install screen-sharing apps for an unknown caller.",
    advice_hi:
      "बिजली बिल केवल आधिकारिक ऐप पर जांचें। किसी अनजान कॉलर के कहने पर स्क्रीन-शेयरिंग ऐप कभी न डालें।",
    duration_seconds: 92,
    created_at: "2026-12-03T09:05:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_03",
    member_id: "mem_papa",
    caller_hash: "Caller #M49L",
    verdict: "scam",
    confidence: 0.88,
    scam_type: "Fake bank OTP call",
    red_flags: ["Authority claim", "Urgency", "OTP request"],
    explanation_en:
      "Likely scam: caller posed as bank staff and asked Papa to read out an SMS verification code to avoid pension suspension.",
    explanation_hi:
      "संभावित धोखाधड़ी: कॉलर ने बैंक कर्मचारी बनकर पेंशन रुकने का डर दिखाया और एसएमएस ओटीपी बताने को कहा।",
    advice_en:
      "Confirm no OTP was shared. Banks never ask for an OTP or PIN on an incoming phone call.",
    advice_hi:
      "पुष्टि करें कि कोई ओटीपी साझा नहीं किया गया। बैंक कभी भी कॉल पर ओटीपी या पिन नहीं पूछते।",
    duration_seconds: 74,
    created_at: "2026-12-02T16:25:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_04",
    member_id: "mem_dadi",
    caller_hash: "Caller #V83Q",
    verdict: "scam",
    confidence: 0.86,
    scam_type: "Relative in trouble / urgent plea",
    red_flags: ["Urgency", "Money request", "Unfamiliar caller"],
    explanation_en:
      "Likely scam: caller sounded urgent like a younger relative from a new number asking for immediate hospital transfer.",
    explanation_hi:
      "संभावित धोखाधड़ी: नए नंबर से रिश्तेदार जैसी घबराई आवाज में तुरंत अस्पताल के लिए पैसे भेजने का अनुरोध किया गया।",
    advice_en:
      "Ask for the family code-word, hang up, and call your relative directly on their saved phone number.",
    advice_hi:
      "अपना पारिवारिक कोड-वर्ड पूछें, फोन काटें और रिश्तेदार के सहेजे गए नंबर पर वापस कॉल करें।",
    duration_seconds: 58,
    created_at: "2026-12-02T11:40:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_05",
    member_id: "mem_papa",
    caller_hash: "Caller #R34D",
    verdict: "suspicious",
    confidence: 0.74,
    scam_type: "Courier & customs fee call",
    red_flags: ["Urgency", "Money request", "Automated prompt"],
    explanation_en:
      "Suspicious: automated-sounding call claimed a parcel was held at customs and asked to press a key to pay a clearance fee.",
    explanation_hi:
      "संदिग्ध: स्वचालित जैसी कॉल ने दावा किया कि पार्सल कस्टम में रुका है और शुल्क देने के लिए बटन दबाने को कहा।",
    advice_en:
      "Ignore unexpected customs fee calls unless you ordered a parcel and confirmed it in the shopping app.",
    advice_hi:
      "यदि आपने कोई पार्सल नहीं मंगाया है, तो ऐसे कस्टम शुल्क कॉल को अनदेखा करें।",
    duration_seconds: 46,
    created_at: "2026-12-01T15:10:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_06",
    member_id: "mem_maa",
    caller_hash: "Caller #N12P",
    verdict: "suspicious",
    confidence: 0.67,
    scam_type: "Unfamiliar caller verification",
    red_flags: ["Unfamiliar caller", "Urgency"],
    explanation_en:
      "Suspicious: unknown caller asked whether household details were updated for a local utility survey.",
    explanation_hi:
      "संदिग्ध: एक अनजान कॉलर ने स्थानीय सेवा सर्वेक्षण के नाम पर घर की जानकारी अपडेट करने को कहा।",
    advice_en:
      "Avoid sharing personal or banking details on unsolicited calls; verify through official channels first.",
    advice_hi:
      "अचानक आए कॉल पर निजी या बैंक विवरण न दें; पहले आधिकारिक माध्यम से जांच करें।",
    duration_seconds: 39,
    created_at: "2026-11-30T17:30:00+05:30",
    is_illustrative: true,
  },
  {
    id: "call_07_revoked",
    member_id: "mem_revoked_example",
    caller_hash: "Caller #Z99Q",
    verdict: "suspicious",
    confidence: 0.75,
    scam_type: "Unverified offer call",
    red_flags: ["Urgency"],
    explanation_en:
      "Suspicious: illustrative call for a revoked member link (must not appear to guardian).",
    explanation_hi:
      "संदिग्ध: रद्द लिंक वाले सदस्य की उदाहरण कॉल (अभिभावक को नहीं दिखनी चाहिए)।",
    advice_en: "Do not share personal details.",
    advice_hi: "निजी जानकारी साझा न करें।",
    duration_seconds: 30,
    created_at: "2026-12-03T06:00:00+05:30",
    is_illustrative: true,
  },
];

export const MOCK_CODE_WORD_STATUSES: MemberCodeWordStatus[] = [
  {
    member_id: "mem_maa",
    member_name: "Asha (Maa)",
    is_set: false,
    is_illustrative: true,
  },
  {
    member_id: "mem_papa",
    member_name: "Ramesh (Papa)",
    is_set: true,
    is_illustrative: true,
  },
  {
    member_id: "mem_dadi",
    member_name: "Meera (Dadi)",
    is_set: true,
    is_illustrative: true,
  },
];
