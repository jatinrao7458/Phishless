# PhishLess — Calm Family Scam Protection for Android

**PhishLess** is an Android app and FastAPI backend built to protect families in India from SMS, RCS, and link scams — **especially first-time smartphone users and senior citizens**.

PhishLess **only warns calmly; it never blocks, hides, or deletes any message**. Saved contacts are never checked or uploaded.

---

## Key Features & Privacy Guarantees

- **Unknown Senders Only:** Incoming SMS and Google Messages (RCS) notifications are checked against your phone's saved contacts first. Messages from people in your contacts are ignored locally on the phone and never sent to the server.
- **No Raw Message Storage:** Raw SMS text, URLs, and full phone numbers are never stored in the database. Senders are one-way hashed (`sender_hash`), and URLs are stripped from stored warnings.
- **Three-Tier Scam Analysis:**
  1. **Rule engine** (`backend/pipeline/rules.py`) — catches urgent KYC/OTP/remote-access scam patterns.
  2. **URL & lookalike checks** (`backend/pipeline/url_checks.py`) — detects lookalike bank/payment domains, risky TLDs, shorteners, and Google Safe Browsing hits.
  3. **AI explanation** (`backend/pipeline/llm_analysis.py`) — uses Gemini to produce calm, plain-language reasons and next steps in **English and Hindi**.
- **Calm Floating Warning Overlay & Notifications:** Suspicious or scam messages show a clear badge (`Likely scam` or `Suspicious`), icon + colour + label, and quick buttons for **Why?**, **Report (`1930` / `cybercrime.gov.in`)**, and **Dismiss** — or fall back smoothly to a standard Android notification if overlay permission is off.
- **Live Home Dashboard:** Displays an **Incoming SMS Status** card (`Waiting for incoming SMS...` -> live verdict & advice) and the **Last 3 SMS Messages** checked on your phone.
- **Consent-Based Family Linking:** Any user can protect their own phone, generate a 6-digit code to **guard family members** (receiving instant Firebase push alerts), or enter a code to **get guarded** — with clear consent details and one-tap revoke anytime.

---

## Project Structure

```text
PhishLess/
├── android/                        # Kotlin + Jetpack Compose Android app (minSdk 26 / Android 8.0+)
│   ├── app/
│   │   ├── build.gradle.kts        # App build config (BuildConfig keys read from local.properties)
│   │   ├── build/outputs/apk/
│   │   │   ├── release/app-release.apk   # Signed shareable APK (after running assembleRelease)
│   │   │   └── debug/app-debug.apk       # Local debug APK (after running assembleDebug)
│   │   └── src/main/
│   │       ├── AndroidManifest.xml
│   │       ├── java/com/phishless/app/
│   │       │   ├── MainActivity.kt
│   │       │   ├── data/           # ApiClient, AuthRepository, SessionStore, ConsentText
│   │       │   ├── notifications/  # Local warnings & Firebase push handling
│   │       │   ├── overlay/        # Floating calm warning overlay service
│   │       │   ├── sms/            # SmsReceiver, RCS NotificationListener, ContactChecker, ProtectionStatus
│   │       │   └── ui/             # Home, Settings, Permissions, Pairing, Alerts, Auth & Theme
│   │       └── res/                # English (values/) & Hindi (values-hi/) strings, icons, themes
├── backend/                        # FastAPI server + 3-tier pipeline + tests
│   ├── api.py                      # Main FastAPI app (/health, /me, /analyze)
│   ├── auth.py                     # Supabase JWT verification
│   ├── pairing.py                  # 6-digit family linking & consent endpoints
│   ├── events.py                   # Alert history & privacy sanitization
│   ├── push.py                     # Firebase Cloud Messaging alerts for linked guardians
│   ├── limits.py                   # Per-user & IP rate limits
│   ├── pipeline/                   # rules.py, url_checks.py, llm_analysis.py, combiner.py
│   ├── database/                   # SQL migrations 001 through 006 for Supabase
│   ├── requirements.txt
│   └── test_server_health.py       # Offline CI + live server health/contract checks
├── .github/workflows/
│   └── backend-checks.yml          # GitHub Actions CI workflow on push/PR
└── RUN_AND_CONNECT.md              # Detailed USB/Wi-Fi & real-phone verification checklist
```

---

## Part 1: Beginner Phone Setup (Using the APK — No Coding Needed)

Follow these steps if you only want to install and use **PhishLess** on an Android phone (Android 8.0 or higher).

> **Note for developers:** Android Studio builds a debug APK by default, while a shareable signed release APK builds to `android/app/build/outputs/apk/release/app-release.apk`. If an older debug build is already installed on a phone, uninstall it once before installing a release APK.

### Step 1: Find, Download, and Install the `.apk` File
1. **Where the `.apk` file is located:**
   - **Locally in this project (after building):**
     - **Shareable Release APK (recommended for phones):** `android/app/build/outputs/apk/release/app-release.apk`
     - **Debug APK (for USB/Android Studio testing):** `android/app/build/outputs/apk/debug/app-debug.apk`
   - **On GitHub:** `.apk` files are ignored by `.gitignore`, so look in the repository's **Releases** section (or download link shared with you) to get `app-release.apk`.
   - **On your Android phone:** Once downloaded or copied over USB, open your phone's **Files** app → **Downloads** folder (or tap the file directly in WhatsApp / Google Drive).
2. Tap `app-release.apk` on your phone.
3. If Android asks about installing from an unknown source:
   - Tap **Settings**.
   - Turn **ON** **Allow from this source**.
   - Go back and tap **Install**.
4. Tap **Open** to launch **PhishLess**.

### Step 2: Create an Account
1. On the welcome screen, tap **Create account**. *(You can tap **Skip** or switch between **English** and **हिन्दी** at the top.)*
2. Enter:
   - **Your name** (shown on your family link screen)
   - **Email address**
   - **Create a password** (at least 8 characters; letters + numbers + symbols recommended)
3. Choose **Preferred language** (`English` or `हिन्दी (Hindi)`).
4. Read the short privacy promise and tap **Create account**.
5. Once signed in, tap **Open full home screen**.

### Step 3: Turn On Phone Protection Permissions
So PhishLess can check unknown-sender SMS/RCS texts and show calm warnings:

1. On the Home screen, tap **Settings** (top-right).
2. Under **Your Phone & Family Protection**, tap **Turn On Warning Overlay (Display over other apps)** (or **Set Up SMS, Contacts, RCS & Overlay**).
3. Grant the permissions one by one:
   - **1. Receive Incoming SMS** → **Allow**
   - **2. Read Saved Contacts** → **Allow** *(used locally only so your saved contacts are never checked)*
   - **3. Show Warning Notifications** → **Allow**
   - **4. Notification Access (Google Messages RCS / Chat)**:
     1. Tap **I Understand — Open Notification Access**.
     2. Select **PhishLess** and turn it **ON**.
     3. **If Android 13–15 shows *"Restricted setting"* and grays out the toggle:** go back to PhishLess → tap **Open PhishLess App Info** → tap **`⋮` (top-right corner)** → tap **Allow restricted settings** (confirm PIN/fingerprint) → return to **Notification Access** and turn **PhishLess** **ON**.
   - **5. Calm Warning Overlay (Display over other apps)**:
     - Tap **I Understand — Open Overlay Settings**, pick **PhishLess**, and turn **Allow display over other apps** **ON**.
4. **Recommended on Xiaomi / POCO / Samsung phones (Battery reliability):**
   - Open **App Info** (tap **Open PhishLess App Info** at the bottom of the Permissions screen) → **Battery** → select **Unrestricted** / **No restrictions** so alerts still work when the app is closed.

### Step 4: Test It and Link Family Members
- **Test the warning overlay:** Open **Settings** → **Test Warning Overlay** → tap **Test Scam** or **Test Suspicious** (switch to Home or Chrome to see it over other apps), and tap **Test Safe** to confirm safe messages show no overlay.
- **Check live incoming messages:** Return to **Home**. When a text arrives from an unknown number, **Incoming SMS Status** shows the verdict and advice, and **Last 3 SMS Messages** keeps the 3 latest checks right above **View Family & My Alerts**.
- **Link a family member:** On **Home**, tap **Family Links (Guard or Get Guarded)**:
  - **Guard Family:** Tap **Create 6-Digit Pairing Code** and share the code (valid for 10 minutes).
  - **Get Guarded:** Enter a guardian's 6-digit code, review what is shared vs. never shared, and tap to confirm consent.

---

## Part 2: Developer Setup (Run Backend & Build Android App from Source)

### Prerequisites
- **Python 3.12+**
- **Android Studio** (JDK 17 / Android Studio bundled JBR, Android SDK Platform 35, `minSdk = 26`)
- **Accounts / Keys (kept private, never committed to Git):**
  - **Supabase** project (Auth + PostgreSQL)
  - **Google Gemini API key** (`GEMINI_API_KEY`)
  - **Google Safe Browsing API key** (`SAFE_BROWSING_API_KEY`, optional — checks degrade safely if omitted)
  - **Firebase** project with Android `google-services.json` and backend `firebase-service-account.json` (for guardian push alerts)

### 1. Clone the Repository
```bash
git clone <YOUR_REPO_URL>
cd Phisless
```

### 2. Set Up Supabase Database & Auth
1. Open your Supabase project → **SQL Editor**.
2. Run the SQL files inside `backend/database/` in order:
   1. `001_tables_and_trigger.sql`
   2. `002_rls_policies.sql`
   3. `003_redeem_pairing_code.sql`
   4. `004_add_revoked_at.sql`
   5. `005_event_supervisor_review.sql`
   6. `006_device_tokens.sql`
3. In Supabase Dashboard → **Authentication** → **Sign In / Providers** → **Email**:
   - Ensure **Enable Email provider** is **ON**.
   - Ensure **Allow new users to sign up** is **ON**.
   - Turn **Confirm email** **OFF** if you want users to sign in immediately after creating an account without an email verification step.

### 3. Configure and Run the Backend (Windows PowerShell)
Create a virtual environment, install dependencies, and start FastAPI:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r backend\requirements.txt
```

*(macOS/Linux: `python3 -m venv .venv`, `source .venv/bin/activate`, `pip install -r backend/requirements.txt`.)*

Create `backend\.env` (gitignored — **never commit this file**) with your keys:

```env
GEMINI_API_KEY=your_gemini_api_key
SAFE_BROWSING_API_KEY=your_safe_browsing_key
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_ANON_KEY=your_supabase_anon_or_publishable_key
SUPABASE_SERVICE_ROLE_KEY=your_supabase_service_role_key
SENDER_HASH_SALT=a_long_random_secret_string
FIREBASE_SERVICE_ACCOUNT_PATH=firebase-service-account.json
```

Place your Firebase Admin JSON file at `backend\firebase-service-account.json` (also gitignored).

Start the backend locally:

```powershell
cd backend
..\.venv\Scripts\python.exe -m uvicorn api:app --host 0.0.0.0 --port 8000
```

Verify the server is running in your browser or terminal:
- `http://127.0.0.1:8000/health` → `{"status":"ok"}`
- `http://127.0.0.1:8000/docs` → interactive FastAPI docs

### 4. Run Backend Checks
From `backend/`:

```powershell
..\.venv\Scripts\python.exe test_rules.py
..\.venv\Scripts\python.exe test_urls.py
..\.venv\Scripts\python.exe test_server_health.py
```

To also verify the live deployed Render server (`https://phishless.onrender.com`):

```powershell
..\.venv\Scripts\python.exe test_server_health.py --live-url https://phishless.onrender.com
```

These same checks run automatically on every GitHub push via `.github/workflows/backend-checks.yml`.

### 5. Configure and Build the Android App
1. Download your Firebase Android config file and save it at `android\app\google-services.json` (gitignored).
2. Create `android\local.properties` (gitignored):

```properties
sdk.dir=C:\\Users\\<YOUR_USER>\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_ANON_KEY=your_supabase_anon_or_publishable_key
DEFAULT_WIFI_URL=https://phishless.onrender.com
```

3. Build a **debug APK** from `android\`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
```

Output: `android\app\build\outputs\apk\debug\app-debug.apk`.

4. *(Optional)* Build a **signed release APK**:
   - Generate a keystore once (keep `android\keystore\` and `android\keystore.properties` private and out of Git):
     ```powershell
     mkdir android\keystore
     & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore android\keystore\phishless-release.jks -storetype PKCS12 -keyalg RSA -keysize 2048 -validity 10000 -alias phishless_release
     ```
   - Create `android\keystore.properties`:
     ```properties
     storeFile=keystore/phishless-release.jks
     storePassword=YOUR_KEYSTORE_PASSWORD
     keyAlias=phishless_release
     keyPassword=YOUR_KEYSTORE_PASSWORD
     ```
   - Build the signed APK:
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
     .\gradlew.bat assembleRelease
     ```
   Output: `android\app\build\outputs\apk\release\app-release.apk`.

5. **Install directly onto a USB-connected phone:**
   Enable **Developer options → USB debugging** on your phone, plug it in, and run:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r android\app\build\outputs\apk\debug\app-debug.apk
```

6. *(Optional)* Point the phone at your **local laptop backend** instead of Render:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8000 tcp:8000
   ```
   Then inside the app open **Settings** → **Backend Server Settings** → choose **USB adb reverse (localhost)** → **Save** → **Test /health**.

For full device testing steps (saved-contact gate, RCS vs SMS deduplication, latency check, overlay edge cases), see `RUN_AND_CONNECT.md`.

---

## Troubleshooting for Beginners

- **"Email sign-in and sign-up are currently turned off on the server"**
  Open Supabase Dashboard → **Authentication → Sign In / Providers → Email** and make sure **Enable Email provider** and **Allow new users to sign up** are turned **ON** (keep **Confirm email** **OFF** if using instant sign-in).
- **Phone blocks Notification Access as a *"Restricted setting"***
  Android 13–15 protects sideloaded APKs by default. Open **App Info** for PhishLess → tap **`⋮` (top right)** → **Allow restricted settings** → return to **Notification Access** and enable **PhishLess**.
- **App shows *"Could not install"* or conflict when updating APK**
  If you previously installed a debug build from Android Studio and now want to install `app-release.apk` (or vice versa), uninstall the old PhishLess app first, then install the new `.apk`.
- **First server request takes ~20–40 seconds**
  If using the free Render backend (`https://phishless.onrender.com`), the server wakes up automatically on the first request after idle periods. Wait a few seconds or tap **Settings → Test /health** to wake it up.
