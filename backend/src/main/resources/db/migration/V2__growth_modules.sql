CREATE TABLE tenant_subscriptions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    plan_id uuid NOT NULL REFERENCES plans(id),
    status text NOT NULL DEFAULT 'TRIALING' CHECK (status IN ('TRIALING','ACTIVE','PAST_DUE','SUSPENDED','CANCELLED')),
    provider text,
    provider_customer_id text,
    provider_subscription_id text,
    current_period_start timestamptz,
    current_period_end timestamptz,
    trial_ends_at timestamptz,
    cancelled_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE crm_leads (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    email citext,
    phone text,
    source text NOT NULL DEFAULT 'MANUAL',
    interested_course_id uuid REFERENCES courses(id) ON DELETE SET NULL,
    status text NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW','CONTACTED','QUALIFIED','APPLIED','ENROLLED','LOST')),
    owner_user_id uuid REFERENCES users(id) ON DELETE SET NULL,
    notes text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE marketplace_offers (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    course_id uuid NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    title text NOT NULL,
    description text NOT NULL,
    license_type text NOT NULL CHECK (license_type IN ('PER_STUDENT','PER_TERM','UNLIMITED')),
    price_cents bigint NOT NULL,
    platform_fee_percent numeric(5,2) NOT NULL DEFAULT 12,
    status text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','IN_REVIEW','PUBLISHED','SUSPENDED','ARCHIVED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, course_id)
);

CREATE TABLE marketplace_licenses (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    offer_id uuid NOT NULL REFERENCES marketplace_offers(id),
    seller_tenant_id uuid NOT NULL REFERENCES tenants(id),
    buyer_tenant_id uuid NOT NULL REFERENCES tenants(id),
    seats integer,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz,
    amount_cents bigint NOT NULL,
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PENDING','ACTIVE','EXPIRED','CANCELLED')),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE ai_jobs (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    requested_by uuid NOT NULL REFERENCES users(id),
    job_type text NOT NULL CHECK (job_type IN ('LESSON_PLAN','QUIZ','FLASHCARDS','SUMMARY','SLIDES','STUDENT_TUTOR','RISK_ANALYSIS')),
    input jsonb NOT NULL,
    output jsonb,
    provider text,
    model text,
    status text NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED','PROCESSING','COMPLETED','FAILED','CANCELLED')),
    approved_by uuid REFERENCES users(id),
    approved_at timestamptz,
    error_message text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE consent_records (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid REFERENCES users(id) ON DELETE CASCADE,
    student_id uuid REFERENCES students(id) ON DELETE CASCADE,
    guardian_id uuid REFERENCES guardians(id) ON DELETE CASCADE,
    consent_type text NOT NULL,
    policy_version text NOT NULL,
    granted boolean NOT NULL,
    ip_address inet,
    user_agent text,
    granted_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz
);

CREATE TABLE api_keys (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    key_prefix text NOT NULL,
    secret_hash text NOT NULL,
    scopes text[] NOT NULL DEFAULT '{}',
    last_used_at timestamptz,
    expires_at timestamptz,
    revoked_at timestamptz,
    created_by uuid NOT NULL REFERENCES users(id),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE webhook_endpoints (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    url text NOT NULL,
    secret_hash text NOT NULL,
    subscribed_events text[] NOT NULL,
    active boolean NOT NULL DEFAULT true,
    last_success_at timestamptz,
    last_failure_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_subscription_tenant_status ON tenant_subscriptions(tenant_id, status);
CREATE INDEX idx_crm_leads_tenant_status ON crm_leads(tenant_id, status, created_at DESC);
CREATE INDEX idx_marketplace_offers_status ON marketplace_offers(status, updated_at DESC);
CREATE INDEX idx_marketplace_license_buyer ON marketplace_licenses(buyer_tenant_id, status);
CREATE INDEX idx_ai_jobs_tenant_status ON ai_jobs(tenant_id, status, created_at DESC);
CREATE INDEX idx_consent_student ON consent_records(tenant_id, student_id, consent_type);

DO $$
DECLARE table_name text;
BEGIN
  FOREACH table_name IN ARRAY ARRAY[
    'tenant_subscriptions','crm_leads','marketplace_offers','marketplace_licenses','ai_jobs',
    'consent_records','api_keys','webhook_endpoints'
  ] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
    EXECUTE format(
      'CREATE POLICY tenant_isolation_%I ON %I USING (tenant_id = app_current_tenant() OR app_is_superadmin()) WITH CHECK (tenant_id = app_current_tenant() OR app_is_superadmin())',
      table_name, table_name
    );
  END LOOP;
END $$;

INSERT INTO tenant_subscriptions(tenant_id, plan_id, status, trial_ends_at)
SELECT t.id, t.plan_id, 'ACTIVE', now() + interval '30 days'
FROM tenants t
WHERE t.slug = 'bereano'
AND NOT EXISTS (SELECT 1 FROM tenant_subscriptions s WHERE s.tenant_id = t.id);
