import type { ScamTypeInfo } from "@/types";

export const MOCK_SCAM_TYPES: ScamTypeInfo[] = [
  {
    id: "st_kyc",
    slug: "fake-kyc-bank",
    category: "links",
    awareness_section: "links",
    title_en: "Fake KYC / Bank Freeze",
    title_hi: "नकली केवाईसी / बैंक खाता बंद धमकी",
    summary_en:
      "Claims your bank account, PAN, or pension will stop unless you update KYC right away.",
    summary_hi:
      "दावा करता है कि तुरंत केवाईसी अपडेट न करने पर आपका बैंक खाता, पैन या पेंशन बंद हो जाएगी।",
    looks_like_en:
      "Usually arrives as an urgent SMS or chat alert with a shortened or misspelled bank link asking for OTP or card digits.",
    looks_like_hi:
      "आमतौर पर एक छोटे या नकली बैंक लिंक वाले एसएमएस के रूप में आता है जिसमें ओटीपी या कार्ड नंबर मांगा जाता है।",
    red_flags_en: ["Hours-away deadline", "Unofficial bank link", "Asks for OTP"],
    red_flags_hi: ["कुछ घंटों की समय-सीमा", "असली बैंक जैसा नकली लिंक", "ओटीपी मांगना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_lottery",
    slug: "lottery-prize",
    category: "messages",
    awareness_section: "messages",
    title_en: "Lottery & Prize Bait",
    title_hi: "लॉटरी और इनाम का लालच",
    summary_en:
      "Congratulates you on winning cash, vouchers, or a lucky draw you never entered.",
    summary_hi:
      "किसी ऐसे इनाम, कूपन या लकी ड्रॉ को जीतने की बधाई देता है जिसमें आपने कभी भाग नहीं लिया।",
    looks_like_en:
      "Often uses festive graphics or forwarded messages asking for a small processing fee or UPI PIN to claim.",
    looks_like_hi:
      "त्योहार या इनाम के संदेश भेजकर दावा करने के लिए छोटा शुल्क या यूपीआई पिन डालने को कहा जाता है।",
    red_flags_en: ["Unentered contest", "Processing fee", "Asks for UPI PIN"],
    red_flags_hi: ["बिना भाग लिए जीत", "प्रोसेसिंग शुल्क", "यूपीआई पिन मांगना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_courier",
    slug: "courier-customs-fee",
    category: "links",
    awareness_section: "links",
    title_en: "Courier & Customs Fee",
    title_hi: "कूरियर और कस्टम शुल्क जाल",
    summary_en:
      "Says a parcel is stuck at a warehouse or customs desk until a small delivery fee is paid.",
    summary_hi:
      "कहता है कि आपका पार्सल गोदाम या कस्टम में रुका है और छोटा शुल्क देने पर ही मिलेगा।",
    looks_like_en:
      "Looks like a delivery tracking alert pointing to an unfamiliar payment page requesting Rs. 20–50 by card or UPI.",
    looks_like_hi:
      "डिलीवरी ट्रैकिंग जैसा दिखता है और अनजान वेबसाइट पर थोड़ा शुल्क कार्ड या यूपीआई से भरने को कहता है।",
    red_flags_en: ["Unexpected parcel", "Small fee link", "Urgent return threat"],
    red_flags_hi: ["बिना ऑर्डर का पार्सल", "छोटा शुल्क लिंक", "पार्सल लौटाने की धमकी"],
    typical_verdict: "suspicious",
    is_illustrative: true,
  },
  {
    id: "st_electricity",
    slug: "electricity-disconnection",
    category: "messages",
    awareness_section: "messages",
    title_en: "Electricity Disconnection Threat",
    title_hi: "बिजली कनेक्शन काटने की धमकी",
    summary_en:
      "Warns that home power supply will be cut off tonight unless you call an unfamiliar mobile number.",
    summary_hi:
      "चेतावनी देता है कि अनजान मोबाइल नंबर पर कॉल न करने पर आज रात घर की बिजली काट दी जाएगी।",
    looks_like_en:
      "Arrives as a sudden evening SMS listing an ordinary 10-digit mobile number as the electricity helpdesk.",
    looks_like_hi:
      "शाम के समय अचानक आए एसएमएस जैसा दिखता है जिसमें बिजली विभाग की जगह एक सामान्य मोबाइल नंबर दिया होता है।",
    red_flags_en: ["Tonight cut-off panic", "Personal mobile number", "Bill update excuse"],
    red_flags_hi: ["आज रात कटने का डर", "निजी मोबाइल नंबर", "बिल अपडेट का बहाना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_job",
    slug: "fake-job-offer",
    category: "messages",
    awareness_section: "messages",
    title_en: "Fake Part-Time Job Offer",
    title_hi: "नकली पार्ट-टाइम नौकरी प्रस्ताव",
    summary_en:
      "Promises high daily income for simple online tasks, then asks you to deposit money first.",
    summary_hi:
      "आसान ऑनलाइन काम के लिए रोज़ाना बड़ी कमाई का वादा करता है और फिर पहले पैसे जमा करने को कहता है।",
    looks_like_en:
      "Starts with a friendly recruiter message offering easy payouts for rating videos, then moves to prepaid task deposits.",
    looks_like_hi:
      "वीडियो रेटिंग जैसे आसान काम की पेशकश से शुरू होकर आगे का टास्क खोलने के लिए पैसे जमा करवाता है।",
    red_flags_en: ["Unrealistic daily pay", "Upfront deposit", "Private group chats"],
    red_flags_hi: ["अविश्वसनीय दैनिक कमाई", "पहले पैसे जमा", "अनजान चैट ग्रुप"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_refund",
    slug: "refund-bait",
    category: "calls",
    awareness_section: "calls",
    title_en: "UPI Refund / Cashback Bait",
    title_hi: "यूपीआई रिफंड या कैशबैक चाल",
    summary_en:
      "Tricks callers into scanning a QR code or entering their UPI PIN under the excuse of receiving a refund.",
    summary_hi:
      "रिफंड या कैशबैक भेजने के बहाने क्यूआर कोड स्कैन करने या यूपीआई पिन डालने के लिए कहता है।",
    looks_like_en:
      "A fake support agent or buyer stays on the phone guiding you to approve a collect request in your UPI app.",
    looks_like_hi:
      "नकली कस्टमर केयर या खरीदार फोन पर रहकर आपसे यूपीआई ऐप में पेमेंट अनुरोध स्वीकार करवाता है।",
    red_flags_en: ["QR scan to receive", "Asks for UPI PIN", "Live phone coaching"],
    red_flags_hi: ["पैसे पाने को क्यूआर स्कैन", "यूपीआई पिन पूछना", "कॉल पर निर्देश देना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_remote_app",
    slug: "remote-access-app",
    category: "calls",
    awareness_section: "calls",
    title_en: "Remote-Access App Trap",
    title_hi: "रिमोट-एक्सेस ऐप (AnyDesk / TeamViewer) जाल",
    summary_en:
      "Pressures the caller to install screen-sharing apps so a stranger can watch or control their phone.",
    summary_hi:
      "अजनबी को फोन की स्क्रीन देखने या नियंत्रित करने देने के लिए स्क्रीन-शेयरिंग ऐप डाउनलोड करवाता है।",
    looks_like_en:
      "Often follows a fake bank, telecom, or power-bill call asking you to read out a 9-digit screen-share code.",
    looks_like_hi:
      "बैंक, सिम या बिजली बिल कॉल के बाद ऐप डाउनलोड करवाकर स्क्रीन-शेयर का 9-अंकीय कोड मांगता है।",
    red_flags_en: ["Requests AnyDesk/TeamViewer", "Asks for screen code", "Urgent support claim"],
    red_flags_hi: ["AnyDesk/TeamViewer मांगना", "स्क्रीन कोड पूछना", "तुरंत मदद का बहाना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_lost_phone",
    slug: "lost-phone-relative",
    category: "calls",
    awareness_section: "calls",
    title_en: "\"Papa/Mummy, I Lost My Phone\"",
    title_hi: "\"मम्मी/पापा, मेरा फोन खो गया है\"",
    summary_en:
      "An unknown caller or message pretends to be your child or grandchild in trouble needing quick money.",
    summary_hi:
      "अनजान नंबर से आपका बेटा, बेटी या पोता-पोती बनकर किसी मुसीबत में तुरंत पैसे मांगता है।",
    looks_like_en:
      "Uses emotional panic, claims their regular number is broken, and sometimes mimics a brief familiar voice clip.",
    looks_like_hi:
      "घबराहट पैदा करके कहता है कि पुराना फोन टूट गया है और कभी-कभी मिलती-जुलती आवाज की नकल भी करता है।",
    red_flags_en: ["Unknown number", "No family code-word", "Do not call old number"],
    red_flags_hi: ["अनजान नया नंबर", "पारिवारिक कोड-वर्ड नहीं", "पुराने नंबर पर कॉल से रोकना"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
  {
    id: "st_police",
    slug: "fake-police-authority",
    category: "calls",
    awareness_section: "calls",
    title_en: "Fake Police / Authority Call",
    title_hi: "नकली पुलिस / अधिकारी कॉल ('डिजिटल अरेस्ट')",
    summary_en:
      "Impersonates police, customs, or cyber officers accusing you of a crime and demanding secrecy.",
    summary_hi:
      "पुलिस, कस्टम या साइबर अधिकारी बनकर झूठे मामले में डराता है और परिवार से छिपाने को कहता है।",
    looks_like_en:
      "Keeps the person isolated on a voice or video call claiming 'digital arrest' until a verification transfer is made.",
    looks_like_hi:
      "वॉइस या वीडियो कॉल पर 'डिजिटल अरेस्ट' का डर दिखाकर जांच के नाम पर पैसे ट्रांसफर करने को कहता है।",
    red_flags_en: ["Authority claim", "Secrecy demand", "Threatens arrest"],
    red_flags_hi: ["अधिकारी होने का दावा", "परिवार से छिपाने का दबाव", "गिरफ्तारी की धमकी"],
    typical_verdict: "scam",
    is_illustrative: true,
  },
];
