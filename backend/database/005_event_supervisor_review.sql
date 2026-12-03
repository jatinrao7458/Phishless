-- ScamShield Stage 2 – Part 3: Record supervisor review when marking an event safe
ALTER TABLE public.events
    ADD COLUMN IF NOT EXISTS original_verdict text
        CHECK (original_verdict IN ('safe', 'suspicious', 'scam')),
    ADD COLUMN IF NOT EXISTS reviewed_by uuid
        REFERENCES public.profiles(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS reviewed_at timestamptz,
    ADD COLUMN IF NOT EXISTS review_note text;
