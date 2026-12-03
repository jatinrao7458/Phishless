"""
Events Module (Stage 2, Step 4)
Hashes sender identifiers and stores only privacy-safe warning metadata in Supabase.
Never stores or logs raw message text, call transcripts, or unhashed senders.
"""

from __future__ import annotations
from datetime import datetime, timezone
import hashlib
import hmac
import logging
import os
from pathlib import Path
import re
from typing import Literal, Optional
from uuid import UUID

from dotenv import load_dotenv
from fastapi import APIRouter, Body, Depends, HTTPException, Query
from pydantic import BaseModel, Field

from auth import CurrentUser, get_current_user, require_role
from supabase_client import get_supabase_admin

load_dotenv(Path(__file__).resolve().parent / ".env")

logger = logging.getLogger("scamshield.events")
router = APIRouter(prefix="/events", tags=["events"])

_WARNED_DEFAULT_SALT = False
_VALID_KINDS = {"sms", "call", "screen"}
_WARNING_VERDICTS = {"suspicious", "scam"}

# Change to "true" in backend/.env (SAVE_SAFE_EVENTS=true) to also save "safe" analyses.
SAVE_SAFE_EVENTS: bool = os.getenv("SAVE_SAFE_EVENTS", "false").strip().lower() == "true"

_URL_STRIP_RE = re.compile(r"(?:https?://|www\.)\S+", re.IGNORECASE)


def _sanitize_red_flags(flags: list | None) -> list[str]:
    """Strip raw link URLs from red_flags before saving to the database."""
    cleaned: list[str] = []
    for item in flags or []:
        text = _URL_STRIP_RE.sub("[link removed]", str(item)).strip()
        if text:
            cleaned.append(text)
    return cleaned


def _get_hash_salt() -> bytes:
    global _WARNED_DEFAULT_SALT
    salt = os.getenv("SENDER_HASH_SALT", "").strip()
    if salt:
        return salt.encode("utf-8")
    if not _WARNED_DEFAULT_SALT:
        logger.warning("SENDER_HASH_SALT not set in .env; using temporary dev fallback salt.")
        _WARNED_DEFAULT_SALT = True
    return b"phisless-dev-salt-change-in-env"


def hash_sender(sender: str | None) -> str | None:
    """
    One-way HMAC-SHA256 hash of a sender phone number or name.
    Returns None if sender is empty. Cannot be reversed back to the phone number.
    """
    if not sender:
        return None
    normalized = sender.strip().lower()
    if not normalized:
        return None
    return hmac.new(_get_hash_salt(), normalized.encode("utf-8"), hashlib.sha256).hexdigest()


def save_warning_event(
    member_id: str,
    kind: str,
    sender: str | None,
    analysis: dict,
) -> str | None:
    """
    Persist an event row when verdict is 'suspicious' or 'scam' (or also 'safe'
    when SAVE_SAFE_EVENTS is enabled). Returns the created event UUID, or None
    if skipped or if DB insert fails.
    """
    verdict = analysis.get("verdict")
    allowed = (_WARNING_VERDICTS | {"safe"}) if SAVE_SAFE_EVENTS else _WARNING_VERDICTS
    if verdict not in allowed:
        return None

    safe_kind = kind if kind in _VALID_KINDS else "sms"
    confidence = analysis.get("confidence", 50)
    if not isinstance(confidence, int):
        try:
            confidence = int(confidence)
        except (TypeError, ValueError):
            confidence = 50
    confidence = max(0, min(100, confidence))

    row_payload = {
        "member_id": member_id,
        "kind": safe_kind,
        "sender_hash": hash_sender(sender),
        "verdict": verdict,
        "confidence": confidence,
        "scam_type": analysis.get("scam_type"),
        "red_flags": _sanitize_red_flags(analysis.get("red_flags")),
        "explanation_en": analysis.get("explanation_en") or "Suspicious message detected.",
        "explanation_hi": analysis.get("explanation_hi") or "संदिग्ध संदेश पाया गया।",
    }

    try:
        admin = get_supabase_admin()
        resp = admin.table("events").insert(row_payload).execute()
        rows = resp.data or []
        return rows[0]["id"] if rows else None
    except Exception as exc:
        logger.error("Failed to save warning event (error=%s)", type(exc).__name__)
        return None


_EVENT_COLUMNS = (
    "id, member_id, kind, sender_hash, verdict, original_verdict, confidence, "
    "scam_type, red_flags, explanation_en, explanation_hi, "
    "reviewed_by, reviewed_at, review_note, created_at"
)


class MarkSafeRequest(BaseModel):
    note: Optional[str] = Field(
        default=None,
        max_length=200,
        description="Optional short note explaining why the supervisor marked this safe",
    )


@router.get("")
def list_events(
    member_id: Optional[str] = Query(default=None, description="Optional member UUID filter for supervisors"),
    verdict: Optional[Literal["safe", "suspicious", "scam"]] = Query(
        default=None, description="Optional verdict filter (safe, suspicious, or scam)"
    ),
    limit: int = Query(default=20, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    current_user: CurrentUser = Depends(get_current_user),
) -> dict:
    """
    Either role:
    - Member: returns their own events, newest first, with optional verdict filter & paging.
    - Supervisor: returns events ONLY for members with an active consented link,
      newest first, with optional member_id/verdict filters & paging.
    """
    if member_id is not None:
        try:
            UUID(member_id)
        except ValueError:
            raise HTTPException(status_code=400, detail="Invalid member_id format.")

    admin = get_supabase_admin()

    if current_user.role == "member":
        if member_id is not None and member_id != current_user.id:
            raise HTTPException(
                status_code=403,
                detail="Forbidden. Members can only view their own events.",
            )
        query = (
            admin.table("events")
            .select(_EVENT_COLUMNS)
            .eq("member_id", current_user.id)
        )
        if verdict is not None:
            query = query.eq("verdict", verdict)
        resp = (
            query.order("created_at", desc=True)
            .range(offset, offset + limit - 1)
            .execute()
        )
        rows = resp.data or []
        return {"events": rows, "count": len(rows), "limit": limit, "offset": offset}

    # Supervisor path: require active family link with consent
    links_resp = (
        admin.table("family_links")
        .select("member_id")
        .eq("supervisor_id", current_user.id)
        .eq("status", "active")
        .not_.is_("consent_at", "null")
        .in_("consent_type", ["self", "guardian"])
        .execute()
    )
    allowed_ids = [row["member_id"] for row in (links_resp.data or [])]

    if member_id is not None:
        if member_id not in allowed_ids:
            raise HTTPException(
                status_code=403,
                detail="Forbidden. No active consented family link exists for this member.",
            )
        target_ids = [member_id]
    else:
        target_ids = allowed_ids

    if not target_ids:
        return {"events": [], "count": 0, "limit": limit, "offset": offset}

    prof_resp = (
        admin.table("profiles")
        .select("id, name")
        .in_("id", target_ids)
        .execute()
    )
    names_by_id = {p["id"]: p.get("name") or "" for p in (prof_resp.data or [])}

    query = (
        admin.table("events")
        .select(_EVENT_COLUMNS)
        .in_("member_id", target_ids)
    )
    if verdict is not None:
        query = query.eq("verdict", verdict)

    ev_resp = (
        query.order("created_at", desc=True)
        .range(offset, offset + limit - 1)
        .execute()
    )
    rows = ev_resp.data or []
    for row in rows:
        row["member_name"] = names_by_id.get(row["member_id"], "")
    return {"events": rows, "count": len(rows), "limit": limit, "offset": offset}


@router.post("/{event_id}/mark-safe")
def mark_event_safe(
    event_id: str,
    payload: Optional[MarkSafeRequest] = Body(default=None),
    supervisor: CurrentUser = Depends(require_role("supervisor")),
) -> dict:
    """
    Supervisor-only: mark an actively linked member's flagged event as safe.
    Preserves original_verdict and records reviewed_by, reviewed_at, and optional review_note.
    """
    try:
        UUID(event_id)
    except ValueError:
        raise HTTPException(status_code=400, detail="Invalid event_id format.")

    admin = get_supabase_admin()
    ev_resp = (
        admin.table("events")
        .select("id, member_id, verdict, original_verdict")
        .eq("id", event_id)
        .maybe_single()
        .execute()
    )
    event_row = getattr(ev_resp, "data", None)
    if not event_row:
        raise HTTPException(status_code=404, detail="Event not found.")

    # Verify active consented link between this supervisor and the event's member
    link_resp = (
        admin.table("family_links")
        .select("id")
        .eq("supervisor_id", supervisor.id)
        .eq("member_id", event_row["member_id"])
        .eq("status", "active")
        .not_.is_("consent_at", "null")
        .in_("consent_type", ["self", "guardian"])
        .maybe_single()
        .execute()
    )
    if not getattr(link_resp, "data", None):
        raise HTTPException(
            status_code=403,
            detail="Forbidden. No active consented family link exists for this member.",
        )

    now_iso = datetime.now(timezone.utc).isoformat()
    note = payload.note.strip() if (payload and payload.note) else None
    original_verdict = event_row.get("original_verdict") or event_row["verdict"]

    updated = (
        admin.table("events")
        .update(
            {
                "original_verdict": original_verdict,
                "verdict": "safe",
                "reviewed_by": supervisor.id,
                "reviewed_at": now_iso,
                "review_note": note,
            }
        )
        .eq("id", event_id)
        .execute()
        .data
    )
    return {"event": updated[0]}


@router.delete("/{event_id}")
def delete_own_event(
    event_id: str,
    member: CurrentUser = Depends(require_role("member")),
) -> dict:
    """Member-only: delete one of their own warning events."""
    try:
        UUID(event_id)
    except ValueError:
        raise HTTPException(status_code=400, detail="Invalid event_id format.")

    admin = get_supabase_admin()
    existing_resp = (
        admin.table("events")
        .select("id, member_id")
        .eq("id", event_id)
        .maybe_single()
        .execute()
    )
    row = getattr(existing_resp, "data", None)
    if not row:
        raise HTTPException(status_code=404, detail="Event not found.")

    if row["member_id"] != member.id:
        raise HTTPException(
            status_code=403,
            detail="Forbidden. You can only delete your own events.",
        )

    admin.table("events").delete().eq("id", event_id).execute()
    return {"deleted": True, "event_id": event_id}
