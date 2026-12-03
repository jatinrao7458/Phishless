"""
Stage 2, Step 3 – Part 4: Full 7-Test Pairing & Access Control Suite
Uses temporary test accounts (Supervisor A, Supervisor B, Member 1, plus Member 2
for the second-member used-code check) and cleans them all up afterward.
Never prints tokens or pairing codes.
"""

from __future__ import annotations
from datetime import datetime, timedelta, timezone
import hashlib
import time

from fastapi.testclient import TestClient
from postgrest.exceptions import APIError

from api import app
from supabase_client import get_supabase_admin, get_supabase_anon


def _auth_header(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}


def _create_user(admin, email: str, password: str, name: str, role: str) -> str:
    resp = admin.auth.admin.create_user(
        {
            "email": email,
            "password": password,
            "email_confirm": True,
            "user_metadata": {
                "name": name,
                "role": role,
                "preferred_language": "English",
            },
        }
    )
    return resp.user.id


def _sign_in_anon(email: str, password: str):
    sb = get_supabase_anon()
    session = sb.auth.sign_in_with_password({"email": email, "password": password}).session
    return sb, session.access_token


def main() -> None:
    admin = get_supabase_admin()
    tag = int(time.time())
    pw = f"PairE2E#{tag}"

    accounts = {
        "sup_a": (f"e2e_sup_a_{tag}@example.com", "Supervisor A", "supervisor"),
        "sup_b": (f"e2e_sup_b_{tag}@example.com", "Supervisor B", "supervisor"),
        "mem_1": (f"e2e_mem_1_{tag}@example.com", "Member 1", "member"),
        "mem_2": (f"e2e_mem_2_{tag}@example.com", "Member 2", "member"),
    }
    uids: dict[str, str] = {}

    try:
        print("Setup: creating temporary test accounts...")
        for key, (email, name, role) in accounts.items():
            uids[key] = _create_user(admin, email, pw, name, role)

        sb_a, tok_a = _sign_in_anon(accounts["sup_a"][0], pw)
        sb_b, tok_b = _sign_in_anon(accounts["sup_b"][0], pw)
        _, tok_m1 = _sign_in_anon(accounts["mem_1"][0], pw)
        _, tok_m2 = _sign_in_anon(accounts["mem_2"][0], pw)

        # Insert a synthetic event for Member 1 (no raw message text)
        admin.table("events").insert(
            {
                "member_id": uids["mem_1"],
                "kind": "sms",
                "sender_hash": hashlib.sha256(b"test_sender").hexdigest()[:16],
                "verdict": "scam",
                "confidence": 96,
                "scam_type": "Fake KYC",
                "red_flags": ["Fake KYC update demand"],
                "explanation_en": "Pretends to be a bank asking for KYC.",
                "explanation_hi": "बैंक बनकर केवाईसी अपडेट करने का झांसा।",
            }
        ).execute()

        client = TestClient(app)

        # ── TEST 1: Full happy path ───────────────────────────────────────────
        r_code = client.post("/pairing/code", headers=_auth_header(tok_a))
        assert r_code.status_code == 200, r_code.text
        code1 = r_code.json()["code"]

        r_prev = client.post(
            "/pairing/preview",
            json={"code": code1},
            headers=_auth_header(tok_m1),
        )
        assert r_prev.status_code == 200, r_prev.text
        prev_data = r_prev.json()
        assert prev_data["supervisor_name"] == "Supervisor A"
        assert "what_is_shared" in prev_data["consent"]
        assert "what_is_not_shared" in prev_data["consent"]

        r_acc = client.post(
            "/pairing/accept",
            json={"code": code1, "agreed": True, "consent_type": "self"},
            headers=_auth_header(tok_m1),
        )
        assert r_acc.status_code == 200, r_acc.text
        link_data = r_acc.json()
        link_id = link_data["link_id"]
        assert link_data["status"] == "active" and link_data["consent_type"] == "self"

        links_a = client.get("/pairing/links", headers=_auth_header(tok_a)).json()["links"]
        links_m1 = client.get("/pairing/links", headers=_auth_header(tok_m1)).json()["links"]
        assert any(l["link_id"] == link_id and l["status"] == "active" for l in links_a)
        assert any(l["link_id"] == link_id and l["status"] == "active" for l in links_m1)
        print("TEST 1 PASS: Happy path — code created, previewed, accepted, active link visible to both.")

        # ── TEST 2: Expired code is rejected ──────────────────────────────────
        exp_code = f"{(tag + 11) % 900000 + 100000:06d}"
        admin.table("pairing_codes").insert(
            {
                "code": exp_code,
                "supervisor_id": uids["sup_a"],
                "expires_at": (datetime.now(timezone.utc) - timedelta(minutes=2)).isoformat(),
                "used": False,
            }
        ).execute()
        r_exp_prev = client.post(
            "/pairing/preview", json={"code": exp_code}, headers=_auth_header(tok_m1)
        )
        r_exp_acc = client.post(
            "/pairing/accept",
            json={"code": exp_code, "agreed": True},
            headers=_auth_header(tok_m1),
        )
        assert r_exp_prev.status_code == 400 and r_exp_acc.status_code == 400
        assert r_exp_prev.json()["detail"] == r_exp_acc.json()["detail"]
        print("TEST 2 PASS: Expired code rejected on both /preview and /accept with generic error.")

        # ── TEST 3: Used code cannot be used again (including by Member 2) ────
        r_reuse_m1 = client.post(
            "/pairing/accept",
            json={"code": code1, "agreed": True},
            headers=_auth_header(tok_m1),
        )
        r_reuse_m2 = client.post(
            "/pairing/accept",
            json={"code": code1, "agreed": True},
            headers=_auth_header(tok_m2),
        )
        assert r_reuse_m1.status_code == 400 and r_reuse_m2.status_code == 400
        print("TEST 3 PASS: Used code cannot be reused by Member 1 or Member 2.")

        # ── TEST 5: Unified user model (any user can invite & accept codes) ───
        r_mem_create = client.post("/pairing/code", headers=_auth_header(tok_m1))
        assert r_mem_create.status_code == 200, r_mem_create.text
        code_from_m1 = r_mem_create.json()["code"]
        r_sup_acc = client.post(
            "/pairing/accept",
            json={"code": code_from_m1, "agreed": True},
            headers=_auth_header(tok_a),
        )
        assert r_sup_acc.status_code == 200, r_sup_acc.text
        print("TEST 5 PASS: Unified accounts can both invite (create code) and accept another user's code.")

        # ── TEST 7: Self-linking and duplicate links are rejected ─────────────
        # 7a. Duplicate active link (Sup A creates new code, Member 1 tries to accept)
        r_code2 = client.post("/pairing/code", headers=_auth_header(tok_a))
        assert r_code2.status_code == 200, r_code2.text
        code2 = r_code2.json()["code"]
        r_dup = client.post(
            "/pairing/accept",
            json={"code": code2, "agreed": True},
            headers=_auth_header(tok_m1),
        )
        assert r_dup.status_code == 409, r_dup.text

        # 7b. Self-link blocked at database/RPC layer as well
        self_blocked = False
        try:
            admin.rpc(
                "redeem_pairing_code",
                {"p_code": code2, "p_member_id": uids["sup_a"], "p_consent_type": "self"},
            ).execute()
        except APIError as err:
            if "SELF_LINK_NOT_ALLOWED" in str(err):
                self_blocked = True
        assert self_blocked, "Self-link was not blocked by redeem_pairing_code"
        print("TEST 7 PASS: Duplicate active link rejected (409) and self-link blocked.")

        # ── TEST 6: Before & after revoke event access ────────────────────────
        assert len(sb_b.table("events").select("id").execute().data) == 0
        assert len(sb_a.table("events").select("id").execute().data) == 1

        r_rev = client.post(
            f"/pairing/links/{link_id}/revoke", headers=_auth_header(tok_m1)
        )
        assert r_rev.status_code == 200
        assert r_rev.json()["status"] == "revoked" and r_rev.json()["revoked_at"]

        assert len(sb_a.table("events").select("id").execute().data) == 0
        assert len(sb_b.table("events").select("id").execute().data) == 0
        print("TEST 6 PASS: Supervisor A lost event access immediately after revoke; Supervisor B never had it.")

        # ── TEST 4: Wrong code gives generic error + repeated wrong tries limited
        # Member 2 already recorded 1 failed attempt in Test 3 (used code), so 4 more
        # wrong tries here reach the 5-attempt limit, and the next try gets 429.
        wrong_statuses = []
        wrong_details = set()
        for _ in range(4):
            rw = client.post(
                "/pairing/preview",
                json={"code": "999999"},
                headers=_auth_header(tok_m2),
            )
            wrong_statuses.append(rw.status_code)
            wrong_details.add(rw.json()["detail"])

        r_limited = client.post(
            "/pairing/accept",
            json={"code": "999999", "agreed": True},
            headers=_auth_header(tok_m2),
        )
        assert wrong_statuses == [400, 400, 400, 400], wrong_statuses
        assert wrong_details == {"Invalid or expired pairing code."}, wrong_details
        assert r_limited.status_code == 429, (r_limited.status_code, r_limited.text)
        print("TEST 4 PASS: Wrong codes give generic 400 error; 6th wrong attempt rate-limited with 429.")

        print("\nALL 7 PAIRING & SECURITY TESTS PASSED!")

    finally:
        for uid in uids.values():
            try:
                admin.auth.admin.delete_user(uid)
            except Exception:
                pass
        print("Cleanup complete: temporary test accounts deleted.")


if __name__ == "__main__":
    main()
