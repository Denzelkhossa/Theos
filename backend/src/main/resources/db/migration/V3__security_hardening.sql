-- Runtime database users must not own these tables and must not have BYPASSRLS.
-- Docker creates the restricted `theos_app` role before Flyway executes this migration.

DO $$
DECLARE table_name text;
BEGIN
  FOREACH table_name IN ARRAY ARRAY[
    'campuses','users','refresh_tokens','guardians','students','student_guardians',
    'academic_years','academic_periods','buildings','rooms','shifts','grade_levels','subjects',
    'curriculum_items','classes','teacher_assignments','enrollment_contracts','enrollments',
    'attendance_sessions','attendance_records','gradebook_entries','class_diary_entries',
    'tuition_plans','invoices','payments','courses','course_modules','lessons','course_enrollments',
    'lesson_progress','certificates','notifications','sync_operations','sync_changes',
    'tenant_subscriptions','crm_leads','marketplace_offers','marketplace_licenses','ai_jobs',
    'consent_records','api_keys','webhook_endpoints'
  ] LOOP
    EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', table_name);
  END LOOP;
END $$;

-- Pre-authentication refresh lookup. It exposes a single row only when the caller already owns
-- an unexpired 256-bit opaque token. Rotation still occurs in a tenant-scoped transaction.
CREATE OR REPLACE FUNCTION resolve_refresh_token(p_token_hash text)
RETURNS TABLE(
    refresh_id uuid,
    tenant_id uuid,
    user_id uuid,
    slug text,
    tenant_name text,
    primary_color text,
    user_name text,
    email text,
    role text,
    user_status text
)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
    SELECT rt.id, rt.tenant_id, rt.user_id, t.slug::text, t.name, t.primary_color,
           u.name, u.email::text, u.role, u.status
    FROM refresh_tokens rt
    JOIN tenants t ON t.id = rt.tenant_id
    JOIN users u ON u.id = rt.user_id AND u.tenant_id = rt.tenant_id
    WHERE rt.token_hash = p_token_hash
      AND rt.revoked_at IS NULL
      AND rt.expires_at > now()
      AND t.status IN ('TRIAL','ACTIVE')
      AND u.status = 'ACTIVE'
    LIMIT 1
$$;

-- Controlled cross-tenant marketplace catalogue. No private seller or draft data is exposed.
CREATE OR REPLACE FUNCTION public_marketplace_catalog()
RETURNS TABLE(
    id uuid,
    tenant_id uuid,
    seller_name text,
    course_id uuid,
    title text,
    description text,
    license_type text,
    price_cents bigint,
    status text,
    updated_at timestamptz
)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
    SELECT o.id, o.tenant_id, t.name, o.course_id, o.title, o.description,
           o.license_type, o.price_cents, o.status, o.updated_at
    FROM marketplace_offers o
    JOIN tenants t ON t.id = o.tenant_id
    WHERE o.status = 'PUBLISHED'
$$;

REVOKE ALL ON FUNCTION resolve_refresh_token(text) FROM PUBLIC;
REVOKE ALL ON FUNCTION public_marketplace_catalog() FROM PUBLIC;

DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'theos_app') THEN
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO theos_app', current_database());
    GRANT USAGE ON SCHEMA public TO theos_app;
    GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO theos_app;
    GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO theos_app;
    GRANT EXECUTE ON FUNCTION resolve_refresh_token(text) TO theos_app;
    GRANT EXECUTE ON FUNCTION public_marketplace_catalog() TO theos_app;
    ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO theos_app;
    ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO theos_app;
  END IF;
END $$;
