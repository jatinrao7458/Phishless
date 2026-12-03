# How to Connect and Run Phishless (Backend + Android)

This guide explains how to start the FastAPI backend, connect your Android phone (via USB `adb reverse` or Wi-Fi), build/install the app, and run the whole setup together.

---

## 1. Prerequisites
- **Backend environment:** Python virtual environment at `d:\Phisless\.venv`
- **Backend secrets:** `d:\Phisless\backend\.env` containing:
  - `GEMINI_API_KEY`
  - `SAFE_BROWSING_API_KEY`
  - `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`
  - `SENDER_HASH_SALT`
- **Android config:** `d:\Phisless\android\local.properties` containing `sdk.dir`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` (already generated from `backend/.env` and gitignored).

---

## 2. Start the FastAPI Backend
Open PowerShell in `d:\Phisless\backend` and start Uvicorn:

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
4. In the Phishless app → **Server Settings**, select **USB adb reverse (localhost)** (`http://127.0.0.1:8000`), tap **Save**, and tap **Test /health**.

### Option B: Same Wi-Fi / Mobile Hotspot
1. Connect both your laptop and phone to the **same Wi-Fi** (or your phone's mobile hotspot).
2. Find your laptop's Wi-Fi IPv4 address:
   ```powershell
   ipconfig
   ```
   Look under **Wireless LAN adapter Wi-Fi → IPv4 Address** (for example `10.70.15.236`).
3. If Windows Defender Firewall asks to allow Python on the network, allow it (or open TCP port `8000` inbound).
4. In the Phishless app → **Server Settings**, select **Wi-Fi IP**, enter `http://<YOUR_WIFI_IP>:8000`, tap **Save**, and tap **Test /health**.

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
For SMS detection to keep working when the app is closed:
1. Inside the Phishless app (signed in as Member), tap **Set Up SMS & Contacts Permissions** and approve **SMS**, **Contacts**, and **Notifications**.
2. Tap **Open Phishless App Info** and verify:
   - **Permissions:** **SMS**, **Contacts**, and **Notifications** are set to **Allow**
   - **Battery** (if shown on your HyperOS build, or under **Settings → Battery**): set Phishless to **Unrestricted / No restrictions**
   - **Background autostart** (on some HyperOS builds this is under **Settings → Apps → Permissions → Background autostart** rather than App Info; if not listed for your build, test directly with the app swiped closed)
   - *(If Android 15 blocks a permission as a "Restricted setting", tap `⋮` in App Info → **Allow restricted settings**.)*

---

## 6. Test Accounts (Member & Supervisor)
To create confirmed test users in Supabase without email verification delays (run from `d:\Phisless\backend`):

```powershell
..\.venv\Scripts\python.exe -c "from supabase_client import get_supabase_admin; a=get_supabase_admin(); a.auth.admin.create_user({'email':'member@phishless.test','password':'TestUser#123','email_confirm':True,'user_metadata':{'name':'Asha Member','role':'member'}}); a.auth.admin.create_user({'email':'guardian@phishless.test','password':'TestUser#123','email_confirm':True,'user_metadata':{'name':'Ramesh Guardian','role':'supervisor'}}); print('Ready!')"
```

---

## 6. Useful Backend Checks
- **Supabase connection check:** `..\.venv\Scripts\python.exe test_supabase.py`
- **RLS database security check:** `..\.venv\Scripts\python.exe test_rls_security.py`
- **Pairing flow check:** `..\.venv\Scripts\python.exe test_pairing_e2e.py`
- **Full Step 4 security & limits checklist:** `..\.venv\Scripts\python.exe test_step4_checklist.py`
