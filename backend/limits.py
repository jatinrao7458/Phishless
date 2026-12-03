"""
Rate Limits & Daily AI Cost Guard for /analyze (Stage 2, Step 4 – Part 4)
Change all limits in this one file (or override via backend/.env).
"""

from __future__ import annotations
from collections import defaultdict, deque
from datetime import date, datetime, timezone
import os
from pathlib import Path
import threading
import time

from dotenv import load_dotenv
from fastapi import HTTPException

load_dotenv(Path(__file__).resolve().parent / ".env")


def _env_int(name: str, default: int) -> int:
    raw = os.getenv(name, "").strip()
    if not raw:
        return default
    try:
        val = int(raw)
        return val if val > 0 else default
    except ValueError:
        return default


# ── All /analyze limits in one place ─────────────────────────────────────────
ANALYZE_PER_MINUTE_PER_USER = _env_int("ANALYZE_PER_MINUTE_PER_USER", 10)
ANALYZE_PER_DAY_PER_USER = _env_int("ANALYZE_PER_DAY_PER_USER", 100)
ANALYZE_GLOBAL_DAILY_CAP = _env_int("ANALYZE_GLOBAL_DAILY_CAP", 500)
_MINUTE_WINDOW_SECONDS = 60

_lock = threading.Lock()
_minute_timestamps: dict[str, deque[float]] = defaultdict(deque)
_current_utc_day: date = datetime.now(timezone.utc).date()
_user_daily_counts: dict[str, int] = defaultdict(int)
_global_daily_count: int = 0


def _rollover_day_if_needed() -> None:
    global _current_utc_day, _global_daily_count
    today = datetime.now(timezone.utc).date()
    if today != _current_utc_day:
        _current_utc_day = today
        _user_daily_counts.clear()
        _global_daily_count = 0


def reset_limits_for_tests() -> None:
    """Reset in-memory counters (used by automated test scripts)."""
    global _global_daily_count
    with _lock:
        _minute_timestamps.clear()
        _user_daily_counts.clear()
        _global_daily_count = 0


def enforce_analyze_limits(user_id: str) -> None:
    """
    Check global daily cost guard + per-user minute/day limits and record one request.
    Raises polite HTTP 429 or 503 with zero internal details if any limit is exceeded.
    """
    global _global_daily_count
    now_mono = time.monotonic()

    with _lock:
        _rollover_day_if_needed()

        # 1. Global daily AI cost guard
        if _global_daily_count >= ANALYZE_GLOBAL_DAILY_CAP:
            raise HTTPException(
                status_code=503,
                detail="Daily analysis capacity reached. Please try again later.",
            )

        # 2. Per-user daily limit
        if _user_daily_counts[user_id] >= ANALYZE_PER_DAY_PER_USER:
            raise HTTPException(
                status_code=429,
                detail="You have reached your daily limit for message checks. Please try again tomorrow.",
            )

        # 3. Per-user per-minute sliding window
        q = _minute_timestamps[user_id]
        cutoff = now_mono - _MINUTE_WINDOW_SECONDS
        while q and q[0] <= cutoff:
            q.popleft()

        if len(q) >= ANALYZE_PER_MINUTE_PER_USER:
            retry_after = max(1, int(_MINUTE_WINDOW_SECONDS - (now_mono - q[0])) + 1)
            raise HTTPException(
                status_code=429,
                detail="Too many requests right now. Please wait a minute and try again.",
                headers={"Retry-After": str(retry_after)},
            )

        # Record accepted request
        q.append(now_mono)
        _user_daily_counts[user_id] += 1
        _global_daily_count += 1
