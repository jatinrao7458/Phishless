"""
Firebase Cloud Messaging (FCM) & Device Token Endpoints (Stage 3, Part 5)
- Registers / refreshes / removes device FCM tokens behind login.
- Sends push alerts ONLY to actively linked supervisors when a member event is saved.
- Never includes message text, phone numbers, or URLs in pushes or logs.
- Push errors never affect the member's /analyze verdict.
"""

from __future__ import annotations
from datetime import datetime, timezone
import logging
import os
from pathlib import Path
from typing import Literal

from dotenv import load_dotenv
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from auth import CurrentUser, get_current_user
from supabase_client import get_supabase_admin

load_dotenv(Path(__file__).resolve().parent / ".env")

logger = logging.getLogger("scamshield.push")
router = APIRouter(prefix="/devices", tags=["devices"])

_BASE_DIR = Path(__file__).resolve().parent
_FIREBASE_APP = None
_WARNED_MISSING_FIREBASE = False


class DeviceTokenRequest(BaseModel):
    fcm_token: str = Field(..., min_length=10, max_length=4096, description="Firebase device registration token")
    platform: Literal["android", "web"] = Field(default="android")


class UnregisterTokenRequest(BaseModel):
    fcm_token: str = Field(..., min_length=10, max_length=4096)


def _get_firebase_app():
    """Lazily initialize Firebase Admin SDK using FIREBASE_SERVICE_ACCOUNT_PATH in .env."""
    global _FIREBASE_APP, _WARNED_MISSING_FIREBASE
    if _FIREBASE_APP is not None:
        return _FIREBASE_APP

    raw_path = os.getenv("FIREBASE_SERVICE_ACCOUNT_PATH", "").strip()
    if not raw_path:
        if not _WARNED_MISSING_FIREBASE:
            logger.warning("FIREBASE_SERVICE_ACCOUNT_PATH not set in .env; push alerts skipped.")
            _WARNED_MISSING_FIREBASE = True
        return None

    cred_path = Path(raw_path)
    if not cred_path.is_absolute():
        cred_path = _BASE_DIR / cred_path

    if not cred_path.exists():
        if not _WARNED_MISSING_FIREBASE:
            logger.warning("Firebase service account file not found; push alerts skipped.")
            _WARNED_MISSING_FIREBASE = True
        return None

    try:
        import firebase_admin
        from firebase_admin import credentials

        if firebase_admin._apps:
            _FIREBASE_APP = firebase_admin.get_app()
        else:
            cred = credentials.Certificate(str(cred_path))
            _FIREBASE_APP = firebase_admin.initialize_app(cred)
        return _FIREBASE_APP
    except Exception as exc:
        logger.error("Failed to initialize Firebase Admin SDK (%s)", type(exc).__name__)
        return None


@router.post("/register-token")
def register_device_token(
    payload: DeviceTokenRequest,
    current_user: CurrentUser = Depends(get_current_user),
) -> dict:
    """Store or refresh the caller's FCM device token."""
    token = payload.fcm_token.strip()
    if len(token) < 10:
        raise HTTPException(status_code=400, detail="Invalid device token.")

    admin = get_supabase_admin()
    now_iso = datetime.now(timezone.utc).isoformat()
    admin.table("device_tokens").upsert(
        {
            "user_id": current_user.id,
            "fcm_token": token,
            "platform": payload.platform,
            "updated_at": now_iso,
        },
        on_conflict="user_id,fcm_token",
    ).execute()
    return {"registered": True}


@router.post("/unregister-token")
def unregister_device_token(
    payload: UnregisterTokenRequest,
    current_user: CurrentUser = Depends(get_current_user),
) -> dict:
    """Remove the caller's FCM device token on sign-out."""
    token = payload.fcm_token.strip()
    admin = get_supabase_admin()
    admin.table("device_tokens").delete().eq("user_id", current_user.id).eq("fcm_token", token).execute()
    return {"unregistered": True}


def notify_linked_supervisors(
    member_id: str,
    member_name: str,
    event_id: str,
    analysis: dict,
) -> int:
    """
    Send an FCM push to actively linked supervisors ONLY.
    Returns count of pushes sent. Never raises (errors are logged without message content).
    """
    verdict = str(analysis.get("verdict", "")).lower()
    if verdict not in ("suspicious", "scam"):
        return 0

    try:
        app = _get_firebase_app()
        if app is None:
            return 0

        admin = get_supabase_admin()
        links_resp = (
            admin.table("family_links")
            .select("supervisor_id")
            .eq("member_id", member_id)
            .eq("status", "active")
            .not_.is_("consent_at", "null")
            .in_("consent_type", ["self", "guardian"])
            .execute()
        )
        sup_ids = list({row["supervisor_id"] for row in (links_resp.data or [])})
        if not sup_ids:
            return 0

        tok_resp = (
            admin.table("device_tokens")
            .select("id, fcm_token")
            .in_("user_id", sup_ids)
            .execute()
        )
        token_rows = tok_resp.data or []
        if not token_rows:
            return 0

        from firebase_admin import messaging

        safe_name = (member_name or "").strip() or "Family Member"
        scam_type = str(analysis.get("scam_type") or "").strip()
        scam_label = scam_type if scam_type and scam_type.lower() != "none" else "potential scam"
        title = f"Phishless Alert: {safe_name}"
        body = f"Likely {scam_label} ({verdict}) — tap to review."

        sent = 0
        for row in token_rows:
            fcm_token = row["fcm_token"]
            msg = messaging.Message(
                notification=messaging.Notification(title=title, body=body),
                data={
                    "event_id": str(event_id),
                    "member_id": str(member_id),
                    "member_name": safe_name,
                    "verdict": verdict,
                    "scam_type": scam_type,
                },
                android=messaging.AndroidConfig(priority="high"),
                token=fcm_token,
            )
            try:
                messaging.send(msg, app=app)
                sent += 1
            except messaging.UnregisteredError:
                admin.table("device_tokens").delete().eq("id", row["id"]).execute()
            except Exception as send_exc:
                logger.warning("Push delivery failed (%s)", type(send_exc).__name__)

        return sent
    except Exception as exc:
        logger.error("Supervisor push notification failed (%s)", type(exc).__name__)
        return 0
