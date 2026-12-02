-- ScamShield Stage 2 – Part 2.4: Track revocation timestamp on family_links
ALTER TABLE public.family_links
    ADD COLUMN IF NOT EXISTS revoked_at timestamptz,
    ADD COLUMN IF NOT EXISTS revoked_by uuid REFERENCES public.profiles(id) ON DELETE SET NULL;
