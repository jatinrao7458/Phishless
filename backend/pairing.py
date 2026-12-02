"""
Family Pairing Endpoints (Stage 2, Step 3 – Part 2)
Never logs pairing codes or login tokens.
"""

from __future__ import annotations
from collections import defaultdict, deque
from datetime import datetime, timedelta, timezone
import logging
import re
import secrets
import threading
import time
from typing import Literal
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException
from postgrest.exceptions import APIError
from pydantic import BaseModel, Field

from auth import CurrentUser, get_current_user, require_role
from consent import CONSENT_TEXT_EN
from supabase_client import get_supabase_admin

logger = logging.getLogger("scamshield.pairing")

router = APIRouter(prefix="/pairing", tags=["pairing"])

CODE_EXPIRY_MINUTES = 10
MAX_ACTIVE_CODES_PER_SUPERVISOR = 3
MAX_WRONG_CODE_ATTEMPTS = 5
RATE_LIMIT_WINDOW_SECONDS = 60

_CODE_RE = re.compile(r"^[0-9]{6}$")
_GENERIC_CODE_ERROR = "Invalid or expired pairing code."

# Sliding-window store of wrong code attempt timestamps (monotonic seconds) per user_id
_failed_attempts_by_user: dict[str, deque[float]] = defaultdict(deque)
_rate_limit_lock = threading.Lock()


def _prune_old_attempts(attempts: deque[float], now_mono: float) -> None:
    cutoff = now_mono - RATE_LIMIT_WINDOW_SECONDS
    while attempts and attempts[0] <= cutoff:
        attempts.popleft()


def _check_code_rate_limit(user_id: str) -> None:
    """Block a user with 429 if they made >= MAX_WRONG_CODE_ATTEMPTS wrong tries in the last minute."""
    now_mono = time.monotonic()
    with _rate_limit_lock:
        attempts = _failed_attempts_by_user[user_id]
        _prune_old_attempts(attempts, now_mono)
        if len(attempts) >= MAX_WRONG_CODE_ATTEMPTS:
            retry_after = max(1, int(RATE_LIMIT_WINDOW_SECONDS - (now_mono - attempts[0])) + 1)
            raise HTTPException(
                status_code=429,
                detail="Too many wrong pairing code attempts. Please wait a minute and try again.",
                headers={"Retry-After": str(retry_after)},
            )


def _record_failed_code_attempt(user_id: str) -> None:
    """Record one failed code lookup timestamp for sliding-window rate limiting."""
    now_mono = time.monotonic()
    with _rate_limit_lock:
        attempts = _failed_attempts_by_user[user_id]
        _prune_old_attempts(attempts, now_mono)
        attempts.append(now_mono)


class PreviewCodeRequest(BaseModel):
    code: str = Field(..., description="6-digit pairing code shared by supervisor")


class AcceptCodeRequest(BaseModel):
    code: str = Field(..., description="6-digit pairing code shared by supervisor")
    agreed: bool = Field(..., description="Member must explicitly agree to link and share safety alerts")
    consent_type: Literal["self", "guardian"] = Field(
        default="self",
        description="self when member consents for themselves; guardian when parent consents for a child",
    )


def _generate_pairing_code() -> str:
    """
    Generate a cryptographically random 6-digit numeric code using the OS CSPRNG
    (secrets module) so codes cannot be predicted from previous codes.
    """
    return f"{secrets.randbelow(1_000_000):06d}"


@router.post("/code")
def create_pairing_code(
    supervisor: CurrentUser = Depends(require_role("supervisor")),
) -> dict:
    """
    Supervisor-only: create a single-use 6-digit pairing code valid for 10 minutes.
    Limits each supervisor to MAX_ACTIVE_CODES_PER_SUPERVISOR active codes at once.
    """
    admin = get_supabase_admin()
    now_utc = datetime.now(timezone.utc)

    active_resp = (
        admin.table("pairing_codes")
        .select("id")
        .eq("supervisor_id", supervisor.id)
        .eq("used", False)
        .gt("expires_at", now_utc.isoformat())
        .execute()
    )
    active_count = len(active_resp.data or [])
    if active_count >= MAX_ACTIVE_CODES_PER_SUPERVISOR:
        raise HTTPException(
            status_code=429,
            detail=(
                f"Active code limit reached ({MAX_ACTIVE_CODES_PER_SUPERVISOR}). "
                "Wait for an existing code to expire or be used before creating another."
            ),
        )

    expires_at = now_utc + timedelta(minutes=CODE_EXPIRY_MINUTES)

    # Retry a few times in the rare event a random 6-digit code collides with an active one
    for _ in range(5):
        code = _generate_pairing_code()
        try:
            admin.table("pairing_codes").insert(
                {
                    "code": code,
                    "supervisor_id": supervisor.id,
                    "expires_at": expires_at.isoformat(),
                    "used": False,
                }
            ).execute()
            return {
                "code": code,
                "expires_at": expires_at.isoformat(),
                "expires_in_minutes": CODE_EXPIRY_MINUTES,
            }
        except APIError as err:
            # Unique constraint violation (23505) on active code -> retry with a new random code
            if err.code == "23505":
                continue
            logger.error("Database error while creating pairing code: %s", err.code)
            raise HTTPException(
                status_code=500,
                detail="Could not create pairing code right now. Please try again.",
            )

    raise HTTPException(
        status_code=503,
        detail="Could not allocate a unique pairing code. Please try again.",
    )


@router.post("/preview")
def preview_pairing_code(
    payload: PreviewCodeRequest,
    member: CurrentUser = Depends(require_role("member")),
) -> dict:
    """
    Member-only: preview who created a pairing code and what will be shared.
    Does NOT consume the code, and returns one generic error for wrong,
    expired, or already-used codes.
    """
    _check_code_rate_limit(member.id)

    code = payload.code.strip()
    if not _CODE_RE.match(code):
        _record_failed_code_attempt(member.id)
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    admin = get_supabase_admin()
    now_iso = datetime.now(timezone.utc).isoformat()

    code_resp = (
        admin.table("pairing_codes")
        .select("supervisor_id")
        .eq("code", code)
        .eq("used", False)
        .gt("expires_at", now_iso)
        .maybe_single()
        .execute()
    )
    code_row = getattr(code_resp, "data", None)
    if not code_row:
        _record_failed_code_attempt(member.id)
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    sup_id = code_row["supervisor_id"]
    if sup_id == member.id:
        _record_failed_code_attempt(member.id)
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    sup_resp = (
        admin.table("profiles")
        .select("name")
        .eq("id", sup_id)
        .eq("role", "supervisor")
        .maybe_single()
        .execute()
    )
    sup_profile = getattr(sup_resp, "data", None)
    if not sup_profile:
        _record_failed_code_attempt(member.id)
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    return {
        "supervisor_name": sup_profile.get("name") or "Family Supervisor",
        "consent": CONSENT_TEXT_EN,
    }


@router.post("/accept")
def accept_pairing_code(
    payload: AcceptCodeRequest,
    member: CurrentUser = Depends(require_role("member")),
) -> dict:
    """
    Member-only: explicitly accept a pairing code, create an active family_links
    row with consent timestamp, and atomically mark the code as used.
    """
    if not payload.agreed:
        raise HTTPException(
            status_code=400,
            detail="Explicit consent (agreed=true) is required to link accounts.",
        )

    _check_code_rate_limit(member.id)

    code = payload.code.strip()
    if not _CODE_RE.match(code):
        _record_failed_code_attempt(member.id)
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    admin = get_supabase_admin()
    try:
        rpc_resp = admin.rpc(
            "redeem_pairing_code",
            {
                "p_code": code,
                "p_member_id": member.id,
                "p_consent_type": payload.consent_type,
            },
        ).execute()
    except APIError as err:
        msg = str(err)
        if "INVALID_OR_EXPIRED_CODE" in msg:
            _record_failed_code_attempt(member.id)
            raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)
        if "SELF_LINK_NOT_ALLOWED" in msg:
            raise HTTPException(status_code=400, detail="You cannot link your account to itself.")
        if "DUPLICATE_LINK" in msg:
            raise HTTPException(
                status_code=409,
                detail="An active link with this supervisor already exists.",
            )
        if "INVALID_ROLES" in msg:
            raise HTTPException(
                status_code=403,
                detail="Only a member account can link to a supervisor account.",
            )
        logger.error("Unexpected database error during pairing accept: %s", err.code)
        raise HTTPException(status_code=500, detail="Could not complete pairing right now.")

    rows = rpc_resp.data or []
    if not rows:
        raise HTTPException(status_code=400, detail=_GENERIC_CODE_ERROR)

    link = rows[0]
    return {
        "link_id": link["link_id"],
        "supervisor_id": link["supervisor_id"],
        "supervisor_name": link["supervisor_name"],
        "member_id": link["member_id"],
        "status": link["status"],
        "consent_type": link["consent_type"],
        "consent_at": link["consent_at"],
    }


@router.get("/links")
def list_my_links(
    current_user: CurrentUser = Depends(get_current_user),
) -> dict:
    """
    Either role: list only the caller's own family links and their current status.
    """
    admin = get_supabase_admin()
    resp = (
        admin.table("family_links")
        .select(
            "id, supervisor_id, member_id, status, consent_type, "
            "consent_at, revoked_at, created_at"
        )
        .or_(f"supervisor_id.eq.{current_user.id},member_id.eq.{current_user.id}")
        .order("created_at", desc=True)
        .execute()
    )
    rows = resp.data or []

    # Look up names of the other users involved so the UI can display them cleanly
    other_ids = list({
        row["member_id"] if row["supervisor_id"] == current_user.id else row["supervisor_id"]
        for row in rows
    })
    names_by_id: dict[str, str] = {}
    if other_ids:
        prof_resp = (
            admin.table("profiles")
            .select("id, name")
            .in_("id", other_ids)
            .execute()
        )
        for p in (prof_resp.data or []):
            names_by_id[p["id"]] = p.get("name") or ""

    links = []
    for row in rows:
        is_supervisor = row["supervisor_id"] == current_user.id
        other_id = row["member_id"] if is_supervisor else row["supervisor_id"]
        links.append(
            {
                "link_id": row["id"],
                "my_role_in_link": "supervisor" if is_supervisor else "member",
                "other_user_id": other_id,
                "other_user_name": names_by_id.get(other_id, ""),
                "supervisor_id": row["supervisor_id"],
                "member_id": row["member_id"],
                "status": row["status"],
                "consent_type": row["consent_type"],
                "consent_at": row["consent_at"],
                "revoked_at": row.get("revoked_at"),
                "created_at": row["created_at"],
            }
        )

    return {"links": links}


@router.post("/links/{link_id}/revoke")
def revoke_family_link(
    link_id: str,
    current_user: CurrentUser = Depends(get_current_user),
) -> dict:
    """
    Member or supervisor (for their own links only): immediately set status to
    'revoked' and record the revocation time.
    """
    try:
        UUID(link_id)
    except ValueError:
        raise HTTPException(status_code=400, detail="Invalid link ID format.")

    admin = get_supabase_admin()
    existing_resp = (
        admin.table("family_links")
        .select("id, supervisor_id, member_id, status, revoked_at")
        .eq("id", link_id)
        .maybe_single()
        .execute()
    )
    link_row = getattr(existing_resp, "data", None)
    if not link_row:
        raise HTTPException(status_code=404, detail="Family link not found.")

    if current_user.id not in (link_row["supervisor_id"], link_row["member_id"]):
        raise HTTPException(
            status_code=403,
            detail="Forbidden. You can only revoke links that belong to you.",
        )

    if link_row["status"] == "revoked":
        return {
            "link_id": link_row["id"],
            "status": "revoked",
            "revoked_at": link_row.get("revoked_at"),
        }

    now_iso = datetime.now(timezone.utc).isoformat()
    updated = (
        admin.table("family_links")
        .update(
            {
                "status": "revoked",
                "revoked_at": now_iso,
                "revoked_by": current_user.id,
            }
        )
        .eq("id", link_id)
        .execute()
        .data
    )
    row = updated[0]
    return {
        "link_id": row["id"],
        "status": row["status"],
        "revoked_at": row["revoked_at"],
    }
