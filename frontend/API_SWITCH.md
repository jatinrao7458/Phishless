# Switching Phishless Frontend from Mock Data to the Real Backend API

All page data flows through [lib/data/index.ts](./lib/data/index.ts) and auth flows through [lib/auth/index.ts](./lib/auth/index.ts). Pages and UI components never call `fetch` or Supabase directly.

---

## 1. Endpoint Mapping per `lib/data/` Function

> Every confirmed endpoint below was verified directly in `backend/api.py`, `backend/pairing.py`, and `backend/events.py`. Endpoints without a matching route in the backend are marked **`to verify`**.

| `lib/data/` Function | Confirmed Backend Endpoint | Request Shape (Headers / Query / Body) | Response Shape (Backend) & Notes |
| :--- | :--- | :--- | :--- |
| `createPairingCode(supervisorId, supervisorName)` | `POST /pairing/code` | `Authorization: Bearer <access_token>` (supervisor role). Empty body. | `{ code: string, expires_at: string, expires_in_minutes: number }` |
| `previewPairingCode(rawCode)` | `POST /pairing/preview` | `Authorization: Bearer <access_token>` (member role). Body: `{ code: string }` | `{ supervisor_name: string, consent: string }` (or HTTP 400 generic error / 429 rate-limit) |
| `acceptPairingCode({ code, ... })` | `POST /pairing/accept` | `Authorization: Bearer <access_token>` (member role). Body: `{ code: string, agreed: true, consent_type: "self" \| "guardian" }` | `{ link_id, supervisor_id, supervisor_name, member_id, status, consent_type, consent_at }` |
| `listLinks(userId, role)` & `getLinks(supervisorId)` | `GET /pairing/links` | `Authorization: Bearer <access_token>` (either role). | `{ links: [{ link_id, my_role_in_link, other_user_id, other_user_name, supervisor_id, member_id, status, consent_type, consent_at, revoked_at, created_at }] }` |
| `revokeLink(linkId)` & `revokeFamilyLink(linkId)` | `POST /pairing/links/{link_id}/revoke` | `Authorization: Bearer <access_token>` (owner supervisor or member). Empty body. | `{ link_id: string, status: "revoked", revoked_at: string }` |
| `getMembers(supervisorId)` | Derived from `GET /pairing/links` | Same as `listLinks` (filter `status === "active"`). No separate `/members` endpoint in backend. | Map `other_user_id` & `other_user_name` to `Profile[]`. |
| `getFlaggedEvents(supervisorId)` | `GET /events` | `Authorization: Bearer <access_token>`. Optional query: `?member_id=&verdict=&limit=20&offset=0`. | `{ events: [...], count, limit, offset }`. **Note:** backend `confidence` is `0..100` integer (mock uses `0..1`), and `sender_hash` is full SHA-256 hex (UI should format short label like `#A3F9`). Filter client-side or via query to `suspicious` & `scam` only. |
| `getMemberDashboardData(memberId)` | `GET /pairing/links` + `GET /events` | `Authorization: Bearer <access_token>` (member role). | Combine active link from `/pairing/links` with member's `events` from `GET /events`. |
| `markEventAsSafe(eventId)` | `POST /events/{event_id}/mark-safe` | `Authorization: Bearer <access_token>` (supervisor role). Optional body: `{ note?: string }` | `{ event: { id, verdict: "safe", original_verdict, reviewed_by, reviewed_at, review_note, ... } }` |
| `deleteMemberEvent(eventId)` | `DELETE /events/{event_id}` | `Authorization: Bearer <access_token>` (member role). | `{ deleted: true, event_id: string }` |
| `getCallSummaries` / `getCallsPageData` | `GET /events` (for calls) + **`to verify`** (code-word status) | Calls: `GET /events` filtered by `kind === "call"`. Code-word status: **`to verify`** (no backend endpoint yet). | **Note:** `backend/events.py` does not currently store `duration_seconds` or `advice_en`/`advice_hi` per event (`to verify`). |
| `getWarnedWebsitesForUser` | `GET /events` | `Authorization: Bearer <access_token>` | Filter returned events where `kind === "screen"`. |
| `checkLink(rawUrl)` | **`to verify`** | `backend/api.py` has `POST /analyze` (`member` role only, body `{ message, sender?, kind }`, which also saves warning events), not a read-only URL checker for guardians or guests. | **`to verify`**: Confirm whether backend will add a dedicated `POST /check-link` (or `POST /urls/check`) endpoint that does not persist events. |
| `getScamTypes()` | **`to verify`** | No endpoint in `backend/api.py`. | **`to verify`**: Confirm whether educational scam types stay static frontend data or move to `GET /scam-types`. |
| `getScamNews()` | **`to verify`** | No endpoint in `backend/api.py`. | **`to verify`**: Confirm verified advisory/news feed endpoint before replacing illustrative items. |
| `getTrendingWebsites()` | **`to verify`** | No endpoint in `backend/api.py`. | **`to verify`**: Confirm backend endpoint for anonymized trending defanged domains. |

### Auth Note (`lib/auth/`)
- `backend/api.py` also exposes `GET /me` (`Authorization: Bearer <Supabase_JWT>`), returning `{ id, email, name, role, preferred_language, created_at }`.
- `lib/auth/supabaseProvider.ts` currently reads `profiles` via Supabase JS client; once switched to live backend API calls, pass `session.access_token` as `Authorization: Bearer <token>` to `NEXT_PUBLIC_API_URL` endpoints.

---

## 2. Steps to Flip `NEXT_PUBLIC_USE_MOCK` to `false`

1. **Ensure Supabase & Backend are running**:
   - Start the FastAPI backend (default `http://localhost:8000`) with `ALLOWED_ORIGINS` in `backend/.env` allowing your frontend origin (`http://localhost:3000`).
   - Verify `GET http://localhost:8000/health` returns `{"status":"ok"}`.
2. **Create `frontend/.env.local`** (never commit this file — it is ignored by `frontend/.gitignore`):
   ```env
   NEXT_PUBLIC_API_URL=http://localhost:8000
   NEXT_PUBLIC_SUPABASE_URL=https://YOUR_PROJECT_ID.supabase.co
   NEXT_PUBLIC_SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
   NEXT_PUBLIC_USE_MOCK=false
   ```
   - **Never** add `SUPABASE_SERVICE_ROLE_KEY` or any secret key to `frontend/`.
3. **Wire live HTTP calls inside `lib/data/index.ts`**:
   - Guard each function with `if (process.env.NEXT_PUBLIC_USE_MOCK === "false")` to `fetch(`${process.env.NEXT_PUBLIC_API_URL}...`)` with the Supabase session `access_token` in `Authorization: Bearer ...`.
   - Normalize backend `confidence` (`0..100` → `0..1` if needed by UI), format `sender_hash` to short display labels (`#${hash.slice(0, 4).toUpperCase()}`), and map `GET /pairing/links` response keys (`link_id`, `other_user_name`) to `EnrichedFamilyLink`.
4. **Confirm `"to verify"` endpoints**:
   - Decide with the backend whether `checkLink`, `getScamTypes`, `getScamNews`, `getTrendingWebsites`, and family code-word status will get backend routes or remain static/client-side.
5. **Restart the Next.js server**:
   ```powershell
   cd frontend
   npm.cmd run dev
   ```
   - Test Sign up / Sign in on `/login`, role redirects via `RoleGuard`, `/family` pairing, `/dashboard/guardian`, `/dashboard/member`, `/calls`, and `/websites`.
