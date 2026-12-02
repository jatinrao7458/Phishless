"""
Part 1 Checkpoint – End-to-End Login & Token Verification Test
1. Creates a temporary member test account and signs in to get a JWT token.
2. Calls GET /me without a token -> expects 401.
3. Calls GET /me with an invalid token -> expects 401.
4. Calls GET /me with the real Bearer token -> expects 200 and profile JSON.
5. Verifies require_role('supervisor') blocks the member token with 403.
6. Deletes the temporary test account cleanly.
"""

from __future__ import annotations
import time
from fastapi import Depends
from fastapi.testclient import TestClient

from api import app
from auth import CurrentUser, require_role
from supabase_client import get_supabase_admin, get_supabase_anon


# Temporary route on test client to verify 403 role enforcement
@app.get("/_test_supervisor_only", include_in_schema=False)
def _test_sup_only(user: CurrentUser = Depends(require_role("supervisor"))):
    return {"ok": True, "id": user.id}


def main() -> None:
    admin = get_supabase_admin()
    tag = int(time.time())
    email = f"auth_check_{tag}@example.com"
    password = f"AuthCheck#{tag}"
    user_id = None

    try:
        created = admin.auth.admin.create_user(
            {
                "email": email,
                "password": password,
                "email_confirm": True,
                "user_metadata": {
                    "name": "Auth Test Member",
                    "role": "member",
                    "preferred_language": "English",
                },
            }
        )
        user_id = created.user.id

        # Sign in using the public anon client (just like the Android/web app)
        anon = get_supabase_anon()
        session_resp = anon.auth.sign_in_with_password(
            {"email": email, "password": password}
        )
        token = session_resp.session.access_token

        client = TestClient(app)

        # 1. No token -> 401
        r_no_tok = client.get("/me")
        assert r_no_tok.status_code == 401, f"Expected 401, got {r_no_tok.status_code}"
        print(f"No token check      : {r_no_tok.status_code} ({r_no_tok.json()['detail']})")

        # 2. Invalid token -> 401
        r_bad_tok = client.get("/me", headers={"Authorization": "Bearer not_a_real_token"})
        assert r_bad_tok.status_code == 401, f"Expected 401, got {r_bad_tok.status_code}"
        print(f"Invalid token check : {r_bad_tok.status_code} ({r_bad_tok.json()['detail']})")

        # 3. Valid token -> 200 + profile
        r_ok = client.get("/me", headers={"Authorization": f"Bearer {token}"})
        assert r_ok.status_code == 200, f"Expected 200, got {r_ok.status_code}: {r_ok.text}"
        prof = r_ok.json()
        assert prof["id"] == user_id and prof["role"] == "member", prof
        print(f"Valid token (/me)   : {r_ok.status_code} (role={prof['role']}, name={prof['name']})")

        # 4. Wrong role -> 403
        r_wrong_role = client.get(
            "/_test_supervisor_only", headers={"Authorization": f"Bearer {token}"}
        )
        assert r_wrong_role.status_code == 403, f"Expected 403, got {r_wrong_role.status_code}"
        print(f"Wrong role check    : {r_wrong_role.status_code} ({r_wrong_role.json()['detail']})")

        print("\nPart 1 auth checkpoint PASSED!")

    finally:
        if user_id:
            try:
                admin.auth.admin.delete_user(user_id)
            except Exception:
                pass


if __name__ == "__main__":
    main()
