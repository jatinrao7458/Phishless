r"""
Stage 2, Step 4 – Repeatable Security, Privacy & Limits Test Checklist
Run any time with: ..\.venv\Scripts\python.exe test_step4_checklist.py

Covers:
1. Auth errors (401)
2. Role errors (403)
3. Event saved without message text, raw phone number, or URLs (plus safe=not saved)
4. Guardian access rules, filters, paging, and mark-safe audit fields
5. Immediate revoke effect
6. Per-user rate limit (429), daily cost guard (503), and input validation (400)
7. Failure fallback when saving an event fails (verdict still returned)
"""

from __future__ import annotations
import time
from unittest.mock import patch

from fastapi.testclient import TestClient

import limits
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
    pw = f"Chk4#{tag}"

    accounts = {
        "sup_a": (f"chk_sa_{tag}@example.com", "Supervisor A", "supervisor"),
        "sup_b": (f"chk_sb_{tag}@example.com", "Supervisor B", "supervisor"),
        "mem_1": (f"chk_m1_{tag}@example.com", "Member 1", "member"),
        "mem_2": (f"chk_m2_{tag}@example.com", "Member 2", "member"),
    }
    uids: dict[str, str] = {}

    try:
        limits.reset_limits_for_tests()
        for k, (email, name, role) in accounts.items():
            uids[k] = _create_user(admin, email, pw, name, role)

        tok_a = _token(accounts["sup_a"][0], pw)
        tok_b = _token(accounts["sup_b"][0], pw)
        tok_m1 = _token(accounts["mem_1"][0], pw)
        tok_m2 = _token(accounts["mem_2"][0], pw)

        c = TestClient(app)

        # Pair Supervisor A <-> Member 1
        code = c.post("/pairing/code", headers=_hdr(tok_a)).json()["code"]
        link_id = c.post(
            "/pairing/accept",
            json={"code": code, "agreed": True, "consent_type": "self"},
            headers=_hdr(tok_m1),
        ).json()["link_id"]

        # ── 1. Auth errors (401) ─────────────────────────────────────────────
        assert c.post("/analyze", json={"message": "hello"}).status_code == 401
        assert c.post("/analyze", json={"message": "hello"}, headers=_hdr("bad_tok")).status_code == 401
        assert c.get("/events").status_code == 401
        assert c.post(f"/events/{uids['mem_1']}/mark-safe").status_code == 401
        assert c.delete(f"/events/{uids['mem_1']}").status_code == 401
        print("[1/7 PASS] Auth errors: missing and invalid tokens return 401.")

        # ── 2. Role errors (403) ─────────────────────────────────────────────
        assert c.post("/analyze", json={"message": "hello"}, headers=_hdr(tok_a)).status_code == 403
        assert c.post(f"/events/{uids['mem_1']}/mark-safe", headers=_hdr(tok_m1)).status_code == 403
        assert c.delete(f"/events/{uids['mem_1']}", headers=_hdr(tok_a)).status_code == 403
        print("[2/7 PASS] Role errors: supervisor blocked from /analyze & delete; member blocked from mark-safe (403).")

        # ── 3. Event saved without message text, raw phone, or URL ───────────
        scam_msg = "Dear Customer, your SBI KYC has expired. Update at http://sbi-kyc-update.xyz/user?ref=secret"
        r_scam = c.post(
            "/analyze",
            json={"message": scam_msg, "sender": "+9198XXXXXX10", "kind": "sms"},
            headers=_hdr(tok_m1),
        )
        assert r_scam.status_code == 200, r_scam.text
        d_scam = r_scam.json()
        assert d_scam["verdict"] in ("scam", "suspicious") and d_scam["event_saved"] is True
        ev_id = d_scam["event_id"]

        row = admin.table("events").select("*").eq("id", ev_id).single().execute().data
        row_dump = str(row)
        assert scam_msg not in row_dump
        assert "Dear Customer" not in row_dump
        assert "ref=secret" not in row_dump
        assert "98XXXXXX10" not in row_dump
        assert "http://" not in row_dump
        assert row["sender_hash"] and len(row["sender_hash"]) == 64

        r_safe = c.post(
            "/analyze",
            json={"message": "Your OTP is 482910. Do NOT share this OTP with anyone. -HDFC Bank", "sender": "HDFCBK"},
            headers=_hdr(tok_m1),
        )
        assert r_safe.status_code == 200 and r_safe.json()["verdict"] == "safe" and r_safe.json()["event_saved"] is False
        print("[3/7 PASS] Event privacy: scam saved with hashed sender & no raw text/phone/URL; safe leaves no trace.")

        # ── 4. Guardian access rules, filters, paging & mark-safe ────────────
        assert len(c.get("/events", headers=_hdr(tok_b)).json()["events"]) == 0
        assert c.get(f"/events?member_id={uids['mem_1']}", headers=_hdr(tok_b)).status_code == 403
        assert c.post(f"/events/{ev_id}/mark-safe", headers=_hdr(tok_b)).status_code == 403
        assert len(c.get("/events", headers=_hdr(tok_m2)).json()["events"]) == 0
        assert c.delete(f"/events/{ev_id}", headers=_hdr(tok_m2)).status_code == 403

        a_events = c.get(f"/events?member_id={uids['mem_1']}&limit=10&offset=0", headers=_hdr(tok_a)).json()["events"]
        assert len(a_events) == 1 and a_events[0]["id"] == ev_id

        ms = c.post(
            f"/events/{ev_id}/mark-safe",
            json={"note": "Verified false alarm"},
            headers=_hdr(tok_a),
        )
        assert ms.status_code == 200
        upd = ms.json()["event"]
        assert upd["verdict"] == "safe" and upd["original_verdict"] in ("scam", "suspicious")
        assert upd["reviewed_by"] == uids["sup_a"] and upd["reviewed_at"]
        print("[4/7 PASS] Guardian rules: Sup A reads & marks safe (recorded); Sup B & Mem 2 blocked (403/0).")

        # ── 5. Immediate revoke effect ───────────────────────────────────────
        assert c.post(f"/pairing/links/{link_id}/revoke", headers=_hdr(tok_m1)).status_code == 200
        assert len(c.get("/events", headers=_hdr(tok_a)).json()["events"]) == 0
        assert c.get(f"/events?member_id={uids['mem_1']}", headers=_hdr(tok_a)).status_code == 403
        assert c.post(f"/events/{ev_id}/mark-safe", headers=_hdr(tok_a)).status_code == 403
        print("[5/7 PASS] Revoke effect: Supervisor A loses all event access immediately.")

        # ── 6. Rate limits, daily cost guard, and input validation ───────────
        assert c.post("/analyze", json={"message": "   "}, headers=_hdr(tok_m2)).status_code == 400
        assert c.post("/analyze", json={"message": "a" * 5001}, headers=_hdr(tok_m2)).status_code == 400

        fake_ok = {
            "verdict": "safe", "confidence": 99, "scam_type": None, "red_flags": [],
            "explanation_en": "ok", "explanation_hi": "ok", "advice": "ok",
            "tier1_score": 0, "tier2_score": 0, "safe_browsing_hit": False,
            "safety_net_triggered": False, "llm_skipped": False, "elapsed_seconds": 0.01,
        }
        limits.reset_limits_for_tests()
        with patch("api.analyze_message", return_value=fake_ok):
            burst = [c.post("/analyze", json={"message": "hi"}, headers=_hdr(tok_m2)).status_code for _ in range(11)]
            assert burst == [200] * 10 + [429], burst

            limits.reset_limits_for_tests()
            with patch.object(limits, "ANALYZE_GLOBAL_DAILY_CAP", 1):
                assert c.post("/analyze", json={"message": "hi"}, headers=_hdr(tok_m2)).status_code == 200
                r_cap = c.post("/analyze", json={"message": "hi"}, headers=_hdr(tok_m2))
                assert r_cap.status_code == 503
        print("[6/7 PASS] Limits: empty/long=400, 11th request/min=429, global daily cap=503.")

        # ── 7. Failure fallback when saving an event fails ───────────────────
        limits.reset_limits_for_tests()
        fake_scam = {
            "verdict": "scam", "confidence": 95, "scam_type": "Fake KYC",
            "red_flags": ["KYC threat"], "explanation_en": "Scam.", "explanation_hi": "धोखाधड़ी।",
            "advice": "Do not click.", "tier1_score": 30, "tier2_score": 40,
            "safe_browsing_hit": False, "safety_net_triggered": False,
            "llm_skipped": False, "elapsed_seconds": 0.02,
        }
        with patch("api.analyze_message", return_value=fake_scam):
            with patch("events.get_supabase_admin", side_effect=RuntimeError("db unreachable")):
                r_fb = c.post("/analyze", json={"message": "Update KYC now"}, headers=_hdr(tok_m2))
                assert r_fb.status_code == 200 and r_fb.json()["verdict"] == "scam" and r_fb.json()["event_saved"] is False
        print("[7/7 PASS] DB save failure fallback: member still receives HTTP 200 scam verdict.")

        # Member 1 deletes own event
        assert c.delete(f"/events/{ev_id}", headers=_hdr(tok_m1)).status_code == 200

        print("\nALL 7 STAGE 2 STEP 4 CHECKLIST TESTS PASSED!")
    finally:
        limits.reset_limits_for_tests()
        for uid in uids.values():
            try:
                admin.auth.admin.delete_user(uid)
            except Exception:
                pass
        print("Cleanup complete: temporary test accounts deleted.")


if __name__ == "__main__":
    main()
