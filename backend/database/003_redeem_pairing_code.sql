-- ScamShield Stage 2 – Part 2.3: Atomic Pairing Code Redemption Function
-- Guarantees two simultaneous accept requests cannot consume the same code twice,
-- and rolls back code consumption if linking fails (e.g., duplicate link).

CREATE OR REPLACE FUNCTION public.redeem_pairing_code(
    p_code text,
    p_member_id uuid,
    p_consent_type text
)
RETURNS TABLE (
    link_id uuid,
    supervisor_id uuid,
    supervisor_name text,
    member_id uuid,
    status text,
    consent_type text,
    consent_at timestamptz
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_code_id uuid;
    v_sup_id uuid;
    v_sup_name text;
    v_sup_role text;
    v_mem_role text;
    v_existing_status text;
    v_link_id uuid;
    v_consent_at timestamptz;
BEGIN
    IF p_consent_type NOT IN ('self', 'guardian') THEN
        RAISE EXCEPTION 'INVALID_CONSENT_TYPE';
    END IF;

    -- Atomically claim the code inside this transaction; concurrent callers wait
    -- and see used = true once the first caller commits.
    UPDATE public.pairing_codes AS pc
    SET used = true,
        used_at = now()
    WHERE pc.code = p_code
      AND pc.used = false
      AND pc.expires_at > now()
    RETURNING pc.id, pc.supervisor_id
    INTO v_code_id, v_sup_id;

    IF v_code_id IS NULL THEN
        RAISE EXCEPTION 'INVALID_OR_EXPIRED_CODE';
    END IF;

    IF v_sup_id = p_member_id THEN
        RAISE EXCEPTION 'SELF_LINK_NOT_ALLOWED';
    END IF;

    SELECT p.role, p.name INTO v_sup_role, v_sup_name
    FROM public.profiles AS p
    WHERE p.id = v_sup_id;

    SELECT p.role INTO v_mem_role
    FROM public.profiles AS p
    WHERE p.id = p_member_id;

    IF v_sup_role IS DISTINCT FROM 'supervisor' OR v_mem_role IS DISTINCT FROM 'member' THEN
        RAISE EXCEPTION 'INVALID_ROLES';
    END IF;

    SELECT fl.status INTO v_existing_status
    FROM public.family_links AS fl
    WHERE fl.supervisor_id = v_sup_id
      AND fl.member_id = p_member_id;

    IF v_existing_status IN ('active', 'pending') THEN
        RAISE EXCEPTION 'DUPLICATE_LINK';
    END IF;

    INSERT INTO public.family_links AS fl (
        supervisor_id, member_id, status, consent_type, consent_at
    )
    VALUES (
        v_sup_id, p_member_id, 'active', p_consent_type, now()
    )
    ON CONFLICT ON CONSTRAINT family_links_unique_pair
    DO UPDATE SET
        status = 'active',
        consent_type = EXCLUDED.consent_type,
        consent_at = now(),
        revoked_at = NULL,
        revoked_by = NULL
    WHERE fl.status = 'revoked'
    RETURNING fl.id, fl.consent_at
    INTO v_link_id, v_consent_at;

    RETURN QUERY
    SELECT
        v_link_id,
        v_sup_id,
        COALESCE(v_sup_name, 'Family Supervisor'),
        p_member_id,
        'active'::text,
        p_consent_type,
        v_consent_at;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.redeem_pairing_code(text, uuid, text)
    FROM PUBLIC, anon, authenticated;
