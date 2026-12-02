"""
Tier 2 – URL / Domain Risk Checks
Runs offline structural checks first, then optionally calls Google Safe Browsing.
A failed network call NEVER crashes the pipeline — it just adds a note.

Returns:
    {
        "link_risk_score": int (0-100),
        "flags": list[str],
        "safe_browsing_hit": bool,
        "checked_urls": list[str]
    }
"""

from __future__ import annotations
import os
import re
import logging
import requests
import tldextract
from dotenv import load_dotenv

load_dotenv()
logger = logging.getLogger(__name__)

# ── Known-brand real domains ─────────────────────────────────────────────────
# If a URL contains the brand name but is NOT one of these exact registered
# domains, it is a lookalike.

BRAND_REAL_DOMAINS: dict[str, list[str]] = {
    "sbi":       ["sbi.co.in", "onlinesbi.sbi", "sbimf.com"],
    "hdfc":      ["hdfcbank.com", "hdfc.com", "hdfclife.com"],
    "icici":     ["icicibank.com", "iciciprulife.com", "icici.com"],
    "axis":      ["axisbank.com", "axisbank.co.in"],
    "paytm":     ["paytm.com", "paytmbank.com"],
    "phonepe":   ["phonepe.com"],
    "amazon":    ["amazon.in", "amazon.com", "amzn.in"],
    "flipkart":  ["flipkart.com", "fkrt.it"],
    "irctc":     ["irctc.co.in", "irctcconnect.com"],
    "indiapost": ["indiapost.gov.in"],
    "uidai":     ["uidai.gov.in"],
    "npci":      ["npci.org.in"],
    "rbi":       ["rbi.org.in"],
    "incometax": ["incometax.gov.in", "incometaxindiaefiling.gov.in"],
    "nsdl":      ["nsdl.co.in", "nsdl.com"],
}

# ── Suspicious TLDs (not exhaustive, just high-risk) ────────────────────────
SUSPICIOUS_TLDS = {
    "xyz", "tk", "ml", "ga", "cf", "gq", "top", "click",
    "work", "loan", "men", "win", "download", "racing",
    "review", "accountant", "stream",
}

# ── URL shortener domains ────────────────────────────────────────────────────
SHORTENER_DOMAINS = {
    "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly",
    "is.gd", "buff.ly", "adf.ly", "bitly.com", "rb.gy",
    "cutt.ly", "short.io", "tiny.cc",
}

# ── Regex helpers ────────────────────────────────────────────────────────────
_MANY_DIGITS_RE = re.compile(r"\d{4,}")          # 4+ digits in domain name
_DASH_BRAND_RE  = re.compile(r"[a-z]+-[a-z]+")  # e.g. sbi-kyc, hdfc-secure


def _normalise_url(url: str) -> str:
    """Add https:// prefix if missing so tldextract parses it correctly."""
    if not url.startswith(("http://", "https://")):
        return "https://" + url
    return url


def _check_single_url(url: str) -> tuple[int, list[str]]:
    """
    Return (score, flags) for one URL.
    Score is 0-100; multiple signals accumulate.
    """
    score = 0
    flags: list[str] = []
    normalised = _normalise_url(url)

    # ── tldextract gives us: subdomain, domain, suffix ──────────────────────
    ext = tldextract.extract(normalised)
    registered_domain = f"{ext.domain}.{ext.suffix}".lower()   # e.g. sbi-kyc.xyz
    full_domain       = normalised.split("/")[2].lower()        # includes subdomains

    # 1. Shortener
    if registered_domain in SHORTENER_DOMAINS or ext.domain in {d.split(".")[0] for d in SHORTENER_DOMAINS}:
        score += 20
        flags.append(f"Shortened link ({registered_domain}) — real destination hidden")

    # 2. No HTTPS
    if url.startswith("http://"):
        score += 10
        flags.append("Link uses HTTP (not secure)")

    # 3. Suspicious TLD
    if ext.suffix.lower() in SUSPICIOUS_TLDS:
        score += 25
        flags.append(f"Suspicious domain ending (.{ext.suffix})")

    # 4. Lots of digits in domain name
    if _MANY_DIGITS_RE.search(ext.domain):
        score += 15
        flags.append(f"Domain name full of numbers ({registered_domain}) — common in fake sites")

    # 5. Lookalike brand check
    for brand, real_domains in BRAND_REAL_DOMAINS.items():
        # Does the full URL contain the brand name...
        if brand in full_domain:
            # ...but the registered domain is NOT an official one?
            if registered_domain not in real_domains:
                score += 40
                flags.append(
                    f"Lookalike domain — pretends to be {brand.upper()} "
                    f"but real domain is '{registered_domain}', not an official site"
                )
                break  # one brand match is enough

    # 6. Dashes in domain (e.g. sbi-kyc-update.com) — mild signal
    if ext.domain.count("-") >= 1:
        score += 10
        flags.append(f"Domain has dashes ({ext.domain}) — often used in phishing sites")

    return min(score, 100), flags


# ── Google Safe Browsing ─────────────────────────────────────────────────────

def _safe_browsing_check(urls: list[str]) -> tuple[bool, list[str]]:
    """
    Returns (hit_found, flags).
    Silently returns (False, []) if no key is set or any error occurs.
    """
    api_key = os.getenv("SAFE_BROWSING_API_KEY", "")
    if not api_key:
        return False, []

    endpoint = f"https://safebrowsing.googleapis.com/v4/threatMatches:find?key={api_key}"
    body = {
        "client": {"clientId": "phisless-scam-detector", "clientVersion": "1.0"},
        "threatInfo": {
            "threatTypes": [
                "MALWARE", "SOCIAL_ENGINEERING",
                "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION",
            ],
            "platformTypes": ["ANY_PLATFORM"],
            "threatEntryTypes": ["URL"],
            "threatEntries": [{"url": _normalise_url(u)} for u in urls],
        },
    }

    try:
        # Some API keys are restricted to certain referers; send a neutral header
        headers = {"Referer": "https://phisless.app", "Content-Type": "application/json"}
        resp = requests.post(endpoint, json=body, headers=headers, timeout=5)
        resp.raise_for_status()
        data = resp.json()
        if data.get("matches"):
            matched_urls = [m["threat"]["url"] for m in data["matches"]]
            flags = [f"⚠️ Google Safe Browsing flagged: {u}" for u in matched_urls]
            return True, flags
        return False, []

    except Exception as exc:
        # Network errors, quota exceeded, bad key — log without leaking API key
        safe_msg = re.sub(r"key=[^&\s]+", "key=***", str(exc))
        logger.warning("Safe Browsing check failed (skipped): %s", safe_msg)
        return False, []


# ── Main Tier-2 function ─────────────────────────────────────────────────────

def run_url_checks(urls: list[str]) -> dict:
    """
    Check all URLs extracted by Tier 1.
    Returns a dict with link_risk_score, flags, safe_browsing_hit, checked_urls.
    """
    if not urls:
        return {
            "link_risk_score": 0,
            "flags": [],
            "safe_browsing_hit": False,
            "checked_urls": [],
        }

    total_score = 0
    all_flags: list[str] = []

    for url in urls:
        s, f = _check_single_url(url)
        total_score += s
        all_flags.extend(f)

    # Cap combined score
    total_score = min(total_score, 100)

    # Google Safe Browsing (graceful fail)
    sb_hit, sb_flags = _safe_browsing_check(urls)
    if sb_hit:
        total_score = min(total_score + 50, 100)
        all_flags.extend(sb_flags)

    return {
        "link_risk_score": total_score,
        "flags": all_flags,
        "safe_browsing_hit": sb_hit,
        "checked_urls": urls,
    }
