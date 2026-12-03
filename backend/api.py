"""
ScamShield HTTP API (FastAPI)
Exposes the three-tier scam-detection pipeline over HTTP for the Android app
and web dashboard. Keeps main.py (the terminal tool) separate.
"""

from __future__ import annotations
import logging
import os
import time
from pathlib import Path
from typing import Literal, Optional

from dotenv import load_dotenv
from fastapi import Depends, FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field

# Load API keys from backend/.env only (never hardcode secrets)
load_dotenv(Path(__file__).resolve().parent / ".env")

from auth import CurrentUser, get_current_user, require_role  # noqa: E402
from events import router as events_router, save_warning_event  # noqa: E402
from limits import enforce_analyze_limits  # noqa: E402
from pairing import router as pairing_router  # noqa: E402
from pipeline.combiner import analyze_message  # noqa: E402
from push import notify_linked_supervisors, router as push_router  # noqa: E402

logger = logging.getLogger("scamshield.api")

MAX_MESSAGE_LENGTH = 5000

app = FastAPI(
    title="ScamShield API",
    description="Analyzes SMS/WhatsApp messages for scams without blocking.",
    version="1.0.0",
)

# CORS: open ("*") during local development; tighten via ALLOWED_ORIGINS in .env later
_raw_origins = os.getenv("ALLOWED_ORIGINS", "*").strip()
_allowed_origins = [o.strip() for o in _raw_origins.split(",") if o.strip()] or ["*"]

app.add_middleware(
    CORSMiddleware,
    allow_origins=_allowed_origins,
    allow_credentials=False,
    allow_methods=["GET", "POST", "DELETE"],
    allow_headers=["*"],
)

app.include_router(pairing_router)
app.include_router(events_router)
app.include_router(push_router)


@app.exception_handler(Exception)
def unhandled_exception_handler(request: Request, exc: Exception) -> JSONResponse:
    """Catch-all handler so internal details, keys, or message text are never leaked."""
    logger.error("Unhandled server error on %s (%s)", request.url.path, type(exc).__name__)
    return JSONResponse(
        status_code=500,
        content={"detail": "Something went wrong. Please try again later."},
    )


class AnalyzeRequest(BaseModel):
    message: str = Field(..., description="SMS or WhatsApp message text to analyze")
    sender: Optional[str] = Field(
        default=None,
        max_length=120,
        description="Optional sender phone number or name (may be empty)",
    )
    kind: Literal["sms", "call", "screen"] = Field(
        default="sms",
        description="Source channel: sms, call, or screen",
    )


def _api_fallback(elapsed_ms: float) -> dict:
    """Safe fallback response if an unexpected pipeline error occurs."""
    return {
        "verdict": "suspicious",
        "confidence": 50,
        "scam_type": "unknown",
        "red_flags": ["Could not fully analyze this message"],
        "explanation_en": "We could not fully check this message. Please be careful.",
        "explanation_hi": "हम इस संदेश की पूरी जाँच नहीं कर पाए। कृपया सावधान रहें।",
        "advice": "Do not click any links or share any personal information.",
        "tier1_score": 0,
        "tier2_score": 0,
        "safe_browsing_hit": False,
        "safety_net_triggered": False,
        "llm_skipped": False,
        "elapsed_seconds": round(elapsed_ms / 1000, 3),
        "tiers_used": ["fallback"],
        "processing_time_ms": elapsed_ms,
        "event_saved": False,
        "event_id": None,
    }


@app.get("/health")
def health_check() -> dict[str, str]:
    """Simple check to confirm the server is running."""
    return {"status": "ok"}


@app.get("/me")
def get_my_profile(current_user: CurrentUser = Depends(get_current_user)) -> dict:
    """Return the authenticated caller's profile (for end-to-end login testing)."""
    return {
        "id": current_user.id,
        "email": current_user.email,
        "name": current_user.name,
        "role": current_user.role,
        "preferred_language": current_user.preferred_language,
        "created_at": current_user.created_at,
    }


@app.post("/analyze")
def analyze_endpoint(
    payload: AnalyzeRequest,
    member: CurrentUser = Depends(require_role("member")),
) -> dict:
    """
    Run the three-tier scam-detection pipeline on a message (member login required).
    Supervisors receive 403; unauthenticated callers receive 401.
    """
    cleaned_message = payload.message.strip()

    if not cleaned_message:
        raise HTTPException(
            status_code=400,
            detail="Message cannot be empty. Please provide the message text to analyze.",
        )

    if len(cleaned_message) > MAX_MESSAGE_LENGTH:
        raise HTTPException(
            status_code=400,
            detail=(
                f"Message is too long ({len(cleaned_message)} characters). "
                f"Maximum allowed length is {MAX_MESSAGE_LENGTH} characters."
            ),
        )

    enforce_analyze_limits(member.id)

    start = time.perf_counter()
    try:
        result = analyze_message(cleaned_message)
    except Exception as exc:
        elapsed_ms = round((time.perf_counter() - start) * 1000, 2)
        # Privacy rule: log error metadata only, NEVER the message text or sender
        logger.error(
            "Unexpected pipeline failure (msg_len=%d, error=%s)",
            len(cleaned_message),
            type(exc).__name__,
        )
        return _api_fallback(elapsed_ms)

    elapsed_ms = round((time.perf_counter() - start) * 1000, 2)

    tiers_used = ["tier1_rules", "tier2_url_checks"]
    if not result.get("llm_skipped"):
        if "_llm_error" in result:
            logger.warning(
                "LLM tier fell back to safe suspicious mode (msg_len=%d)",
                len(cleaned_message),
            )
            tiers_used.append("tier3_llm_fallback")
        else:
            tiers_used.append("tier3_llm")

    response = dict(result)
    response.pop("_llm_error", None)
    response["tiers_used"] = tiers_used
    response["processing_time_ms"] = elapsed_ms

    event_id = save_warning_event(
        member_id=member.id,
        kind=payload.kind,
        sender=payload.sender,
        analysis=response,
    )

    if event_id is not None:
        notify_linked_supervisors(
            member_id=member.id,
            member_name=member.name or member.email or "Family Member",
            event_id=event_id,
            analysis=response,
        )

    response["event_saved"] = event_id is not None
    response["event_id"] = event_id
    return response
