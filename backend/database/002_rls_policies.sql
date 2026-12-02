-- ScamShield Stage 2 – Part 3: Row Level Security (RLS) Policies
-- Default-deny: once RLS is enabled, only explicitly allowed actions succeed.
-- The backend uses service_role (bypasses RLS) for event inserts and pairing codes.

-- Ensure RLS is enabled on all four tables
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pairing_codes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.family_links ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.events ENABLE ROW LEVEL SECURITY;

-- ── 1. profiles ──────────────────────────────────────────────────────────────
-- A user can read and edit only their own profile.
DROP POLICY IF EXISTS "profiles_select_own" ON public.profiles;
CREATE POLICY "profiles_select_own"
    ON public.profiles
    FOR SELECT
    TO authenticated
    USING (auth.uid() = id);

DROP POLICY IF EXISTS "profiles_update_own" ON public.profiles;
CREATE POLICY "profiles_update_own"
    ON public.profiles
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);
-- ── 2. pairing_codes ─────────────────────────────────────────────────────────
-- Created and checked ONLY through the backend (service_role).
-- Zero policies for anon/authenticated -> all direct client access is denied.

-- ── 3. family_links ──────────────────────────────────────────────────────────
-- A supervisor sees only links belonging to them; a member sees only their own links.
DROP POLICY IF EXISTS "family_links_select_own" ON public.family_links;
CREATE POLICY "family_links_select_own"
    ON public.family_links
    FOR SELECT
    TO authenticated
    USING (auth.uid() = supervisor_id OR auth.uid() = member_id);

-- Only the member can revoke their own link directly from the app.
DROP POLICY IF EXISTS "family_links_member_revoke" ON public.family_links;
CREATE POLICY "family_links_member_revoke"
    ON public.family_links
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = member_id)
    WITH CHECK (auth.uid() = member_id AND status = 'revoked');

-- ── 4. events ────────────────────────────────────────────────────────────────
-- A member can always read their own events.
DROP POLICY IF EXISTS "events_select_member_own" ON public.events;
CREATE POLICY "events_select_member_own"
    ON public.events
    FOR SELECT
    TO authenticated
    USING (auth.uid() = member_id);

-- A supervisor can read a member's events ONLY when an ACTIVE link with consent exists.
DROP POLICY IF EXISTS "events_select_active_supervisor" ON public.events;
CREATE POLICY "events_select_active_supervisor"
    ON public.events
    FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1
            FROM public.family_links fl
            WHERE fl.supervisor_id = auth.uid()
              AND fl.member_id = events.member_id
              AND fl.status = 'active'
              AND fl.consent_at IS NOT NULL
              AND fl.consent_type IN ('self', 'guardian')
        )
    );

-- A member can always delete their own events.
DROP POLICY IF EXISTS "events_delete_member_own" ON public.events;
CREATE POLICY "events_delete_member_own"
    ON public.events
    FOR DELETE
    TO authenticated
    USING (auth.uid() = member_id);

-- No INSERT or UPDATE policies on events for anon/authenticated ->
-- only the backend (service_role key) can insert events.

-- Harden signup trigger function so clients cannot call it directly via RPC
REVOKE EXECUTE ON FUNCTION public.handle_new_user() FROM PUBLIC, anon, authenticated;
