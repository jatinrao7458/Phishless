r"""
Server Health, Auth Guard, Validation & Contract Checks
Works in two modes:
1) CI / Offline mode (zero secrets required, safe for GitHub Actions on every push):
   ..\.venv\Scripts\python.exe test_server_health.py
2) CI + Live Deployed Server mode (verifies Render / local running server too):
   ..\.venv\Scripts\python.exe test_server_health.py --live-url https://phishless.onrender.com
"""

from __future__ import annotations

import argparse
import os
import sys
import time
from unittest.mock import MagicMock, patch

from fastapi.testclient import TestClient
import requests

import api
from auth import CurrentUser, get_current_user
from pipeline.combiner import analyze_message
from pipeline.rules import run_rules
from pipeline.url_checks import run_url_checks


def run_ci_checks() -> None:
    """Deterministic checks verifying FastAPI startup, rules, URLs, auth 401s, and API contracts."""
    # 1. Pipeline Tier 1 & Tier 2 checks (real assertions, purely offline)
    with patch.dict(os.environ, {"SAFE_BROWSING_API_KEY": ""}, clear=False):
        kyc_rules = run_rules(
            "Dear Customer, your KYC has expired. Account will be blocked. Click the link: http://sbi-kyc-update.xyz"
        )
        assert kyc_rules["risk_score"] >= 30, f"Expected high KYC rule risk score, got {kyc_rules}"
        assert kyc_rules["urls"] == ["http://sbi-kyc-update.xyz"]

        otp_rules = run_rules("Your OTP is 452871. Do NOT share this OTP with anyone. Valid for 10 min. -SBI")
        assert otp_rules["risk_score"] == 0, f"Expected 0 risk score for genuine OTP, got {otp_rules}"

        fake_url = run_url_checks(["http://sbi-kyc-update.xyz/verify"])
        assert fake_url["link_risk_score"] >= 70, f"Expected high URL risk score, got {fake_url}"

        clean_url = run_url_checks(["https://onlinesbi.sbi/portal/Login.htm"])
        assert clean_url["link_risk_score"] == 0, f"Expected 0 risk for official SBI URL, got {clean_url}"
    print("[1/5 PASS] Rules and URL heuristic checks.")

    client = TestClient(api.app)

    # 2. /health check
    r_health = client.get("/health")
    assert r_health.status_code == 200, r_health.text
    assert r_health.json() == {"status": "ok"}
    print("[2/5 PASS] Local FastAPI /health returns 200 ok.")

    # 3. Auth guards (missing Authorization header must return 401 on all protected routes)
    protected_calls = [
        ("GET", "/me", None),
        ("POST", "/analyze", {"message": "hello", "kind": "sms"}),
        ("POST", "/pairing/code", {}),
        ("POST", "/pairing/preview", {"code": "123456"}),
        ("POST", "/pairing/accept", {"code": "123456", "agreed": True}),
        ("GET", "/pairing/links", None),
        ("GET", "/events", None),
        ("POST", "/events/00000000-0000-0000-0000-000000000001/mark-safe", {}),
        ("DELETE", "/events/00000000-0000-0000-0000-000000000001", None),
        ("POST", "/devices/register-token", {"fcm_token": "x" * 20, "platform": "android"}),
    ]
    for method, path, body in protected_calls:
        resp = client.request(method, path, json=body)
        assert resp.status_code == 401, f"Expected 401 for {method} {path}, got {resp.status_code}"
    print("[3/5 PASS] All 10 protected endpoints enforce 401 when unauthenticated.")

    # 4. Authenticated /analyze contract + input validation + Option B unified access
    fake_user = CurrentUser(
        id="11111111-1111-1111-1111-111111111111",
        role="supervisor",  # Must work even when profile.role == 'supervisor' under Option B
        name="Test User",
        preferred_language="English",
        email="user@example.com",
    )
    api.app.dependency_overrides[get_current_user] = lambda: fake_user
    try:
        # Empty & oversized message validation
        assert client.post("/analyze", json={"message": "   "}).status_code == 400
        assert client.post("/analyze", json={"message": "a" * 5001}).status_code == 400
        assert client.post("/analyze", json={"message": "hi", "kind": "invalid"}).status_code == 422

        # Mock external Gemini, Safe Browsing & DB writes so CI works without .env secrets
        fake_llm_scam = {
            "verdict": "scam",
            "confidence": 95,
            "scam_type": "fake_kyc",
            "red_flags": ["Fake KYC update link"],
            "explanation_en": "Claims your bank KYC expired and asks you to tap an untrusted link.",
            "explanation_hi": "यह बैंक केवाईसी खत्म होने का झूठा दावा कर संदिग्ध लिंक भेज रहा है।",
            "advice": "Do not click links or share OTP.",
        }
        fake_llm_safe = {
            "verdict": "safe",
            "confidence": 95,
            "scam_type": None,
            "red_flags": [],
            "explanation_en": "Looks like a standard bank OTP alert.",
            "explanation_hi": "यह सामान्य बैंक ओटीपी संदेश लग रहा है।",
            "advice": "Never share your OTP with anyone.",
        }
        mock_sb = MagicMock()
        mock_sb.table.return_value.insert.return_value.execute.return_value.data = [
            {"id": "22222222-2222-2222-2222-222222222222"}
        ]
        mock_sb.table.return_value.select.return_value.eq.return_value.eq.return_value.not_.is_.return_value.in_.return_value.execute.return_value.data = []

        with patch.dict(os.environ, {"SENDER_HASH_SALT": "ci-test-salt-only", "SAFE_BROWSING_API_KEY": ""}, clear=False), \
             patch("events.get_supabase_admin", return_value=mock_sb), \
             patch("api.notify_linked_supervisors", return_value=0):

            with patch("pipeline.combiner.run_llm_analysis", return_value=fake_llm_scam):
                r_scam = client.post(
                    "/analyze",
                    json={
                        "message": "Dear Customer, SBI KYC expired. Update at http://sbi-kyc-update.xyz",
                        "sender": "+919876543210",
                        "kind": "sms",
                    },
                )
            assert r_scam.status_code == 200, r_scam.text
            data = r_scam.json()
            assert data["verdict"] in ("scam", "suspicious")
            assert data["event_saved"] is True
            assert data["event_id"] == "22222222-2222-2222-2222-222222222222"

            # Verify inserted DB payload has NO raw message text, URL, or phone number
            inserted_row = mock_sb.table.return_value.insert.call_args[0][0]
            assert "9876543210" not in str(inserted_row)
            assert "sbi-kyc-update.xyz" not in str(inserted_row)
            assert len(inserted_row["sender_hash"]) == 64

            # Genuine OTP -> safe & not saved
            with patch("pipeline.combiner.run_llm_analysis", return_value=fake_llm_safe):
                r_safe = client.post(
                    "/analyze",
                    json={
                        "message": "Your OTP is 482910. Do NOT share this OTP with anyone. -HDFC Bank",
                        "sender": "HDFCBK",
                        "kind": "sms",
                    },
                )
            assert r_safe.status_code == 200, r_safe.text
            assert r_safe.json()["verdict"] == "safe"
            assert r_safe.json()["event_saved"] is False
        print("[4/5 PASS] Validation, /analyze contract, privacy rules & Option B unified access.")

        # 5. Combiner clean fast-path check
        res_direct = analyze_message("Your OTP is 112233. Do NOT share this OTP with anyone.", skip_clean_llm=True)
        assert res_direct["verdict"] == "safe"
        assert res_direct["llm_skipped"] is True
        print("[5/5 PASS] Combiner safe fast-path check.")
    finally:
        api.app.dependency_overrides.clear()


def run_live_check(base_url: str, timeout_budget_sec: int = 60) -> None:
    """Verify a live deployed backend server (handles Render Free cold starts gracefully)."""
    url = base_url.strip().rstrip("/")
    deadline = time.monotonic() + timeout_budget_sec
    last_err: str | None = None
    attempt = 0

    while time.monotonic() < deadline:
        attempt += 1
        try:
            start = time.perf_counter()
            r = requests.get(f"{url}/health", timeout=20)
            elapsed_ms = round((time.perf_counter() - start) * 1000, 1)
            if r.status_code == 200 and r.json().get("status") == "ok":
                print(f"[LIVE 1/2 PASS] {url}/health -> 200 ok ({elapsed_ms} ms, attempt {attempt})")
                break
            last_err = f"HTTP {r.status_code}: {r.text[:120]}"
        except Exception as exc:
            last_err = f"{type(exc).__name__}: {exc}"
        time.sleep(3)
    else:
        raise AssertionError(f"Live /health check failed for {url} within {timeout_budget_sec}s: {last_err}")

    # Verify live server enforces 401 on protected endpoints (read-only, zero DB writes)
    for method, path in [("GET", "/me"), ("POST", "/analyze"), ("POST", "/pairing/code"), ("GET", "/events")]:
        resp = requests.request(method, f"{url}{path}", json={}, timeout=15)
        assert resp.status_code == 401, f"Live {method} {path} expected 401, got {resp.status_code}"
    print(f"[LIVE 2/2 PASS] {url} protected routes enforce 401 cleanly.")


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify PhishLess backend health and API contracts.")
    parser.add_argument(
        "--live-url",
        default="",
        help="Optional live server base URL (e.g. https://phishless.onrender.com)",
    )
    args = parser.parse_args()

    run_ci_checks()
    if args.live_url.strip():
        run_live_check(args.live_url)

    print("\nALL SERVER CHECKS PASSED!")
    return 0


if __name__ == "__main__":
    sys.exit(main())
