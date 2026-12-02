"""
Tier 3 – Gemini LLM Analysis
Sends the message + Tier 1/2 signals to Gemini Flash and parses structured JSON back.
If the LLM call fails or JSON is malformed, returns a safe "suspicious" fallback.
Never crashes the pipeline.
"""

from __future__ import annotations
import os
import json
import logging
import re
from dotenv import load_dotenv
from google import genai
from google.genai import types

load_dotenv()
logger = logging.getLogger(__name__)

# ── Gemini client ────────────────────────────────────────────────────────────
_client: genai.Client | None = None

def _get_client() -> genai.Client:
    global _client
    if _client is None:
        api_key = os.getenv("GEMINI_API_KEY", "")
        if not api_key:
            raise EnvironmentError("GEMINI_API_KEY not set in .env")
        _client = genai.Client(
            api_key=api_key,
            http_options=types.HttpOptions(timeout=20000, api_version="v1beta"),
        )
    return _client


# ── System prompt ─────────────────────────────────────────────────────────────
# This is the most important part. It teaches the model WHAT a scam is,
# and — just as critically — WHAT IS NOT a scam so we avoid false alarms.

_SYSTEM_PROMPT = """
You are ScamShield, an AI assistant that protects people in India from SMS and
WhatsApp scams. Your job is to analyze messages and return a structured verdict.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
WHAT COUNTS AS A SCAM (mark as "scam" or "suspicious"):
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- Asking the recipient to share OTP, PIN, CVV, or password with anyone
- Threatening to block/suspend an account unless the person clicks a link or calls
- Fake KYC demands with a suspicious link
- Claiming the person won a prize/lottery they never entered
- Demanding a fee to release a parcel/courier/customs package
- Threatening electricity disconnection tonight unless payment is made now
- Threatening arrest, police case, or court summons via SMS
- Asking someone to install AnyDesk, TeamViewer, or any remote-access app
- Impersonating a family member from a new number claiming an emergency
- Loan app threatening to call contacts or take legal action if the person doesn't pay immediately
- Job offers promising unrealistically high daily income (e.g. ₹5000/day for simple tasks)
- Refund/cashback offers requiring the person to click a suspicious link or share banking details

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
WHAT IS NOT A SCAM (mark as "safe"):
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- A bank OTP that says "do NOT share this with anyone" — this warning is PROOF it is genuine
- A bank transaction alert (e.g. "Rs.500 debited from your account") with no link
- A delivery update from a known courier (Delhivery, DTDC, Blue Dart, Ekart, Shadowfax)
- A genuine UPI payment confirmation with no link
- A mobile recharge confirmation
- Promotional messages from verified businesses with real official links
- A personal message from a known contact, even if it mentions money
- OTP from UIDAI, IRCTC, or government services — these are legitimate
- Balance update SMS from your own bank
- Missed call alerts or callback requests from known businesses

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
LANGUAGE:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Messages may be in English, Hindi, or Hinglish (mixed Hindi-English).
Analyze the meaning, not just the words. A message in Hindi saying 
"Aapka account band ho jayega" means "Your account will be blocked" — treat it the same.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
CONFIDENCE AND UNCERTAINTY:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- Never claim certainty. If you are unsure, return "suspicious".
- A message that MENTIONS a bank, OTP, or link is NOT automatically a scam.
  Look at WHAT it is asking the person to DO.
- A scam signal from the automated checks (provided below) raises your suspicion
  but does not override your judgment entirely.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
OUTPUT FORMAT — return ONLY valid JSON, no markdown, no explanation outside JSON:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
{
  "verdict": "safe" | "suspicious" | "scam",
  "confidence": <integer 0-100>,
  "scam_type": "<short label or null if safe>",
  "red_flags": ["<short phrase>", ...],
  "explanation_en": "<one sentence a grandparent can understand>",
  "explanation_hi": "<same sentence in simple Hindi>",
  "advice": "<one clear action the person should take>"
}
""".strip()


# ── Fallback result ───────────────────────────────────────────────────────────

def _fallback(reason: str = "LLM unavailable") -> dict:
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


# ── JSON extractor (handles model wrapping output in ```json ... ```) ─────────

def _extract_json(text: str) -> dict:
    # Strip markdown code fences if present
    text = re.sub(r"^```(?:json)?\s*", "", text.strip(), flags=re.IGNORECASE)
    text = re.sub(r"\s*```$", "", text.strip())
    return json.loads(text)


_MODELS = [
    "gemini-flash-lite-latest",
    "gemini-3-flash-preview",
    "gemini-2.5-flash",
]


# ── Main Tier-3 function ──────────────────────────────────────────────────────

def run_llm_analysis(
    message: str,
    tier1: dict,
    tier2: dict,
) -> dict:
    """
    Send message + pre-computed signals to Gemini and return structured verdict.
    Falls back across models on transient errors, and returns a safe fallback
    dict if all models fail.
    """

    # Build the user prompt — include Tier 1/2 signals so the LLM has context
    signals_summary = []
    if tier1["risk_score"] > 0:
        signals_summary.append(f"Rule engine risk score: {tier1['risk_score']}/100")
    if tier1["flags"]:
        signals_summary.append("Pattern flags: " + "; ".join(tier1["flags"]))
    if tier1["urls"]:
        signals_summary.append("URLs found: " + ", ".join(tier1["urls"]))
    if tier2["link_risk_score"] > 0:
        signals_summary.append(f"Link risk score: {tier2['link_risk_score']}/100")
    if tier2["flags"]:
        signals_summary.append("Link flags: " + "; ".join(tier2["flags"]))
    if tier2["safe_browsing_hit"]:
        signals_summary.append("⚠️ Google Safe Browsing: URL is known malicious")

    signals_block = (
        "\n\nAUTOMATED PRE-CHECKS:\n" + "\n".join(f"- {s}" for s in signals_summary)
        if signals_summary
        else "\n\nAUTOMATED PRE-CHECKS: No pattern flags or link warnings detected."
    )

    user_prompt = (
        f"Analyze this message and return ONLY the JSON verdict:\n\n"
        f"MESSAGE:\n{message}"
        f"{signals_block}"
    )

    last_exc: Exception | None = None
    client = None
    try:
        client = _get_client()
    except Exception as exc:
        logger.warning("Gemini client init failed: %s", exc)
        return _fallback(str(exc))

    for model_name in _MODELS:
        try:
            response = client.models.generate_content(
                model=model_name,
                contents=user_prompt,
                config=types.GenerateContentConfig(
                    system_instruction=_SYSTEM_PROMPT,
                    temperature=0.1,          # low temp = more consistent, less creative
                    max_output_tokens=1024,
                    response_mime_type="application/json",
                ),
            )

            raw_text = (response.text or "").strip()
            result = _extract_json(raw_text)

            # Validate required fields exist
            required = {"verdict", "confidence", "scam_type", "red_flags",
                        "explanation_en", "explanation_hi", "advice"}
            missing = required - result.keys()
            if missing:
                raise ValueError(f"LLM JSON missing fields: {missing}")

            # Normalise verdict to known values
            if result["verdict"] not in ("safe", "suspicious", "scam"):
                result["verdict"] = "suspicious"

            return result

        except Exception as exc:
            last_exc = exc
            logger.warning("LLM model %s failed (%s); trying fallback if available.", model_name, exc)

    return _fallback(str(last_exc))
