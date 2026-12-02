"""
Supabase Client Helper
Reads Supabase URL and keys strictly from backend/.env.
Never hardcode or print keys.
"""

from __future__ import annotations
import os
from pathlib import Path
from dotenv import load_dotenv
from supabase import Client, create_client

load_dotenv(Path(__file__).resolve().parent / ".env")


def _get_url() -> str:
    url = os.getenv("SUPABASE_URL", "").strip()
    if not url:
        raise EnvironmentError("SUPABASE_URL is not set in backend/.env")
    return url


def _get_anon_key() -> str:
    # Supports both classic 'anon' and newer 'publishable' key names
    key = (
        os.getenv("SUPABASE_ANON_KEY", "").strip()
        or os.getenv("SUPABASE_PUBLISHABLE_KEY", "").strip()
    )
    if not key:
        raise EnvironmentError("SUPABASE_ANON_KEY is not set in backend/.env")
    return key


def _get_service_key() -> str:
    # Supports both classic 'service_role' and newer 'secret' key names
    key = (
        os.getenv("SUPABASE_SERVICE_ROLE_KEY", "").strip()
        or os.getenv("SUPABASE_SECRET_KEY", "").strip()
    )
    if not key:
        raise EnvironmentError("SUPABASE_SERVICE_ROLE_KEY is not set in backend/.env")
    return key


def get_supabase_admin() -> Client:
    """
    Backend-only Supabase client using the service_role / secret key.
    Bypasses Row Level Security — NEVER expose this key to Android, web, or Git.
    """
    return create_client(_get_url(), _get_service_key())


def get_supabase_anon() -> Client:
    """
    App-level Supabase client using the anon / publishable key.
    Obeys Row Level Security rules just like the Android app or web dashboard.
    """
    return create_client(_get_url(), _get_anon_key())
