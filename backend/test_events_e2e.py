"""
Stage 2, Step 4 – End-to-End Events & Privacy Flow Test
Verifies /analyze event logging, GET /events consent isolation, immediate revoke,
and DELETE /events/{event_id} ownership checks.
"""

from __future__ import annotations
import time
from fastapi.testclient import TestClient

from api import app
from supabase_client import get_supabase_admin, get_supabase_anon


def _hdr(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}


def _create_user(admin, email: str, password: str, name: str, role: str) -> str:
    return admin.auth.admin.create_user(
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
    ).user.id


def _token(email: str, password: str) -> str:
    return (
        get_supabase_anon()
        .auth.sign_in_with_password({"email": email, "password": password})
        .session.access_token
    )


def main() -> None:
    admin = get_supabase_admin()
    tag = int(time.time())
    pw = f"EvE2E#{tag}"

    accounts = {
        "sup_a": (f"ev_sa_{tag}@example.com", "Supervisor A", "supervisor"),
        "sup_b": (f"ev_sb_{tag}@example.com", "Supervisor B", "supervisor"),
        "mem_1": (f"ev_m1_{tag}@example.com", "Member 1", "member"),
        "mem_2": (f"ev_m2_{tag}@example.com", "Member 2", "member"),
    }
    uids: dict[str, str] = {}

    try:
        for k, (email, name, role) in accounts.items():
            uids[k] = _create_user(admin, email, pw, name, role)

        tok_a = _token(accounts["sup_a"][0], pw)
        tok_b = _token(accounts["sup_b"][0], pw)
        tok_m1 = _token(accounts["mem_1"][0], pw)
        tok_m2 = _token(accounts["mem_2"][0], pw)

        c = TestClient(app)

        # Unauthenticated blocked
        assert c.get("/events").status_code == 401
        assert c.delete(f"/events/{uids['mem_1']}").status_code == 401

        # Pair Supervisor A <-> Member 1
        code = c.post("/pairing/code", headers=_hdr(tok_a)).json()["code"]
        link_id = c.post(
            "/pairing/accept",
            json={"code": code, "agreed": True, "consent_type": "self"},
            headers=_hdr(tok_m1),
        ).json()["link_id"]

        # Member 1 analyzes a scam SMS -> saved
        r_scam = c.post(
            "/analyze",
            json={
                "message": "Dear Customer, your SBI KYC has expired. Update at http://sbi-kyc-update.xyz",
                "sender": "+9198XXXXXX10",
                "kind": "sms",
            },
            headers=_hdr(tok_m1),
        )
        assert r_scam.status_code == 200 and r_scam.json()["event_saved"] is True
        event_id = r_scam.json()["event_id"]

        # Member 1 analyzes a safe OTP -> NOT saved
        r_safe = c.post(
            "/analyze",
            json={
                "message": "Your OTP is 482910. Do NOT share this OTP with anyone. -HDFC Bank",
                "sender": "HDFCBK",
                "kind": "sms",
            },
            headers=_hdr(tok_m1),
        )
        assert r_safe.status_code == 200 and r_safe.json()["event_saved"] is False

        # Member 1 sees only the 1 warning event (no raw message text stored)
        m1_events = c.get("/events", headers=_hdr(tok_m1)).json()["events"]
        assert len(m1_events) == 1 and m1_events[0]["id"] == event_id
        assert "message" not in m1_events[0] and "98XXXXXX10" not in (m1_events[0]["sender_hash"] or "")

        # Member 2 sees 0 events and cannot query Member 1's ID
        assert len(c.get("/events", headers=_hdr(tok_m2)).json()["events"]) == 0
        assert c.get(f"/events?member_id={uids['mem_1']}", headers=_hdr(tok_m2)).status_code == 403

        # Supervisor A sees Member 1's event while active; Supervisor B sees 0 / 403
        a_events = c.get("/events", headers=_hdr(tok_a)).json()["events"]
        assert len(a_events) == 1 and a_events[0]["member_name"] == "Member 1"
        assert len(c.get("/events", headers=_hdr(tok_b)).json()["events"]) == 0
        assert c.get(f"/events?member_id={uids['mem_1']}", headers=_hdr(tok_b)).status_code == 403

        # Revoke link -> Supervisor A loses access immediately
        assert c.post(f"/pairing/links/{link_id}/revoke", headers=_hdr(tok_m1)).status_code == 200
        assert len(c.get("/events", headers=_hdr(tok_a)).json()["events"]) == 0
        assert c.get(f"/events?member_id={uids['mem_1']}", headers=_hdr(tok_a)).status_code == 403

        # Delete isolation: Supervisor A and Member 2 get 403; Member 1 succeeds (200)
        assert c.delete(f"/events/{event_id}", headers=_hdr(tok_a)).status_code == 403
        assert c.delete(f"/events/{event_id}", headers=_hdr(tok_m2)).status_code == 403
        r_del = c.delete(f"/events/{event_id}", headers=_hdr(tok_m1))
        assert r_del.status_code == 200 and r_del.json()["deleted"] is True
        assert len(c.get("/events", headers=_hdr(tok_m1)).json()["events"]) == 0

        print("ALL STEP 4.3 EVENTS & PRIVACY E2E TESTS PASSED!")
    finally:
        for uid in uids.values():
            try:
                admin.auth.admin.delete_user(uid)
            except Exception:
                pass
        print("Cleanup complete: temporary test accounts deleted.")


if __name__ == "__main__":
    main()
