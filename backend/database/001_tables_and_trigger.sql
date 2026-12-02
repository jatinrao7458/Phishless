-- ScamShield Stage 2 – Part 2: Core Tables & Auto-Profile Signup Trigger
-- Privacy rule: NEVER store raw message text or call transcripts in this database.

-- 1. profiles: one row per Supabase Auth user
CREATE TABLE IF NOT EXISTS public.profiles (
    id uuid PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    name text NOT NULL DEFAULT '',
    role text NOT NULL DEFAULT 'member'
        CHECK (role IN ('supervisor', 'member')),
    preferred_language text NOT NULL DEFAULT 'English'
        CHECK (preferred_language IN ('English', 'Hindi')),
    created_at timestamptz NOT NULL DEFAULT now()
);

-- 2. pairing_codes: single-use 6-digit codes created by a supervisor (10-min expiry)
CREATE TABLE IF NOT EXISTS public.pairing_codes (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    code char(6) NOT NULL CHECK (code ~ '^[0-9]{6}$'),
    supervisor_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL DEFAULT (now() + interval '10 minutes'),
    used boolean NOT NULL DEFAULT false,
    used_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

-- Prevent two active (unused) pairing codes from sharing the same 6 digits
CREATE UNIQUE INDEX IF NOT EXISTS idx_pairing_codes_active_code
    ON public.pairing_codes (code)
    WHERE used = false;

-- 3. family_links: connects one supervisor to one member with explicit consent
CREATE TABLE IF NOT EXISTS public.family_links (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    supervisor_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    member_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    status text NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'active', 'revoked')),
    consent_type text NOT NULL
        CHECK (consent_type IN ('self', 'guardian')),
    consent_at timestamptz NOT NULL DEFAULT now(),
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT family_links_no_self_link CHECK (supervisor_id <> member_id),
    CONSTRAINT family_links_unique_pair UNIQUE (supervisor_id, member_id)
);

-- 4. events: one row per analyzed SMS/call/screen event (NO raw text or transcript)
CREATE TABLE IF NOT EXISTS public.events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    kind text NOT NULL CHECK (kind IN ('sms', 'call', 'screen')),
    sender_hash text,
    verdict text NOT NULL CHECK (verdict IN ('safe', 'suspicious', 'scam')),
    confidence integer NOT NULL CHECK (confidence BETWEEN 0 AND 100),
    scam_type text,
    red_flags jsonb NOT NULL DEFAULT '[]'::jsonb,
    explanation_en text NOT NULL,
    explanation_hi text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_events_member_created
    ON public.events (member_id, created_at DESC);

-- 5. Auto-create a profiles row whenever a new user signs up in auth.users
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    meta_name text;
    meta_role text;
    meta_lang text;
BEGIN
    meta_name := COALESCE(NEW.raw_user_meta_data ->> 'name', '');
    meta_role := CASE
        WHEN (NEW.raw_user_meta_data ->> 'role') IN ('supervisor', 'member')
            THEN NEW.raw_user_meta_data ->> 'role'
        ELSE 'member'
    END;
    meta_lang := CASE
        WHEN (NEW.raw_user_meta_data ->> 'preferred_language') IN ('English', 'Hindi')
            THEN NEW.raw_user_meta_data ->> 'preferred_language'
        ELSE 'English'
    END;

    INSERT INTO public.profiles (id, name, role, preferred_language)
    VALUES (NEW.id, meta_name, meta_role, meta_lang)
    ON CONFLICT (id) DO NOTHING;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_new_user();
