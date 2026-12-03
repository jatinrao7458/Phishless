import type { Dictionary } from "./types";

export const enDictionary: Dictionary = {
  brandName: "Phishless",
  brandTagline: "AI family scam shield · India",
  skipToContent: "Skip to main content",
  languageSwitchLabel: "Switch language",
  languageNames: {
    en: "English",
    hi: "हिंदी",
  },
  illustrativeLabel: "Illustrative example",
  nav: {
    ariaLabel: "Primary navigation",
    previewLink: "Home",
    dashboardLink: "Dashboard",
    loginButton: "Login",
    signOutButton: "Sign out",
    futureRoutesNote: "Family Scam Shield",
    openMenu: "Open menu",
    closeMenu: "Close menu",
  },
  footer: {
    promisesHeading: "Core commitments",
    warnOnlyRule:
      "Warns only: messages, calls, and websites are flagged and warned — we explain the risk and your family decides.",
    privacyRule:
      "Privacy-first: original message text, call transcripts, audio, and raw phone numbers never appear here.",
    consentRule:
      "Consented links only: guardians view summaries only while a family link is active, and members can stop sharing anytime.",
    reportCybercrimePrefix: "Report cybercrime:",
    reportCybercrimeHelpline: "helpline 1930",
    prototypeNote:
      "Phishless · Illustrative mock preview (no real people, phone numbers, or live accounts).",
  },
  verdicts: {
    safe: {
      label: "Safe",
      description: "No common scam signs flagged in this check.",
    },
    suspicious: {
      label: "Suspicious",
      description: "Unusual request or urgency signal — worth checking calmly.",
    },
    scam: {
      label: "Likely scam",
      description: "Strong warning signs of a known scam pattern.",
    },
  },
  eventCard: {
    confidenceLabel: "Confidence",
    redFlagsLabel: "Red flags",
    explanationLabel: "Plain-language explanation",
    senderLabel: "Sender",
    kindLabels: {
      sms: "SMS",
      call: "Call",
      screen: "Screen / Page",
    },
  },
  landing: {
    heroBadge: "Calm family protection · India",
    heroHeadline:
      "Protect your parents and children from digital scams before money is lost.",
    heroSubheadline:
      "Phishless flags suspicious messages, calls, and pages from unknown senders, explains the risk in plain English or Hindi, and alerts a trusted family guardian.",
    getStartedCta: "Get started",
    howItWorksCta: "See how it works",
    heroCardTitle: "Flagged alert preview",
    heroCardNoTextNote:
      "Privacy-safe summary only — original message text and raw phone numbers are never stored or shown.",
    problemBadge: "The problem",
    problemHeading: "One urgent message at the wrong moment can catch anyone off guard",
    problemStoryParagraph1:
      "It often starts during a quiet evening at home: a parent receives an urgent utility cut-off warning, a grandparent hears a frantic voice pretending to be family, or a teenager taps a convincing prize or job link.",
    problemStoryParagraph2:
      "Scammers rely on sudden panic and secrecy so people act before calling a family member. Ordinary security jargon does not help someone using the internet for the first time.",
    problemStatPlaceholderLabel: "Verified figure placeholder",
    problemStatPlaceholderText:
      "[add verified source] — insert an official RBI, I4C, or NCRB cyber-fraud figure here before final presentation.",
    howItWorksBadge: "How it works",
    howItWorksHeading: "Calm protection in four simple steps",
    howItWorksSubtitle:
      "Designed so older parents do not have to learn complicated settings.",
    steps: [
      {
        number: "01",
        title: "Link a family member with consent",
        description:
          "A guardian invites a parent, grandparent, or child, and sharing begins only after the member's clear consent.",
      },
      {
        number: "02",
        title: "Unknown senders are analyzed",
        description:
          "Saved family and friends are left untouched. Only unfamiliar senders, unknown callers, and risky links are flagged.",
      },
      {
        number: "03",
        title: "Plain explanation in Hindi or English",
        description:
          "The alert shows a cautious verdict, key red flags, and an everyday explanation anyone in the family can read.",
      },
      {
        number: "04",
        title: "Guardian is alerted and family decides",
        description:
          "The trusted guardian sees the summary and can check in with a calm phone call so the family decides together.",
      },
    ],
    forWhomBadge: "For whom",
    forWhomHeading: "Built for every generation at home",
    forWhomSubtitle:
      "Clear wording and gentle warnings tailored for different comfort levels with technology.",
    audiences: [
      {
        id: "guardians",
        title: "Guardians",
        description:
          "Working adults looking after parents or kids from another city get timely, respectful alerts without snooping on private chats.",
      },
      {
        id: "seniors",
        title: "Seniors",
        description:
          "Large readable text and calm explanations help parents and grandparents pause before reacting to fear-based calls or bills.",
      },
      {
        id: "children",
        title: "Children & teens",
        description:
          "Flags fake scholarship links, gaming top-up traps, and part-time task scams while keeping friends' messages private.",
      },
      {
        id: "first_time",
        title: "First-time internet users",
        description:
          "Everyday English and Hindi explanations replace confusing technical warnings so anyone can understand what feels off.",
      },
    ],
    trustBadge: "Privacy & trust promise",
    trustHeading: "Protection that respects dignity and privacy",
    trustSubtitle:
      "Trust comes from clear boundaries. Here is what Phishless promises every family:",
    trustPromises: [
      {
        id: "unknown_only",
        title: "Only unknown senders are scanned",
        description:
          "Alerts are checked only when messages, calls, or links arrive from unfamiliar senders.",
      },
      {
        id: "contacts_untouched",
        title: "Saved contacts are never analyzed",
        description:
          "Conversations with family, neighbours, doctors, and saved friends stay completely untouched.",
      },
      {
        id: "warn_only",
        title: "We warn and explain — the family decides",
        description:
          "Phishless flags risks and explains why in plain words, leaving every decision with you and your family.",
      },
      {
        id: "no_text_stored",
        title: "No message text or audio is stored",
        description:
          "Original SMS text, call recordings, transcripts, and raw phone numbers never leave for the dashboard.",
      },
      {
        id: "stop_anytime",
        title: "Stop sharing at any time",
        description:
          "Consent stays in the member's hands — revoking a link stops guardian visibility immediately.",
      },
    ],
    insideBadge: "What you will find inside",
    insideHeading: "Explore each part of the family shield",
    insideSubtitle:
      "Dedicated views to review alerts, learn scam patterns, and act quickly.",
    insideCards: [
      {
        id: "scam_types",
        href: "/types",
        title: "Scam types",
        description:
          "Plain guides to fake KYC, UPI QR tricks, digital arrest calls, and parcel fee traps.",
        linkLabel: "Explore scam types",
      },
      {
        id: "how_to_act",
        href: "/awareness",
        title: "How to act",
        description:
          "Calm step-by-step checklists for families and quick steps if someone already shared details.",
        linkLabel: "See action guide",
      },
      {
        id: "suspicious_calls",
        href: "/calls",
        title: "Suspicious calls",
        description:
          "Summaries and red flags from flagged unknown callers without storing call audio or transcripts.",
        linkLabel: "View call alerts",
      },
      {
        id: "suspicious_websites",
        href: "/websites",
        title: "Suspicious websites",
        description:
          "Warnings for lookalike banking portals and fake prize pages before anyone enters an OTP.",
        linkLabel: "Check website warnings",
      },
    ],
    finalCtaHeading: "Bring calm scam protection to your family",
    finalCtaBody:
      "Create a guardian profile, invite your family with their consent, and review flagged warnings together in English or Hindi.",
  },
  auth: {
    badgeMock: "Mock auth mode · No backend needed",
    badgeLive: "Supabase auth",
    pageTitle: "Sign in to Phishless",
    pageSubtitle:
      "Access your Guardian or Family Member space in English or Hindi.",
    signInTab: "Sign in",
    signUpTab: "Sign up",
    nameLabel: "Full name",
    namePlaceholder: "e.g. Asha Kulkarni",
    emailLabel: "Email address",
    emailPlaceholder: "e.g. name@example.com",
    passwordLabel: "Password",
    passwordPlaceholderSignIn: "Enter your password",
    passwordPlaceholderSignUp: "Create a password (at least 8 characters)",
    passwordHint: "Use at least 8 characters.",
    showPassword: "Show password",
    hidePassword: "Hide password",
    languageLabel: "Preferred language",
    roleLabel: "Choose your role",
    roleGuardianTitle: "Guardian (Supervisor)",
    roleGuardianDesc:
      "I am looking after parents, grandparents, or children and want to review flagged warnings shared with their consent.",
    roleMemberTitle: "Family Member",
    roleMemberDesc:
      "I want calm scam warnings on my phone and choose whether to share short summaries with a trusted guardian.",
    signInSubmit: "Sign in",
    signingInSubmit: "Signing in…",
    signUpSubmit: "Create account",
    signingUpSubmit: "Creating account…",
    validationNameRequired: "Please enter your name.",
    validationEmailInvalid: "Please enter a valid email address.",
    validationPasswordShort: "Password must be at least 8 characters.",
    errorInvalidCredentials:
      "We could not sign you in with those details. Please check your email and password and try again.",
    errorSignUpFailed:
      "We could not complete sign up with those details. Please review your entries or try signing in.",
    errorConfigMissing:
      "Supabase URL or anon key is missing in .env.local. Switch NEXT_PUBLIC_USE_MOCK=true or add your public keys.",
    confirmEmailNotice:
      "Please check your email inbox to confirm your address, then return here to sign in.",
    mockHelperHeading: "Test mock accounts (Illustrative example)",
    mockHelperNote:
      "Click either button to fill a fake account and test role routing right away.",
    useMockGuardian: "Fill Guardian (supervisor)",
    useMockMember: "Fill Family Member",
    roleNames: {
      supervisor: "Guardian",
      member: "Member",
    },
    guardChecking: "Checking your session and role…",
    guardianPlaceholder: {
      badge: "Protected · Guardian area",
      title: "Guardian Dashboard (Placeholder)",
      subtitle:
        "You are signed in with the Guardian (supervisor) role. The full family alerts dashboard will be built in the next step.",
      signedInAsLabel: "Signed in as",
      nextStepNote:
        "Role guard active: a Member account cannot open this /dashboard/guardian route.",
      tryOtherRoleBtn: "Test opening Member area (/dashboard/member)",
    },
    memberPlaceholder: {
      badge: "Protected · Member area",
      title: "Family Member Space (Placeholder)",
      subtitle:
        "You are signed in with the Member role. Your consent controls and personal warnings view will be built in the next step.",
      signedInAsLabel: "Signed in as",
      nextStepNote:
        "Role guard active: a Guardian account cannot open this /dashboard/member route.",
      tryOtherRoleBtn: "Test opening Guardian area (/dashboard/guardian)",
    },
  },
  guardianDashboard: {
    sidebarTitle: "Guardian Menu",
    sidebarLinks: {
      dashboard: "Dashboard",
      scamTypes: "Scam types and news",
      howToAct: "How to act",
      suspiciousCalls: "Suspicious calls",
      suspiciousWebsites: "Suspicious websites",
      familyPairing: "Family and pairing",
    },
    title: "Guardian Dashboard",
    subtitle:
      "Only flagged alerts (suspicious or likely scam) from active consented family links appear here. Safe messages are never listed.",
    trustNote:
      "Phishless warns and explains. It only flags and warns. You and your family decide.",
    summaryStrip: {
      flaggedThisWeek: "Flagged this week",
      linkedMembers: "Linked members",
      mostCommonType: "Most common scam type",
      noneYet: "None flagged",
    },
    memberFilter: {
      label: "Family member",
      allMembers: "All members",
      activeLinkLabel: "Active link",
    },
    filters: {
      verdictLabel: "Verdict",
      allFlagged: "All flagged",
      scamTypeLabel: "Scam type",
      allScamTypes: "All scam types",
      kindLabel: "Channel",
      allKinds: "All kinds",
      dateRangeLabel: "Date range",
      dateAll: "All dates",
      date24h: "Last 24 hours",
      date7d: "Last 7 days",
      date30d: "Last 30 days",
      resetFilters: "Reset filters",
    },
    confidence: {
      veryLikely: "Very likely",
      likely: "Likely",
    },
    actions: {
      markAsSafe: "Mark as safe",
      markingSafe: "Updating…",
      whatToDoNext: "What to do next",
      hideAdvice: "Hide advice",
      adviceHeading: "Calm next steps for your family",
      adviceSteps: [
        "Call your family member on their saved number and check calmly before anyone replies or sends money.",
        "Remind them never to share an OTP, bank PIN, or UPI PIN to receive funds or stop a disconnection.",
        "If money was already sent or details were shared, contact your bank immediately and file a report below.",
      ],
      reportLabel: "Report at cybercrime.gov.in",
      helplineLabel: "Helpline 1930",
      markedSafeToast:
        "Marked as safe and removed from your flagged alerts list.",
      markSafeError:
        "Could not mark this alert as safe right now. Please try again.",
    },
    pagination: {
      showingPrefix: "Showing",
      ofLabel: "of",
      flaggedAlertsLabel: "flagged alerts (newest first)",
      loadMore: "Load more",
      remainingSuffix: "more",
    },
    states: {
      loadingLabel: "Loading flagged alerts…",
      emptyTitle: "No flagged messages. Everyone looks safe right now",
      emptyBody:
        "When an unfamiliar sender triggers a suspicious or likely scam warning for a consented family member, the summary and red flags will appear here.",
      errorTitle: "Could not load flagged alerts",
      errorBody:
        "Please check your connection and try again. Warnings on your family's phones continue working normally.",
      retryButton: "Retry",
      previewLabel: "Preview state",
      previewNormal: "Live mock data",
      previewLoading: "Loading",
      previewError: "Error",
    },
  },
  memberDashboard: {
    languagePrompt: "Choose language / भाषा चुनें",
    statusProtectedTitle: "You are protected",
    statusLinkedBody: "Linked to your guardian:",
    statusUnlinkedTitle: "Sharing is turned off",
    statusUnlinkedBody:
      "You are not linked to a guardian right now. Calm warnings on your own phone still stay active.",
    linkActiveBadge: "Active link",
    linkRevokedBadge: "Unlinked",
    warningsHeading: "Messages we warned you about",
    warningsSubtitle:
      "Only suspicious or likely scam alerts appear here. Your private messages are never shown.",
    nextStepLabel: "What to do",
    nextStepTextByKind: {
      sms: "Do not click. Do not share OTP.",
      call: "Hang up calmly. Do not share OTP or send money.",
      screen: "Close the page. Do not type your bank PIN or OTP.",
    },
    deleteButton: "Delete from my history",
    deleteConfirmTitle: "Remove this warning from your history?",
    deleteConfirmBody:
      "This removes the warning card from your screen. You can stay calm and continue safely.",
    deleteConfirmYes: "Yes, delete",
    deleteConfirmCancel: "Keep it",
    deletedNotice: "Warning removed from your history.",
    stopSharingHeading: "Stop sharing with your guardian",
    stopSharingBody:
      "You are always in control. If you stop sharing, your guardian will stop seeing your warning summaries right away.",
    stopSharingButton: "Stop sharing",
    stopSharingConfirmTitle: "Are you sure you want to stop sharing?",
    stopSharingConfirmBody:
      "Your guardian will stop seeing your information immediately. You can link again anytime with a new consent code.",
    stopSharingConfirmYes: "Yes, stop sharing now",
    stopSharingConfirmCancel: "Keep sharing",
    stoppedNotice:
      "Sharing stopped. Your guardian can no longer see your alerts.",
    whatIsSharedHeading: "What is shared with my guardian",
    whatIsSharedYes:
      "Shared: only the warning type (for example, Fake Bank KYC) and a short plain-language explanation.",
    whatIsSharedNo:
      "Never shared: your personal messages, your saved contacts, or your call recordings.",
    quickLinksHeading: "Need help right now?",
    howToActButton: "How to act",
    howToActDesc: "Simple step-by-step safety checklist",
    reportButton: "Report at cybercrime.gov.in",
    reportDesc: "Official government portal",
    helplineLabel: "Or call helpline 1930",
    states: {
      loadingLabel: "Loading your warnings…",
      emptyTitle: "No warnings right now",
      emptyBody:
        "Everything looks calm. When an unknown sender looks suspicious or likely a scam, a simple warning will appear here.",
      errorTitle: "Could not load your warnings",
      errorBody: "Please check your internet and try again.",
      retryButton: "Try again",
      resetDemoButton: "Reset mock demo link & warnings",
    },
  },
  typesAndNews: {
    badge: "Scam awareness",
    title: "Scam types and recent news",
    subtitle:
      "Learn how common scams look in India and jump straight to calm, step-by-step advice for each situation.",
    searchLabel: "Search scam types",
    searchPlaceholder: "Search e.g. KYC, lottery, courier, AnyDesk, police…",
    clearSearch: "Clear",
    categoryLabel: "Filter by channel",
    categories: {
      all: "All types",
      messages: "Messages",
      calls: "Calls",
      links: "Links & apps",
    },
    looksLikeLabel: "How it usually looks",
    warningSignsLabel: "Warning signs",
    whatToDoButton: "What to do",
    emptyTitle: "No scam types match your search",
    emptyBody:
      "Try a simpler keyword like KYC, OTP, courier, or call, or reset the filter.",
    resetButton: "Show all scam types",
    newsHeading: "Recent scam news",
    newsSubtitle:
      "Placeholder advisory feed structured for a verified public source (title, source name, date, link). No invented statistics or real people.",
    newsPlaceholderNote:
      "Illustrative example items below — replace with a verified RBI / I4C / PIB feed before launch.",
    newsReadMore: "Open advisory link",
  },
  awarenessPage: {
    badge: "Action guide",
    title: "How to act when something feels suspicious",
    subtitle:
      "Clear, calm steps for families in English and Hindi. Print the checklist at the bottom to keep near the family phone.",
    printButton: "Print checklist",
    jumpLabel: "Jump to section",
    sectionTabs: {
      all: "All sections",
      messages: "Suspicious messages",
      calls: "Suspicious calls",
      links: "Suspicious links / websites",
    },
    sections: [
      {
        id: "messages",
        title: "Suspicious messages",
        subtitle:
          "Urgent SMS or forwarded messages claiming power cut-off, lottery wins, or easy job pay.",
        steps: [
          "Stop and take a breath — do not reply or tap any link right away.",
          "Verify through the official app or a saved helpline number you already know.",
          "Never share an OTP, UPI PIN, ATM PIN, or password with anyone.",
          "Do not install remote-access apps (such as AnyDesk or TeamViewer) requested by a stranger.",
          "Tell your family or guardian calmly before taking any action.",
          "If money or details were shared, report at cybercrime.gov.in or call 1930.",
        ],
      },
      {
        id: "calls",
        title: "Suspicious calls",
        subtitle:
          "Unfamiliar callers pretending to be police, customs, bank staff, or a relative in trouble.",
        steps: [
          "Stop — hang up calmly if the caller uses fear, secrecy, or urgent threats.",
          "Verify by calling your relative on their saved number or calling your bank's official number.",
          "Never share an OTP, UPI PIN, or passwords during a phone or video call.",
          "Do not install remote-access apps (AnyDesk / TeamViewer) even if asked for 'verification'.",
          "Tell your family right away — real officials never forbid you from speaking to family.",
          "Report the suspicious call or loss at cybercrime.gov.in or call helpline 1930.",
        ],
      },
      {
        id: "links",
        title: "Suspicious links & websites",
        subtitle:
          "Lookalike bank KYC pages, fake parcel fee portals, or unverified pop-up alerts.",
        steps: [
          "Stop before typing your card number, bank login, Aadhaar, or OTP.",
          "Verify by closing the tab and opening your bank or shopping app directly.",
          "Never share OTPs, UPI PINs, or passwords on links received from unknown senders.",
          "Do not install remote-access apps or APK files from browser pop-ups.",
          "Tell your family or guardian so everyone watches out for the same link.",
          "Report phishing pages or fraud attempts at cybercrime.gov.in or call 1930.",
        ],
      },
    ],
    reportLabel: "Report at cybercrime.gov.in",
    helplineLabel: "Call helpline 1930",
    codeWordCard: {
      badge: "Beats cloned voices",
      title: "Use a family code-word",
      whatItIsTitle: "What it is",
      whatItIsBody:
        "A private word or short phrase your family chooses in person — like a childhood nickname or favourite home dish — that is never written in chats.",
      howToSetTitle: "How to set it up with your family",
      howToSetSteps: [
        "Choose one simple word together face-to-face or on a regular family call.",
        "Agree that if anyone ever calls from a new number asking for urgent money, you ask for the code-word first.",
        "If the caller avoids the word or gets angry, hang up and call your family member on their saved number.",
      ],
    },
    doDontHeading: "Do and Don't quick checklist",
    doDontSubtitle: "Printable summary for parents, grandparents, and teens.",
    doHeading: "Do",
    dontHeading: "Don't",
    doList: [
      "Pause and talk to a family member before sending money.",
      "Open your official bank or utility app directly to check any alert.",
      "Ask for your private family code-word on unexpected emergency calls.",
      "Call 1930 and report at cybercrime.gov.in quickly if money is lost.",
    ],
    dontList: [
      "Never share an OTP, UPI PIN, CVV, or banking password.",
      "Never enter your UPI PIN or scan a QR code to receive money.",
      "Never install AnyDesk, TeamViewer, or screen-sharing apps for a stranger.",
      "Never obey a caller who tells you to keep a call secret from family.",
    ],
  },
  callsPage: {
    badge: "Flagged call summaries",
    title: "Suspicious calls",
    subtitleGuardian:
      "Call summaries and red flags from unfamiliar callers for your actively linked family members.",
    subtitleMember:
      "Your own flagged call summaries and red flags from unfamiliar callers.",
    privacyBannerTitle: "No call transcripts or audio are stored on the web",
    privacyBannerBody:
      "Only short summaries, red flags, and a hashed caller label appear here. Saved contacts are never scanned.",
    voiceHintTitle: "About voice-clone signals",
    voiceHintBody:
      "A voice check can only be a weak hint. The safest defense is to ask for your family code-word and hang up and call back on a number you know.",
    codeWordHeading: "Family code-word status",
    codeWordSubtitle:
      "Keep a private offline word agreed with each family member (never shown here).",
    codeWordSet: "Set",
    codeWordNotSet: "Not set",
    howToSetCodeWordBtn: "How to set a code-word",
    verifyHeading: "Verify before you pay",
    verifySteps: [
      "Pause immediately if a caller pressures you to act quickly or stay on the line.",
      "Ask for your family code-word if the caller claims to be a relative in trouble.",
      "Hang up and call back on a saved phone number or official helpline you already know.",
      "Never share an OTP, bank password, or UPI PIN on any call — receiving money never needs a PIN.",
    ],
    callsListHeading: "Flagged call events",
    callerLabel: "Caller",
    summaryLabel: "Short summary",
    redFlagsLabel: "Red flags found",
    adviceLabel: "Advice",
    signInPromptTitle: "Sign in to view suspicious call summaries",
    signInPromptBody:
      "Call summaries are private to each signed-in Guardian or Family Member account.",
    signInPromptBtn: "Go to Login",
    states: {
      loadingLabel: "Loading flagged call summaries…",
      emptyTitle: "No flagged calls right now",
      emptyBody:
        "When an unfamiliar caller uses urgency, authority claims, or asks for money or an OTP, a short summary will appear here without storing audio.",
      errorTitle: "Could not load call summaries",
      errorBody:
        "Please check your connection and try again. Call warnings on the phone remain active.",
      retryButton: "Retry",
    },
  },
  websitesPage: {
    badge: "Website warnings",
    title: "Suspicious websites",
    subtitle:
      "Review trending fake websites, pages your family members were warned about, and test any link safely without opening it.",
    safetyBanner:
      "All suspicious web addresses below are defanged (for example sbi-kyc-update[.]xyz) and are never clickable links.",
    checker: {
      badge: "Demo · Local rules only",
      heading: "Link checker",
      description:
        "Paste a link to check for shorteners, unusual endings, missing HTTPS, excessive digits, or lookalike Indian brand names. Links are never stored.",
      inputLabel: "Paste a website link to check",
      inputPlaceholder: "e.g. http://sbi-kyc-update.xyz/otp",
      submitBtn: "Check link",
      checkingBtn: "Checking…",
      clearBtn: "Clear",
      validationEmpty: "Please paste or type a link first.",
      samplesLabel: "Try 5 sample links",
      samples: [
        {
          id: "s1",
          label: "1. Fake SBI link",
          url: "http://sbi-kyc-update.xyz/otp",
        },
        {
          id: "s2",
          label: "2. Shortened link",
          url: "https://bit.ly/parcel-fee-check",
        },
        {
          id: "s3",
          label: "3. Many digits + HTTP",
          url: "http://offer-9948271-claim.online",
        },
        {
          id: "s4",
          label: "4. Lookalike Paytm link",
          url: "https://paytm-refund-help.click",
        },
        {
          id: "s5",
          label: "5. Official SBI site",
          url: "https://www.sbi.co.in",
        },
      ],
      hintDisclaimer: "This is a hint, not a guarantee.",
      noStorageNote:
        "Evaluated locally in mock mode — no third-party service is called and pasted links are not stored.",
    },
    trendingHeading: "Trending suspicious websites",
    trendingSubtitle:
      "Common fake website patterns flagged in mock data. Domains are shown defanged so nobody taps them by mistake.",
    defangedLabel: "Defanged address",
    dateAddedLabel: "Added",
    warnedHeading: "Pages our members were warned about",
    warnedSubtitleGuardian:
      "Flagged website warnings for your actively linked family members (hashed labels only).",
    warnedSubtitleMember:
      "Pages you were warned about before entering details (hashed labels only).",
    signInForWarnedTitle: "Sign in to view family member page warnings",
    signInForWarnedBody:
      "Member warning history is private to signed-in Guardian or Member accounts.",
    signInForWarnedBtn: "Go to Login",
    tipsHeading: "How to spot a fake link",
    tipsList: [
      "Look closely at the bank or brand name — scammers add extra words like '-kyc-update' or '-refund-help' around real names.",
      "Check the ending: official Indian banks and government portals rarely use .xyz, .top, .click, or .online.",
      "Check for 'https://' — avoid typing passwords, Aadhaar, or OTPs on plain 'http://' pages.",
      "Be cautious with shortened links (such as bit.ly) from unknown senders because they conceal the final website.",
      "When in doubt, close the link and open your official bank or shopping app directly.",
    ],
    states: {
      loadingLabel: "Loading suspicious website data…",
      emptyTitle: "No member page warnings right now",
      emptyBody:
        "When a family member encounters a lookalike login or risky pop-up while browsing, a hashed label and explanation will appear here.",
      errorTitle: "Could not load website warnings",
      errorBody:
        "Please check your connection and try again. Browser warnings on the phone remain active.",
      retryButton: "Retry",
    },
  },
  familyPage: {
    badge: "Consented family pairing",
    title: "Family and pairing",
    subtitleGuardian:
      "Invite a parent, grandparent, or child with a single-use 6-digit code and manage active consented links.",
    subtitleMember:
      "Enter a guardian's 6-digit code, review exactly what is shared before consenting, or stop sharing at any time.",
    signInPromptTitle: "Sign in to manage family pairing and consent",
    signInPromptBody:
      "Pairing codes and consent settings are private to your Guardian or Family Member account.",
    signInPromptBtn: "Go to Login",
    guardian: {
      addMemberHeading: "Add a family member",
      addMemberDesc:
        "Create a temporary 6-digit code for your family member to enter on their phone. Nothing is shared until they preview and consent.",
      addMemberBtn: "Add a family member",
      creatingBtn: "Creating code…",
      codeLabel: "Single-use 6-digit pairing code",
      singleUseNote: "Works once and expires automatically after 10 minutes.",
      expiresInLabel: "Time remaining",
      copyBtn: "Copy code",
      copiedBtn: "Copied!",
      expiredMessage: "Code expired, create a new one",
      createNewBtn: "Create a new code",
      simulateExpiryBtn: "Simulate expiry (test)",
      linksHeading: "Linked family members",
      linksSubtitle:
        "Guardians see warnings only for members with an Active link.",
      statusLabels: {
        active: "Active",
        pending: "Pending",
        revoked: "Revoked",
      },
      consentLabels: {
        self: "Self consent",
        guardian: "Parent/guardian consent",
      },
      removeLinkBtn: "Remove link",
      removeConfirmTitle: "Remove this family link?",
      removeConfirmBody:
        "This stops access immediately and moves the link to Revoked.",
      removeConfirmYes: "Yes, remove link",
      removeConfirmCancel: "Keep link",
      removedNotice: "Family link removed and revoked immediately.",
      emptyLinksTitle: "No family links yet",
      emptyLinksBody:
        "Generate a 6-digit code above to invite a family member with their consent.",
    },
    member: {
      enterCodeHeading: "Enter your guardian's code",
      enterCodeDesc:
        "Ask your guardian for their 6-digit code. You will see a clear preview before anything is shared.",
      otpLegend: "6-digit pairing code",
      digitLabelPrefix: "Digit",
      checkCodeBtn: "Preview invitation",
      checkingBtn: "Checking code…",
      incompleteCodeError: "Please enter all 6 digits of the code.",
      genericInvalidError:
        "That code could not be verified. Please check the 6 digits or ask your guardian for a new code.",
      lockoutError:
        "Too many incorrect attempts. Please wait a few minutes and ask your guardian for a fresh code.",
      previewBadge: "Preview before sharing",
      previewHeading: "Review this family link request",
      askingLabel: "Guardian asking to link",
      whatSharedHeading: "What will be shared",
      whatSharedBody:
        "Warning type and explanation only, never your messages, contacts or recordings.",
      stopAnytimeNote:
        "You stay in control and can stop sharing at any time.",
      agreeCheckboxLabel:
        "I understand what is shared and I agree to link with this guardian.",
      childConsentCheckboxLabel:
        "A parent or guardian is giving consent for a child",
      childConsentGentleNote:
        "Gentle note: child consent needs a parent or legal guardian (this is a product guide, not legal advice).",
      agreeRequiredError:
        "Please tick the consent checkbox before linking.",
      agreeAndLinkBtn: "I agree and link",
      linkingBtn: "Linking…",
      cancelPreviewBtn: "Cancel",
      linkedSuccessNotice:
        "Linked successfully! Your guardian can now see flagged warning summaries.",
      activeLinksHeading: "Your guardian link",
      stopSharingBtn: "Stop sharing",
      stopConfirmTitle: "Stop sharing with this guardian?",
      stopConfirmBody:
        "Your guardian will stop seeing your warning summaries immediately.",
      stopConfirmYes: "Yes, stop sharing",
      stopConfirmCancel: "Keep sharing",
      stoppedNotice: "Sharing stopped. Your link is now revoked.",
    },
    resetDemoBtn: "Reset mock pairing data",
  },
  preview: {
    badge: "Step 1 Checkpoint",
    title: "Theme & Shared Components Preview",
    subtitle:
      "Verify calm colours, high-contrast typography, verdict badges, shared UI states, and live English / हिंदी switching before building feature pages.",
    langBannerTitle: "Live bilingual UI (English / हिंदी)",
    langBannerBody:
      "Use the language toggle in the top bar or below to switch every label, verdict, and illustrative explanation between English and Hindi.",
    tokensSectionTitle: "1. Theme Tokens & Typography",
    tokensSectionSubtitle:
      "High-contrast palette designed for older and first-time internet users, pairing clear labels and icons with verdict colours.",
    colorsLabel: "Brand, Surface & Verdict Palette",
    typographyLabel: "Readable Type Scale",
    buttonsSectionTitle: "2. Buttons & Form Input",
    buttonsSectionSubtitle:
      "Generous 44px+ touch targets, visible keyboard focus rings, and clear form labels.",
    primaryBtn: "Flagged alert action",
    secondaryBtn: "Calm check-in",
    outlineBtn: "Review details",
    ghostBtn: "Dismiss preview",
    disabledBtn: "Coming in next step",
    clickedFeedback: "Button interaction verified cleanly.",
    inputLabel: "6-digit family link code (example input)",
    inputPlaceholder: "e.g. 482910",
    inputHint: "Shared only with explicit consent from your family member.",
    verdictsSectionTitle: "3. Verdict Badges (Colour + Icon + Label)",
    verdictsSectionSubtitle:
      "Only three cautious verdicts exist: Safe, Suspicious, and Likely scam — never relying on colour alone.",
    privacyEventSectionTitle: "4. Privacy-Safe ScamEvent Cards",
    privacyEventSectionSubtitle:
      "Shows only hashed sender labels, scam type, confidence, red flags, time, and bilingual plain-language explanations — never raw message text, transcripts, audio, or phone numbers.",
    consentSectionTitle: "5. Consented Family Links Filter",
    consentSectionSubtitle:
      "Demonstrates Rule 4: only active consented links expose member events; revoked links disappear from guardian view immediately.",
    activeLinksLabel: "Active consented members shown",
    revokedLinksLabel: "Revoked links excluded automatically",
    consentNotice:
      "Note: 1 revoked member link exists in mock data and is excluded from the event feed above.",
    statesSectionTitle: "6. Shared UI States",
    statesSectionSubtitle:
      "Reusable EmptyState, LoadingSkeleton, and ErrorState components ready for real API calls.",
    emptyTitle: "No flagged alerts right now",
    emptyBody:
      "When an unknown sender triggers a warning for a consented family member, a summary will appear here.",
    emptyAction: "Refresh check",
    loadingTitle: "LoadingSkeleton preview",
    errorTitle: "Could not refresh alerts",
    errorBody:
      "Please check your internet connection and try again. Warnings on the family member's phone stay active.",
    errorRetry: "Try again",
    shellSectionTitle: "7. DashboardShell & Sidebar Preview",
    shellSectionSubtitle:
      "Layout frame ready for the upcoming guardian dashboard and sub-pages.",
    sidebarSampleTitle: "Guardian Menu (Preview)",
    sidebarSampleItems: [
      "Flagged Messages",
      "Warned Websites",
      "Call Summaries",
    ],
  },
};
