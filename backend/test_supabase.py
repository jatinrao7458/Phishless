"""
Part 1 Checkpoint – Verify Supabase connection from backend/.env.
Confirms URL, anon key, and service_role key connect without printing any secret.
"""

from __future__ import annotations
import os
import sys
from pathlib import Path
import requests
from dotenv import load_dotenv

from supabase_client import get_supabase_admin, get_supabase_anon

load_dotenv(Path(__file__).resolve().parent / ".env")


def main() -> None:
    url = os.getenv("SUPABASE_URL", "").strip()
    anon_set = bool(
        os.getenv("SUPABASE_ANON_KEY", "").strip()
        or os.getenv("SUPABASE_PUBLISHABLE_KEY", "").strip()
    )
    service_set = bool(
        os.getenv("SUPABASE_SERVICE_ROLE_KEY", "").strip()
        or os.getenv("SUPABASE_SECRET_KEY", "").strip()
    )

    print("Env check (values hidden):")
    print(f"  SUPABASE_URL              : {'OK' if url else 'MISSING'}")
    print(f"  SUPABASE_ANON_KEY         : {'OK' if anon_set else 'MISSING'}")
    print(f"  SUPABASE_SERVICE_ROLE_KEY : {'OK' if service_set else 'MISSING'}")

    if not (url and anon_set and service_set):
        print("\nAdd the missing variables to backend/.env and run this check again.")
        sys.exit(1)

    # 1. Verify anon key against Supabase Auth settings endpoint
    anon_key = (
        os.getenv("SUPABASE_ANON_KEY", "").strip()
        or os.getenv("SUPABASE_PUBLISHABLE_KEY", "").strip()
    )
    _ = get_supabase_anon()
    resp = requests.get(
        f"{url.rstrip('/')}/auth/v1/settings",
        headers={"apikey": anon_key},
        timeout=10,
    )
    resp.raise_for_status()
    settings = resp.json()
    email_enabled = settings.get("external", {}).get("email", None)
    print(f"Anon key check   : OK (Auth reachable, email provider enabled={email_enabled})")

    # 2. Verify service_role key via admin Auth API
    admin = get_supabase_admin()
    users = admin.auth.admin.list_users(page=1, per_page=1)
    print(f"Service key check: OK (Admin Auth reachable, sample count={len(users)})")
    print("\nSupabase connection verified!")


if __name__ == "__main__":
    main()
