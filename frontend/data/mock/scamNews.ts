import type { ScamNewsItem } from "@/types";

/**
 * Placeholder structure ready for a verified public advisory / news feed later.
 * All entries here are clearly marked illustrative — no real people or invented stats.
 */
export const MOCK_SCAM_NEWS: ScamNewsItem[] = [
  {
    id: "news_01",
    title_en:
      "Advisory reminder: Police and courts do not conduct 'digital arrests' over video calls",
    title_hi:
      "जागरूकता सूचना: पुलिस या अदालत वीडियो कॉल पर 'डिजिटल अरेस्ट' नहीं करती",
    summary_en:
      "Families are encouraged to hang up and verify directly if an unfamiliar caller threatens arrest or asks for money to clear a parcel.",
    summary_hi:
      "यदि कोई अनजान कॉलर गिरफ्तारी की धमकी दे या पार्सल छुड़ाने के लिए पैसे मांगे, तो कॉल काटकर सीधे परिवार से जांच करने की सलाह दी जाती है।",
    source_name_en: "Public Advisory Placeholder · [add verified source]",
    source_name_hi: "सार्वजनिक सलाह प्लेसहोल्डर · [सत्यापित स्रोत जोड़ें]",
    published_date: "2026-12-01",
    url: "https://cybercrime.gov.in",
    is_illustrative: true,
  },
  {
    id: "news_02",
    title_en:
      "Awareness note: Never enter a UPI PIN or scan a QR code to receive money",
    title_hi:
      "जागरूकता नोट: पैसे प्राप्त करने के लिए कभी यूपीआई पिन न डालें और न क्यूआर स्कैन करें",
    summary_en:
      "A UPI PIN is only required to authorize outgoing payments; refund or prize requests asking for PIN entry are warning signs.",
    summary_hi:
      "यूपीआई पिन केवल पैसे भेजने के लिए होता है; रिफंड या इनाम के नाम पर पिन मांगना धोखाधड़ी का संकेत है।",
    source_name_en: "Banking Safety Placeholder · [add verified source]",
    source_name_hi: "बैंकिंग सुरक्षा प्लेसहोल्डर · [सत्यापित स्रोत जोड़ें]",
    published_date: "2026-11-28",
    url: "https://cybercrime.gov.in",
    is_illustrative: true,
  },
  {
    id: "news_03",
    title_en:
      "Family tip: Check unexpected utility cut-off alerts only on official bill portals",
    title_hi:
      "पारिवारिक सुझाव: बिजली कटने की अचानक चेतावनी केवल आधिकारिक बिल ऐप या हेल्पलाइन पर जांचें",
    summary_en:
      "Unknown SMS messages listing personal mobile numbers often lead to requests to install screen-sharing apps.",
    summary_hi:
      "निजी मोबाइल नंबर देने वाले अनजान एसएमएस अक्सर स्क्रीन-शेयरिंग ऐप इंस्टॉल करवाने की कोशिश से जुड़े होते हैं।",
    source_name_en: "Consumer Safety Placeholder · [add verified source]",
    source_name_hi: "उपभोक्ता सुरक्षा प्लेसहोल्डर · [सत्यापित स्रोत जोड़ें]",
    published_date: "2026-11-24",
    url: "https://cybercrime.gov.in",
    is_illustrative: true,
  },
];
