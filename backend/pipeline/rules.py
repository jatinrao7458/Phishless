"""
Tier 1 – Pattern / Rule Engine
Runs entirely offline with regex. Zero network calls.

Returns:
    {
        "risk_score": int (0-100),
        "flags": list[str],
        "urls": list[str],
        "skip_llm": bool   # True only when score==0 and no URLs (opt-in later)
    }
"""

from __future__ import annotations
import re

# ── URL extractor ────────────────────────────────────────────────────────────
_URL_RE = re.compile(
    r"(?:https?://|www\.)\S+|"           # starts with http/https/www
    r"[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/\S*",  # bare domain/path  e.g. sbi.co.in/kyc
    re.IGNORECASE,
)


def extract_urls(text: str) -> list[str]:
    return _URL_RE.findall(text)


# ── Rule definitions ─────────────────────────────────────────────────────────
# Each rule is a dict with:
#   pattern  – compiled regex (case-insensitive, works on English + Hinglish)
#   points   – risk points added when it matches (sum capped at 100)
#   flag     – short plain-language description shown to the user
#
# Design note: a single match of a HIGH-point pattern (≥30) is strong alone.
# Multiple LOW-point patterns together also push the score up.

_RULES: list[dict] = [

    # ── KYC / Account threats ────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(kyc\s*(update|verify|complete|expir(e|ed|ing)|pending|required))\b"
            r"|\b(update\s*your\s*kyc)\b"
            r"|\b(your\s*kyc)\b"                       # catches "your KYC has expired"
            r"|\b(kyc\s*nahi\s*(kiya|hoga|hua))\b",   # Hinglish
            re.I,
        ),
        "points": 30,
        "flag": "Fake KYC update demand",
    },
    {
        "pattern": re.compile(
            r"\b(account\s*(block(ed)?|suspend(ed)?|deactivat(ed)?|freez(e|ed)?|close(d)?))\b"
            r"|\b(account\s*band\s*(ho\s*ga|kar\s*diya|jayega))\b",  # Hinglish
            re.I,
        ),
        "points": 25,
        "flag": "Account block / suspension threat",
    },

    # ── OTP / PIN / CVV requests ─────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(share\s*(your\s*)?(otp|pin|cvv|password|passcode))\b"
            r"|\b(enter\s*(your\s*)?(otp|pin|cvv))\s*(on\s*call|to\s*us|here|now)\b"
            r"|\b(otp\s*(share\s*karo|dena|batao|bhejo))\b",  # Hinglish
            re.I,
        ),
        "points": 40,
        "flag": "Requesting OTP / PIN / CVV (banks never ask this)",
    },

    # ── Urgency pressure ─────────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(immediately|urgent|last\s*chance|expire[sd]?\s*in\s*\d+\s*(hour|minute|hr|min)s?|"
            r"within\s*\d+\s*(hour|minute|hr|min)s?|abhi\s*(karo|kijiye|click)|turant|"
            r"jaldi\s*(karo|kijiye)|kal\s*tak|aaj\s*hi)\b",
            re.I,
        ),
        "points": 15,
        "flag": "Urgency / time pressure tactic",
    },

    # ── Prize / Lottery bait ─────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(congratulations?|you\s*(have\s*)?(won|win)|lucky\s*(winner|draw)|"
            r"prize\s*(money|won|claim)|lottery|jackpot|reward\s*of\s*rs|"
            r"badhai\s*ho|inaam|lucky\s*draw|gift\s*hamper)\b",
            re.I,
        ),
        "points": 30,
        "flag": "Prize / lottery bait",
    },

    # ── Courier / Customs fee demand ─────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(customs?\s*(fee|duty|charge|clearance)|"
            r"parcel\s*(held|seized|stuck)|courier\s*(fee|charge)|"
            r"delivery\s*fee\s*pay|package\s*on\s*hold)\b",
            re.I,
        ),
        "points": 30,
        "flag": "Fake courier / customs fee demand",
    },

    # ── Electricity disconnection ─────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(electricity\s*(disconnect|cut|supply|service)\s*(tonight|today|will|ho\s*ga|band)|"
            r"bijli\s*(kat|band|disconnect)\s*(hogi|jayegi|ho\s*ga)|"
            r"power\s*(disconnect(ion)?|cut)\s*(tonight|immediately|today))\b",
            re.I,
        ),
        "points": 35,
        "flag": "Fake electricity disconnection threat",
    },

    # ── Fake police / legal threats ───────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(arrest\s*(warrant|order)|police\s*(case|complaint|notice)|"
            r"cyber\s*(crime|cell)\s*(notice|case|action)|court\s*(summon|notice)|"
            r"CBI|ED\s*(notice|raid)|money\s*laundering\s*case|"
            r"FIR\s*(darj|file)|girftari\s*(hogi|warrant))\b",
            re.I,
        ),
        "points": 35,
        "flag": "Fake police / legal threat",
    },

    # ── Too-good job offer ───────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(work\s*from\s*home\s*(earn|income|salary|job)|"
            r"earn\s*(rs\.?\s*)?\d[\d,]*\s*(per\s*(day|hour|week)|daily|weekly)|"
            r"part\s*time\s*(job|work|earn)|"
            r"ghar\s*baithe\s*(kamao|earn)|"
            r"daily\s*(rs\.?\s*)?\d[\d,]*\s*(earn|income))\b",
            re.I,
        ),
        "points": 25,
        "flag": "Suspicious job / income offer",
    },

    # ── Fake refund / cashback bait ──────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(refund\s*(of\s*)?(rs\.?\s*)?\d[\d,]*|cashback\s*(of\s*)?(rs\.?\s*)?\d[\d,]*|"
            r"pending\s*refund|claim\s*your\s*refund|refund\s*(process|initiat)|"
            r"paisa\s*wapas|refund\s*milega)\b",
            re.I,
        ),
        "points": 25,
        "flag": "Fake refund / cashback bait",
    },

    # ── Remote-access app requests ───────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(anydesk|teamviewer|quick\s*support|airdroid|"
            r"install\s*(anydesk|teamviewer|remote)|"
            r"screen\s*share\s*(karo|kijiye|please))\b",
            re.I,
        ),
        "points": 50,
        "flag": "Remote-access app requested (AnyDesk / TeamViewer) — very high risk",
    },

    # ── Click-the-link push ──────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(click\s*(on\s*)?the\s*link|click\s*here\s*(to|and)|"
            r"visit\s*the\s*link|open\s*the\s*link|is\s*link\s*par\s*(click|ja)|"
            r"neeche\s*(diye\s*gaye\s*)?link\s*(par|pe)\s*click)\b",
            re.I,
        ),
        "points": 15,
        "flag": "Pressuring to click a link",
    },

    # ── Family-in-trouble / impersonation ────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(papa\s*(please|mujhe|help)|mummy\s*(please|mujhe|help)|"
            r"phone\s*(kho|toot)\s*(gaya|gya)|"
            r"new\s*number\s*(se\s*)?(baat|call|message)|"
            r"emergency\s*(hai|me|mein)\s*(paisa|paise|money|help)|"
            r"hospital\s*mein\s*(hoon|hai|admit)|"
            r"accident\s*(ho\s*gaya|hua)\s*(paisa|paise|money))\b",
            re.I,
        ),
        "points": 30,
        "flag": "Family-in-trouble impersonation scam",
    },

    # ── Loan app threat ───────────────────────────────────────────────────────
    {
        "pattern": re.compile(
            r"\b(loan\s*(due|overdue|pending|default)|"
            r"contacts\s*(ko|ko\s*call|notify)\s*(karenge|karein|honge)|"
            r"legal\s*action\s*(lenge|hogi)|"
            r"recovery\s*(agent|team)\s*(aaega|aayega|bheja))\b",
            re.I,
        ),
        "points": 30,
        "flag": "Loan app / debt collection threat",
    },
]


# ── Main Tier-1 function ─────────────────────────────────────────────────────

def run_rules(message: str) -> dict:
    """
    Scan *message* against all rules and return a risk summary.
    """
    urls = extract_urls(message)
    score = 0
    flags: list[str] = []
    matched_patterns: list[str] = []

    for rule in _RULES:
        if rule["pattern"].search(message):
            score += rule["points"]
            flags.append(rule["flag"])
            matched_patterns.append(rule["flag"])

    # Cap at 100
    score = min(score, 100)

    # skip_llm: True only when completely clean (no flags, no URLs)
    # This flag is OFF in production — only used for cost-saving experiments later
    skip_llm = (score == 0 and len(urls) == 0)

    return {
        "risk_score": score,
        "flags": flags,
        "urls": urls,
        "skip_llm": skip_llm,   # do NOT act on this yet
    }
