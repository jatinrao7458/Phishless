"""
Part 4 – Prove Row Level Security (RLS) Works
Creates 4 temporary test accounts (Supervisor A, Supervisor B, Member 1, Member 2),
verifies every isolation rule using app-level (anon + JWT) logins, and cleans up.
Stores NO raw message text or transcripts.
"""

from __future__ import annotations
import hashlib
import time
from postgrest.exceptions import APIError
from supabase_client import get_supabase_admin, get_supabase_anon


def _fake_hash(label: str) -> str:
    return hashlib.sha256(label.encode("utf-8")).hexdigest()[:16]


def _create_user(admin, email: str, password: str, name: str, role: str) -> str:
    res = admin.auth.admin.create_user(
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
    return res.user.id


def _login_as(email: str, password: str):
    """Return an app-level Supabase client authenticated as this user (obeys RLS)."""
    client = get_supabase_anon()
    client.auth.sign_in_with_password({"email": email, "password": password})
    return client


def main() -> None:
    admin = get_supabase_admin()
    tag = int(time.time())
    pw = f"PhislessTest#{tag}"

    accounts = {
        "sup_a": (f"sup_a_{tag}@example.com", "Supervisor A", "supervisor"),
        "sup_b": (f"sup_b_{tag}@example.com", "Supervisor B", "supervisor"),
        "mem_1": (f"mem_1_{tag}@example.com", "Member One", "member"),
        "mem_2": (f"mem_2_{tag}@example.com", "Member Two", "member"),
    }
    user_ids: dict[str, str] = {}

    try:
        print("Setup: creating 4 test accounts...")
        for key, (email, name, role) in accounts.items():
            user_ids[key] = _create_user(admin, email, pw, name, role)

        # Verify auto-profile trigger created all 4 profiles
        for key, uid in user_ids.items():
            _, expected_name, expected_role = accounts[key]
            prof = admin.table("profiles").select("*").eq("id", uid).single().execute().data
            assert prof["role"] == expected_role and prof["name"] == expected_name, prof
        print("  Trigger check OK: all 4 profiles auto-created with correct roles.")

        # Backend creates active family link ONLY between Supervisor A and Member 1
        link_row = (
            admin.table("family_links")
            .insert(
                {
                    "supervisor_id": user_ids["sup_a"],
                    "member_id": user_ids["mem_1"],
                    "status": "active",
                    "consent_type": "self",
                }
            )
            .execute()
            .data[0]
        )
        link_id = link_row["id"]

        # Backend inserts a pairing code (should stay hidden from all app logins)
        admin.table("pairing_codes").insert(
            {
                "code": f"{tag % 900000 + 100000:06d}",
                "supervisor_id": user_ids["sup_a"],
            }
        ).execute()

        # Backend inserts one event for Member 1 and one event for Member 2 (no raw text)
        ev1 = (
            admin.table("events")
            .insert(
                {
                    "member_id": user_ids["mem_1"],
                    "kind": "sms",
                    "sender_hash": _fake_hash("sender_1"),
                    "verdict": "scam",
                    "confidence": 95,
                    "scam_type": "Fake KYC",
                    "red_flags": ["Fake KYC update demand"],
                    "explanation_en": "Pretends to be your bank to steal details.",
                    "explanation_hi": "बैंक होने का नाटक करके जानकारी चुराने की कोशिश।",
                }
            )
            .execute()
            .data[0]
        )
        ev2 = (
            admin.table("events")
            .insert(
                {
                    "member_id": user_ids["mem_2"],
                    "kind": "sms",
                    "sender_hash": _fake_hash("sender_2"),
                    "verdict": "suspicious",
                    "confidence": 70,
                    "scam_type": "Prize bait",
                    "red_flags": ["Lottery claim"],
                    "explanation_en": "Unsolicited prize message.",
                    "explanation_hi": "अनचाहा इनाम संदेश।",
                }
            )
            .execute()
            .data[0]
        )

        # Sign in via app-level (anon + JWT) clients
        sup_a = _login_as(accounts["sup_a"][0], pw)
        sup_b = _login_as(accounts["sup_b"][0], pw)
        mem_1 = _login_as(accounts["mem_1"][0], pw)
        mem_2 = _login_as(accounts["mem_2"][0], pw)

        # ── TEST 1: Supervisor B cannot see Member 1's events ──────────────────
        b_events = sup_b.table("events").select("*").execute().data
        assert len(b_events) == 0, f"Expected 0 events for Supervisor B, got {len(b_events)}"
        print("TEST 1 PASS: Supervisor B sees 0 events (cannot view Member 1).")

        # ── TEST 2: Supervisor A sees Member 1 ONLY while link is active ───────
        a_active = sup_a.table("events").select("*").execute().data
        a_ids = {row["id"] for row in a_active}
        assert a_ids == {ev1["id"]}, f"Expected only Member 1's event, got {a_ids}"
        print("TEST 2a PASS: Supervisor A sees Member 1's event while link is active.")

        # Member 1 revokes the link directly from their app login
        revoked = (
            mem_1.table("family_links")
            .update({"status": "revoked"})
            .eq("id", link_id)
            .execute()
            .data
        )
        assert len(revoked) == 1 and revoked[0]["status"] == "revoked", revoked

        a_after_revoke = sup_a.table("events").select("*").execute().data
        assert len(a_after_revoke) == 0, f"Expected 0 events after revoke, got {len(a_after_revoke)}"
        print("TEST 2b PASS: Supervisor A immediately loses access after Member 1 revokes link.")

        # ── TEST 3: A member cannot see another member's events ────────────────
        m1_events = mem_1.table("events").select("*").execute().data
        m2_events = mem_2.table("events").select("*").execute().data
        assert {r["id"] for r in m1_events} == {ev1["id"]}, m1_events
        assert {r["id"] for r in m2_events} == {ev2["id"]}, m2_events
        print("TEST 3 PASS: Member 1 and Member 2 each see ONLY their own events.")

        # ── TEST 4: App-level login cannot insert an event directly ────────────
        for label, client, target_member in [
            ("Member 1", mem_1, user_ids["mem_1"]),
            ("Supervisor A", sup_a, user_ids["mem_1"]),
        ]:
            blocked = False
            try:
                client.table("events").insert(
                    {
                        "member_id": target_member,
                        "kind": "sms",
                        "sender_hash": _fake_hash("spoof"),
                        "verdict": "safe",
                        "confidence": 99,
                        "explanation_en": "Spoofed",
                        "explanation_hi": "नकली",
                    }
                ).execute()
            except APIError as err:
                blocked = True
                assert "row-level security" in str(err).lower() or err.code == "42501", str(err)
            assert blocked, f"{label} was able to insert an event directly!"
        print("TEST 4 PASS: App-level logins (Member & Supervisor) are blocked from inserting events.")

        # Extra check: pairing_codes hidden from app logins, and Member 1 can delete own event
        assert len(sup_a.table("pairing_codes").select("*").execute().data) == 0
        mem_1.table("events").delete().eq("id", ev1["id"]).execute()
        assert len(mem_1.table("events").select("*").execute().data) == 0
        print("EXTRA PASS : pairing_codes hidden from apps, and Member 1 can delete own event.")

        print("\nALL RLS SECURITY TESTS PASSED!")

    finally:
        # Clean up temporary test users (cascades to profiles, family_links, events, pairing_codes)
        for uid in user_ids.values():
            try:
                admin.auth.admin.delete_user(uid)
            except Exception:
                pass
        print("Cleanup complete: temporary test accounts deleted.")


if __name__ == "__main__":
    main()
