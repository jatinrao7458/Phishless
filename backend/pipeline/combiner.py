"""
Combiner – Ties Tier 1 (Rules), Tier 2 (URL Checks), and Tier 3 (Gemini LLM)
into a single analyze_message() entry point.
"""

from __future__ import annotations
import time
from pipeline.rules import run_rules
from pipeline.url_checks import run_url_checks
from pipeline.llm_analysis import run_llm_analysis

# Thresholds for the hard-evidence safety net (can raise verdict to "scam", never lower)
_TIER1_HIGH_THRESHOLD = 70
_TIER2_HIGH_THRESHOLD = 70
_COMBINED_HIGH_THRESHOLD = 85

_VERDICT_RANK = {"safe": 0, "suspicious": 1, "scam": 2}


def _raise_verdict(current: str, target: str) -> str:
    """Only raise a verdict (safe -> suspicious -> scam); never lower it."""
    if _VERDICT_RANK.get(target, 1) > _VERDICT_RANK.get(current, 1):
        return target
    return current


def _safe_fallback_result(reason: str) -> dict:
    """Fallback payload if LLM analysis returns unexpected/invalid output."""
    return {
        "verdict": "suspicious",
        "confidence": 50,
        "scam_type": "unknown",
        "red_flags": ["Could not fully analyze this message"],
        "explanation_en": "We could not fully check this message. Please be careful.",
        "explanation_hi": "हम इस संदेश की पूरी जाँच नहीं कर पाए। कृपया सावधान रहें।",
        "advice": "Do not click any links or share any personal information.",
        "_llm_error": reason,
    }


def analyze_message(message: str, skip_clean_llm: bool = False) -> dict:
    """
    Analyze an SMS or WhatsApp message through all three tiers.

    Args:
        message: The raw message text from an unknown sender.
        skip_clean_llm: When True, skip Tier 3 if Tier 1 finds no flags and no URLs.
                        Keep False by default so full pipeline accuracy is measured.

    Returns:
        Structured JSON-serializable dict with verdict, explanations, advice,
        red_flags, tier scores, and timing.
    """
    start = time.perf_counter()
    text = (message or "").strip()

    if not text:
        return {
            "verdict": "safe",
            "confidence": 100,
            "scam_type": None,
            "red_flags": [],
            "explanation_en": "No message text was provided to check.",
            "explanation_hi": "जाँच के लिए कोई संदेश नहीं दिया गया।",
            "advice": "Paste a message to analyze it.",
            "tier1_score": 0,
            "tier2_score": 0,
            "safe_browsing_hit": False,
            "safety_net_triggered": False,
            "llm_skipped": True,
            "elapsed_seconds": round(time.perf_counter() - start, 3),
        }

    # Tier 1: Fast offline regex rules + URL extraction
    tier1 = run_rules(text)

    # Tier 2: Offline URL structure/lookalike checks + Google Safe Browsing
    tier2 = run_url_checks(tier1["urls"])

    # Optional fast-path for obviously clean messages (off by default)
    if skip_clean_llm and tier1["skip_llm"]:
        return {
            "verdict": "safe",
            "confidence": 90,
            "scam_type": None,
            "red_flags": [],
            "explanation_en": "No scam patterns or suspicious links were found in this message.",
            "explanation_hi": "इस संदेश में कोई धोखाधड़ी का संकेत या संदिग्ध लिंक नहीं मिला।",
            "advice": "Still avoid sharing OTPs, PINs, or money with unknown senders.",
            "tier1_score": tier1["risk_score"],
            "tier2_score": tier2["link_risk_score"],
            "safe_browsing_hit": False,
            "safety_net_triggered": False,
            "llm_skipped": True,
            "elapsed_seconds": round(time.perf_counter() - start, 3),
        }

    # Tier 3: Gemini LLM analysis (returns safe "suspicious" fallback on error)
    try:
        llm_result = run_llm_analysis(text, tier1, tier2)
        if not isinstance(llm_result, dict) or "verdict" not in llm_result:
            llm_result = _safe_fallback_result("Invalid response structure from LLM")
    except Exception as exc:
        llm_result = _safe_fallback_result(str(exc))

    verdict = llm_result.get("verdict", "suspicious")
    if verdict not in _VERDICT_RANK:
        verdict = "suspicious"

    confidence = llm_result.get("confidence", 50)
    if not isinstance(confidence, (int, float)):
        confidence = 50
    confidence = max(0, min(100, int(confidence)))

    red_flags = list(llm_result.get("red_flags") or [])
    scam_type = llm_result.get("scam_type")

    # Safety net: hard evidence from Tier 1 / Tier 2 can RAISE verdict to "scam", never lower it
    combined_pre_score = tier1["risk_score"] + tier2["link_risk_score"]
    strong_evidence = (
        tier2["safe_browsing_hit"]
        or tier1["risk_score"] >= _TIER1_HIGH_THRESHOLD
        or tier2["link_risk_score"] >= _TIER2_HIGH_THRESHOLD
        or combined_pre_score >= _COMBINED_HIGH_THRESHOLD
    )

    safety_net_triggered = False
    if strong_evidence and verdict != "scam":
        verdict = _raise_verdict(verdict, "scam")
        safety_net_triggered = True
        min_conf = 95 if tier2["safe_browsing_hit"] else 85
        confidence = max(confidence, min_conf)

        # Replace generic fallback flags/type with concrete Tier 1/2 evidence
        pre_flags = tier1["flags"] + tier2["flags"]
        if red_flags == ["Could not fully analyze this message"]:
            red_flags = []
        for flag in pre_flags:
            if flag not in red_flags:
                red_flags.append(flag)
        if not scam_type or scam_type == "unknown":
            scam_type = pre_flags[0] if pre_flags else "High-risk scam indicators"

    result = {
        "verdict": verdict,
        "confidence": confidence,
        "scam_type": scam_type,
        "red_flags": red_flags,
        "explanation_en": llm_result.get(
            "explanation_en",
            "This message shows signs of a scam. Please be careful.",
        ),
        "explanation_hi": llm_result.get(
            "explanation_hi",
            "इस संदेश में धोखाधड़ी के संकेत दिख रहे हैं। कृपया सावधान रहें।",
        ),
        "advice": llm_result.get(
            "advice",
            "Do not click any links, share OTPs/PINs, or send money.",
        ),
        "tier1_score": tier1["risk_score"],
        "tier2_score": tier2["link_risk_score"],
        "safe_browsing_hit": tier2["safe_browsing_hit"],
        "safety_net_triggered": safety_net_triggered,
        "llm_skipped": False,
        "elapsed_seconds": round(time.perf_counter() - start, 3),
    }
    if "_llm_error" in llm_result:
        result["_llm_error"] = llm_result["_llm_error"]

    return result
