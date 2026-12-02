"""
Authentication & Role Checks (Stage 2, Step 3 – Part 1)
Reads the Bearer token from incoming requests, verifies it with Supabase Auth,
looks up the user's profile/role, and enforces 401 / 403 responses.
Never logs tokens.
"""

from __future__ import annotations
import logging
from dataclasses import dataclass
from typing import Callable

from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from supabase_client import get_supabase_admin

logger = logging.getLogger("scamshield.auth")

# auto_error=False so missing headers return 401 consistently instead of 403
_bearer_scheme = HTTPBearer(auto_error=False)


@dataclass(frozen=True)
class CurrentUser:
    id: str
    role: str
    name: str
    preferred_language: str
    email: str | None = None
    created_at: str | None = None


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer_scheme),
) -> CurrentUser:
    """Verify the Supabase JWT Bearer token and return the caller's id and role."""
    if (
        credentials is None
        or credentials.scheme.lower() != "bearer"
        or not credentials.credentials.strip()
    ):
        raise HTTPException(
            status_code=401,
            detail="Authentication required. Send a valid Authorization: Bearer <token> header.",
        )

    token = credentials.credentials.strip()
    admin = get_supabase_admin()

    try:
        user_resp = admin.auth.get_user(token)
        auth_user = getattr(user_resp, "user", None)
    except Exception:
        # Never log the raw token
        logger.warning("Token verification with Supabase failed.")
        raise HTTPException(
            status_code=401,
            detail="Invalid or expired login token.",
        )

    if auth_user is None or not getattr(auth_user, "id", None):
        raise HTTPException(
            status_code=401,
            detail="Invalid or expired login token.",
        )

    profile_resp = (
        admin.table("profiles")
        .select("id, name, role, preferred_language, created_at")
        .eq("id", auth_user.id)
        .maybe_single()
        .execute()
    )
    profile = getattr(profile_resp, "data", None)
    if not profile:
        raise HTTPException(
            status_code=401,
            detail="User profile does not exist.",
        )

    return CurrentUser(
        id=profile["id"],
        role=profile["role"],
        name=profile.get("name", ""),
        preferred_language=profile.get("preferred_language", "English"),
        email=getattr(auth_user, "email", None),
        created_at=profile.get("created_at"),
    )


def require_role(*allowed_roles: str) -> Callable[..., CurrentUser]:
    """Dependency factory that enforces one of the allowed user roles (403 on mismatch)."""

    def _check_role(current_user: CurrentUser = Depends(get_current_user)) -> CurrentUser:
        if current_user.role not in allowed_roles:
            raise HTTPException(
                status_code=403,
                detail=f"Forbidden. Required role: {', '.join(allowed_roles)}.",
            )
        return current_user

    return _check_role
