# Phishless Frontend Rules

These rules apply to ALL frontend code, copy, components, and mock/API integrations.

1. **WARN ONLY.** Use the words **"flagged"** and **"warned"**. Never use **"blocked"**, **"deleted for you"**, or **"hidden"**.
2. **Cautious wording.** Use **"likely scam"** and **"suspicious"**. Never claim certainty.
   - Verdicts are ONLY: `safe`, `suspicious`, `scam` (green / amber / red).
   - Never rely on colour alone: always pair colour with an icon and a text label.
3. **Strict privacy in the UI.** The UI NEVER shows or asks for original message text, call transcripts, audio, or raw phone numbers.
   - Show only: verdict, scam type, confidence, red flags, a plain-language explanation (English and Hindi), sender as a short hashed label like `"Sender #A3F9"`, and time.
4. **Consent-gated visibility.** Guardians see a member's data only through an active, consented link (`status === "active"`). When a link is `revoked`, that member's data disappears from the guardian's view immediately.
5. **No invented facts.** Do not invent statistics, news stories, or real people/organizations. Any illustrative content must be visibly labeled **"Illustrative example"** (and `"उदाहरण (केवल दिखाने के लिए)"` in Hindi).
6. **Secrets & environment variables.** Secrets belong only in `.env.local` (never committed). Only `NEXT_PUBLIC_*` variables may be used in the browser. The Supabase secret/service role key must NEVER appear anywhere in the frontend.
7. **Calm, inclusive design.** Aim for a calm, trustworthy, modern look readable by older and first-time internet users: large readable text, high contrast, generous spacing, mobile-first responsiveness, keyboard accessibility with visible focus rings and ARIA labels, and a working **English / हिंदी** language toggle across the app.
