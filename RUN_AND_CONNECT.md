# How to Connect and Run PhishLess (Backend + Android)

This guide explains how to start the FastAPI backend, connect your Android phone (via USB `adb reverse` or Wi-Fi), build/install the app, and run the whole setup together.

---

## 1. Prerequisites
- **Backend environment:** Python virtual environment at `d:\Phisless\.venv`
- **Backend secrets:** `d:\Phisless\backend\.env` containing:
  - `GEMINI_API_KEY`
  - `SAFE_BROWSING_API_KEY`
  - `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`
  - `SENDER_HASH_SALT`
  - `FIREBASE_SERVICE_ACCOUNT_PATH=firebase-service-account.json`
- **Firebase files (gitignored):**
  - `d:\Phisless\backend\firebase-service-account.json` (backend only)
  - `d:\Phisless\android\app\google-services.json` (Android app)
- **Android config:** `d:\Phisless\android\local.properties` containing `sdk.dir`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` (already generated from `backend/.env` and gitignored).

---

## 2. Backend Server (Live Cloud + Local Dev)
- **Live deployed Render URL:** `https://phishless.onrender.com` (Android builds default to this HTTPS endpoint and work on mobile data or any Wi-Fi without a laptop).
- **Optional local dev server:** Open PowerShell in `d:\Phisless\backend` and start Uvicorn:

```powershell
..\.venv\Scripts\python.exe -m uvicorn api:app --host 0.0.0.0 --port 8000
```

Quick verify in your laptop browser:
- `http://127.0.0.1:8000/health` → should return `{"status":"ok"}`
- `http://127.0.0.1:8000/docs` → opens interactive API docs

---

## 3. Connect Your Android Phone (Pick One Option)

### Option A: USB Cable + `adb reverse` (Most Reliable)
Works even when college/office Wi-Fi blocks phone-to-laptop traffic.

1. Plug your phone in via USB and enable **Developer options → USB debugging**.
2. Verify your laptop sees the phone:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
   ```
   *(You should see your device ID followed by `device`.)*
3. Forward port `8000` from your phone to your laptop:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8000 tcp:8000
   ```
4. In the PhishLess app → **Server Settings**, select **USB adb reverse (localhost)** (`http://127.0.0.1:8000`), tap **Save**, and tap **Test /health**.

### Option B: Same Wi-Fi / Mobile Hotspot
1. Connect both your laptop and phone to the **same Wi-Fi** (or your phone's mobile hotspot).
2. Find your laptop's Wi-Fi IPv4 address:
   ```powershell
   ipconfig
   ```
   Look under **Wireless LAN adapter Wi-Fi → IPv4 Address** (for example `10.70.15.236`).
3. If Windows Defender Firewall asks to allow Python on the network, allow it (or open TCP port `8000` inbound).
4. In the PhishLess app → **Server Settings**, select **Wi-Fi IP**, enter `http://<YOUR_WIFI_IP>:8000`, tap **Save**, and tap **Test /health**.

---

## 4. Build & Install the Android App
From `d:\Phisless\android`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

*(Or open `d:\Phisless\android` in Android Studio and click **Run ▶**.)*

---

## 5. Phone Reliability Settings (POCO M6 Pro 5G / Xiaomi HyperOS 2.0 / Android 15)
For SMS and Google Messages RCS detection to keep working when the app is closed:
1. Inside the PhishLess app (signed in as Member), tap **Set Up SMS, Contacts & RCS Access** and approve **SMS**, **Contacts**, and **Notifications**.
2. To enable **RCS / Chat Alerts (Notification Access)**:
   - Tap **I Understand — Open Notification Access** and try turning ON **PhishLess**.
   - On Android 15 sideloaded builds, if Android blocks it with *"Restricted setting"*: tap **Open PhishLess App Info** → tap **`⋮` (top right)** → **Allow restricted settings** (confirm PIN/fingerprint), then go back to **Notification Access** and turn ON **PhishLess**.
3. Check **Battery** in App Info (or **Settings → Battery**): set PhishLess to **Unrestricted / No restrictions** if available on your build.
4. **Known limit:** RCS/chat notifications only fire when a notification pops up (they do not trigger if the chat is already open on screen or muted). Cellular SMS still triggers normally.
5. **Member Warnings:** Suspicious/scam detections show a local notification in your profile language (English or Hindi) with cautious wording; tapping it opens the Result screen with reasons and cybercrime reporting shortcuts (`1930` / `cybercrime.gov.in`). Genuine OTPs and safe messages do not trigger warning notifications.
6. **Supervisor Alerts & Event History:** Actively linked supervisors receive instant Firebase push notifications (`PhishLess Alert: <Member Name>`) and can view/filter/pull-to-refresh alerts or tap **Mark as Safe** under **View Family Alerts** (members can view and delete their own under **My Alert History**).

---

## 6. Test Accounts (Member & Supervisor)
To create confirmed test users in Supabase without email verification delays (run from `d:\Phisless\backend`):

```powershell
..\.venv\Scripts\python.exe -c "from supabase_client import get_supabase_admin; a=get_supabase_admin(); a.auth.admin.create_user({'email':'member@phishless.test','password':'TestUser#123','email_confirm':True,'user_metadata':{'name':'Asha Member','role':'member'}}); a.auth.admin.create_user({'email':'guardian@phishless.test','password':'TestUser#123','email_confirm':True,'user_metadata':{'name':'Ramesh Guardian','role':'supervisor'}}); print('Ready!')"
```

---

## 7. Useful Backend Checks
From `d:\Phisless\backend`:
- **Supabase connection check:** `..\.venv\Scripts\python.exe test_supabase.py`
- **RLS database security check:** `..\.venv\Scripts\python.exe test_rls_security.py`
- **Pairing flow check:** `..\.venv\Scripts\python.exe test_pairing_e2e.py`
- **Events & privacy flow check:** `..\.venv\Scripts\python.exe test_events_e2e.py`
- **Full Step 4 security & limits checklist:** `..\.venv\Scripts\python.exe test_step4_checklist.py`

---

## 8. End-to-End Real-Phone Verification Checklist (Part 7)

Re-run this checklist anytime after code, phone, or backend changes:

1. **Setup & Permissions:** Fresh install on Member and Supervisor phones → sign in → confirm Session survives force-close/relaunch → on Member phone, grant **SMS**, **Contacts**, **Notifications**, and **Notification Access** (Google Messages RCS).
2. **Saved-Contact Privacy Gate:** Send SMS and RCS from a **saved contact** → verify Member shows *Ignored from saved contact* in Home status, zero backend `/analyze` calls in `uvicorn` logs, and zero rows added in Supabase `events`.
3. **Unknown-Sender SMS & RCS + Deduplication:**
   - With RCS off: send scam SMS from unknown number → checked once via SMS path, member warning shown.
   - With RCS on: send scam RCS from unknown number → checked once via Notification Listener.
   - If both fire for the same message: `MessageDeduplicator` skips duplicate within 3 minutes.
4. **Safe OTP Handling:** Send genuine OTP (`Your OTP is 482910...`) from unknown number → `/analyze` returns `safe`, **no warning notification**, **zero row** added to Supabase `events`.
5. **Non-Messaging App Privacy:** Trigger notifications from banking/email/other apps → ignored immediately before reading content; nothing logged or sent.
6. **Known RCS Limits Confirmed:** Open chat on screen or muted conversation does not trigger listener notification; background/closed-app SMS & RCS notifications still trigger once Notification Access + Unrestricted battery are enabled.
7. **Consent, Pairing & Revoke:**
   - Supervisor generates 6-digit code (`POST /pairing/code`).
   - Member previews clear consent summary (`What is shared` vs `What is NOT shared`) and agrees (`POST /pairing/accept`).
   - Revoking the link stops supervisor alert access and push delivery immediately.
8. **Family Alerts & Guardian Review:**
   - Scam SMS/RCS on Member phone raises Member warning notification (with `1930` & `cybercrime.gov.in`) **and** Firebase push (`PhishLess Alert: <Member Name>`) on Supervisor phone.
   - Supervisor opens **View Family Alerts**, filters verdicts, pulls to refresh, taps **Mark as Safe** → Member sees `"Marked safe by guardian"` under **My Alert History** and can delete their own alert.
9. **Offline / Expired Token Quiet Failure:** Put phone in Airplane mode or turn off backend → messaging stays completely uninterrupted; once expired past 1 hour, `ApiClient` silently refreshes the Supabase token on next call.
10. **Privacy Audit (DB & Logs):**
    - Inspect Supabase `events`: verify only metadata exists (`kind`, 64-char `sender_hash`, `verdict`, `confidence`, `scam_type`, `red_flags`, explanations, review timestamps) — **zero raw message text, zero phone numbers, zero URLs**.
    - Inspect device logs (`adb logcat -d -v time -s PhishlessSms PhishlessPush`): verify **zero message text, zero phone numbers, zero secrets**.
11. **End-to-End Latency Measurement (SMS Arrival → Guardian Push):**
    - Clear device logs on both USB-connected phones before the test:
      ```powershell
      & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s <MEMBER_SERIAL> logcat -c
      & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s <GUARDIAN_SERIAL> logcat -c
      ```
    - Send one scam SMS from an unknown number to the Member phone and note the phone clock time when the SMS arrives.
    - Dump timestamped logs from both devices:
      ```powershell
      & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s <MEMBER_SERIAL> logcat -d -v time -s PhishlessSms
      & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s <GUARDIAN_SERIAL> logcat -d -v time -s PhishlessPush
      ```
    - Measure elapsed time from Member `PhishlessSms` log (`Analyzed unknown-sender ...` / SMS arrival) → `uvicorn` `POST /analyze` + `events.created_at` → Guardian `PhishlessPush` log (`Displayed supervisor push alert for event.`).

---

## 9. Stage 4 Calm Overlay Re-Runnable Checklist (Part 5)

Re-run this checklist anytime after UI, service, or permission changes:

1. **Permission Grant & Revoke Reaction:**
   - Start with `"Display over other apps"` OFF → verify Home shows `OFF — falling back to normal notifications` and Permissions Card **5** explains what the overlay shows, what it never does, and that it can be turned off anytime.
   - Grant via **I Understand — Open Overlay Settings** → confirm Home & Permissions switch immediately to `ACTIVE`.
   - Revoke in Settings (or `adb shell cmd appops set com.phishless.app SYSTEM_ALERT_WINDOW ignore`) → confirm PhishLess switches immediately back to `OFF`.
2. **Overlay for `scam` and `suspicious`:**
   - Tap **Test Scam** (or receive scam SMS/RCS) → crimson shield + `!` icon + `"Likely scam"`, one plain reason, next step, `1930` helpline mention, **`Why?`** (red flags + link to Result screen), **`Report`** (`cybercrime.gov.in`), **`Dismiss`**.
   - Tap **Test Suspicious** → amber shield + `?` icon + `"Suspicious"` (never relies on colour alone).
3. **No Overlay for `safe` (or Saved Contacts):**
   - Tap **Test Safe (Must Show No Overlay)** and receive a genuine OTP SMS from an unknown number → verify zero overlay and zero warning notification.
   - Receive SMS/RCS from a saved contact → zero `/analyze` call, zero overlay, zero notification.
4. **One Overlay at a Time:**
   - Tap **Test Suspicious** then immediately tap **Test Scam** → verify only one overlay window exists at a time (`+1 more`), with urgent scam promoted cleanly and dismissing advances to the queued item.
5. **Dismiss & Auto-Collapse:**
   - Expand a card, leave untouched for `AUTO_COLLAPSE_AFTER_MS` (`12s` in `OverlayConfig.kt`) → collapses automatically to the shield bubble.
   - Expand and tap **Dismiss** → overlay disappears completely and service stops (`OverlayRuntimeStatus` returns to `IDLE`).
6. **Drag Position Remembered:**
   - Collapse to the shield bubble, drag it to a new corner inside screen bounds, dismiss, trigger another alert and collapse → verify bubble opens at the remembered corner.
7. **Tap-Through to Underlying App:**
   - Open Chrome or WhatsApp while the overlay card or bubble is visible → tap and type in Chrome/WhatsApp outside the overlay card; confirm taps, scrolling, keyboard, and Back button work normally without focus stealing.
8. **Notification Fallback When Overlay Permission Is Off:**
   - Turn `"Display over other apps"` OFF → send a scam SMS from an unknown number → verify no overlay appears, while the normal PhishLess warning notification still arrives.
9. **Closed-App Behavior & Dual-Path Single Overlay:**
   - Swipe PhishLess closed from Recents → send a fake KYC scam SMS with RCS off (SMS path) and another with RCS on (Notification Listener path) → verify single overlay appears over Home/WhatsApp without duplicating alerts (`MessageDeduplicator` + `PhishlessOverlayService`).
10. **Edge Cases & Settings Health (`Part 4`):**
    - Rotate portrait ↔ landscape, open split-screen, arrive while locked → unlock, kill from Recents, and check **Settings → Overlay & Background Health** (service `IDLE`, battery mode, DND policy).
11. **Language, Large Text & TalkBack Accessibility:**
    - Switch profile `preferred_language` to **Hindi** (re-sign-in to refresh session) → confirm `"संभावित धोखाधड़ी (Likely scam)"` / `"संदिग्ध संदेश (Suspicious)"` and Hindi buttons render cleanly.
    - Increase Android **Font size** to Largest in Display Settings → confirm `sp` text scales and card remains scrollable without clipping buttons.
    - Turn on **TalkBack** briefly → verify bubble announces level + double-tap/drag instructions and expanded card reads title, reason, next step, `Why?`, `Report`, and `Dismiss`.
12. **Privacy Audit (Overlay, Database & Logs):**
    - Confirm overlay card displays only cautious reason/red flags/advice — **zero raw message text, zero URLs, zero full phone numbers**.
    - Inspect Supabase `events` table: confirm zero message text / phone number / URL columns (`sender_hash` is 64-char hex).
    - Inspect device logcat (`adb logcat -d -v time -s PhishlessSms PhishlessOverlay PhishlessPush`): confirm zero raw message text or unhashed phone numbers.
