import type { TrendingWebsite } from "@/types";

/**
 * Illustrative trending suspicious websites.
 * Domains are strictly defanged (e.g. [.] instead of .) and NEVER rendered as links.
 */
export const MOCK_TRENDING_WEBSITES: TrendingWebsite[] = [
  {
    id: "web_01",
    site_hash: "Site #B82D",
    defanged_domain: "sbi-kyc-update[.]xyz",
    category_en: "Fake bank",
    category_hi: "नकली बैंक",
    reasons_en: ["Lookalike domain", "Unusual ending"],
    reasons_hi: ["मिलता-जुलता नकली डोमेन", "असामान्य डोमेन समाप्ति (.xyz)"],
    verdict: "scam",
    confidence: 0.92,
    explanation_en:
      "Likely scam: places a major Indian bank name inside an unofficial .xyz address to collect net-banking logins and OTPs.",
    explanation_hi:
      "संभावित धोखाधड़ी: नेट-बैंकिंग लॉगिन और ओटीपी लेने के लिए एक अनौपचारिक .xyz पते में भारतीय बैंक का नाम उपयोग किया गया है।",
    flagged_at: "2026-12-03",
    is_illustrative: true,
  },
  {
    id: "web_02",
    site_hash: "Site #P20W",
    defanged_domain: "festive-prize-spin[.]click",
    category_en: "Fake prize",
    category_hi: "नकली इनाम",
    reasons_en: ["Unusual ending", "No HTTPS"],
    reasons_hi: ["असामान्य डोमेन समाप्ति (.click)", "सुरक्षित HTTPS नहीं"],
    verdict: "scam",
    confidence: 0.89,
    explanation_en:
      "Likely scam: promises a surprise festive reward and asks visitors to approve a UPI payment request.",
    explanation_hi:
      "संभावित धोखाधड़ी: अचानक त्योहार इनाम का वादा करके यूपीआई भुगतान अनुरोध स्वीकार करने को कहता है।",
    flagged_at: "2026-12-02",
    is_illustrative: true,
  },
  {
    id: "web_03",
    site_hash: "Site #R55T",
    defanged_domain: "india-post-fee[.]top",
    category_en: "Fake delivery",
    category_hi: "नकली डिलीवरी",
    reasons_en: ["Lookalike domain", "Unusual ending"],
    reasons_hi: ["मिलता-जुलता नकली डोमेन", "असामान्य डोमेन समाप्ति (.top)"],
    verdict: "suspicious",
    confidence: 0.78,
    explanation_en:
      "Suspicious: imitates postal tracking on a .top domain and asks for a small redelivery fee by card.",
    explanation_hi:
      "संदिग्ध: .top डोमेन पर डाक ट्रैकिंग की नकल करके दोबारा डिलीवरी के लिए छोटा कार्ड शुल्क मांगता है।",
    flagged_at: "2026-12-01",
    is_illustrative: true,
  },
  {
    id: "web_04",
    site_hash: "Site #N64J",
    defanged_domain: "epfo-claim-9821[.]online",
    category_en: "Fake bank / pension",
    category_hi: "नकली बैंक / पेंशन पोर्टल",
    reasons_en: ["Lookalike domain", "Unusual ending", "No HTTPS"],
    reasons_hi: ["मिलता-जुलता नकली डोमेन", "असामान्य डोमेन", "सुरक्षित HTTPS नहीं"],
    verdict: "scam",
    confidence: 0.87,
    explanation_en:
      "Likely scam: combines a pension portal keyword with random digits on an unencrypted page asking for Aadhaar details.",
    explanation_hi:
      "संभावित धोखाधड़ी: आधार विवरण मांगने के लिए बिना एन्क्रिप्शन वाले पेज पर पेंशन पोर्टल के नाम के साथ अंक जोड़े गए हैं।",
    flagged_at: "2026-11-29",
    is_illustrative: true,
  },
  {
    id: "web_05",
    site_hash: "Site #K19M",
    defanged_domain: "bit[.]ly/kyc-alert-xxxx",
    category_en: "Fake bank",
    category_hi: "नकली बैंक",
    reasons_en: ["Link shortener"],
    reasons_hi: ["छोटा किया गया लिंक (शॉर्टनर)"],
    verdict: "suspicious",
    confidence: 0.73,
    explanation_en:
      "Suspicious: shortened link conceals the final website address until after you tap it.",
    explanation_hi:
      "संदिग्ध: छोटा लिंक टैप करने से पहले असली वेबसाइट का पता छिपाता है।",
    flagged_at: "2026-11-27",
    is_illustrative: true,
  },
];
