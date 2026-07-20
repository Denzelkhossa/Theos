CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS citext;

CREATE OR REPLACE FUNCTION app_current_tenant() RETURNS uuid
LANGUAGE sql STABLE AS $$
    SELECT NULLIF(current_setting('app.tenant_id', true), '')::uuid
$$;

CREATE OR REPLACE FUNCTION app_is_superadmin() RETURNS boolean
LANGUAGE sql STABLE AS $$
    SELECT COALESCE(NULLIF(current_setting('app.is_superadmin', true), '')::boolean, false)
$$;

CREATE TABLE plans (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    code text NOT NULL UNIQUE,
    name text NOT NULL,
    max_students integer NOT NULL,
    max_staff integer NOT NULL,
    monthly_price_cents bigint NOT NULL,
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE tenants (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id uuid REFERENCES plans(id),
    slug citext NOT NULL UNIQUE,
    name text NOT NULL,
    legal_name text,
    tax_id text,
    email citext,
    phone text,
    primary_color text NOT NULL DEFAULT '#14213D',
    secondary_color text NOT NULL DEFAULT '#D4A017',
    logo_url text,
    timezone text NOT NULL DEFAULT 'Africa/Maputo',
    locale text NOT NULL DEFAULT 'pt-MZ',
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('TRIAL','ACTIVE','SUSPENDED','CANCELLED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE campuses (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    code text NOT NULL,
    address jsonb NOT NULL DEFAULT '{}'::jsonb,
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);

CREATE TABLE users (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    email citext NOT NULL,
    password_hash text NOT NULL,
    role text NOT NULL CHECK (role IN ('STUDENT','GUARDIAN','TEACHER','SCHOOL_ADMIN','SCHOOL_OWNER','FINANCE','SECRETARY','SUPER_ADMIN')),
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INVITED','SUSPENDED','DELETED')),
    phone text,
    avatar_url text,
    last_login_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, email)
);

CREATE TABLE refresh_tokens (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash text NOT NULL UNIQUE,
    device_name text,
    ip_address inet,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE guardians (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid REFERENCES users(id) ON DELETE SET NULL,
    name text NOT NULL,
    email citext,
    phone text,
    relationship text,
    financial_responsible boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE students (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid REFERENCES users(id) ON DELETE SET NULL,
    registration_number text NOT NULL,
    full_name text NOT NULL,
    email citext,
    birth_date date,
    gender text,
    document_number text,
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('APPLICANT','ACTIVE','TRANSFERRED','GRADUATED','SUSPENDED','CANCELLED')),
    admission_date date,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, registration_number)
);

CREATE TABLE student_guardians (
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    guardian_id uuid NOT NULL REFERENCES guardians(id) ON DELETE CASCADE,
    relationship text NOT NULL,
    is_primary boolean NOT NULL DEFAULT false,
    can_pick_up boolean NOT NULL DEFAULT false,
    PRIMARY KEY (student_id, guardian_id)
);

CREATE TABLE academic_years (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    year integer NOT NULL,
    starts_on date NOT NULL,
    ends_on date NOT NULL,
    status text NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED','OPEN','CLOSED')),
    evaluation_system jsonb NOT NULL DEFAULT '{"type":"AVERAGE","scaleMax":10,"passingScore":6,"attendanceMinimum":75}'::jsonb,
    UNIQUE (tenant_id, year)
);

CREATE TABLE academic_periods (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    academic_year_id uuid NOT NULL REFERENCES academic_years(id) ON DELETE CASCADE,
    name text NOT NULL,
    sequence integer NOT NULL,
    starts_on date NOT NULL,
    ends_on date NOT NULL,
    status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('PLANNED','OPEN','CLOSED')),
    UNIQUE (tenant_id, academic_year_id, sequence)
);

CREATE TABLE buildings (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    campus_id uuid NOT NULL REFERENCES campuses(id) ON DELETE CASCADE,
    name text NOT NULL,
    code text NOT NULL,
    UNIQUE (tenant_id, campus_id, code)
);

CREATE TABLE rooms (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    building_id uuid REFERENCES buildings(id) ON DELETE SET NULL,
    name text NOT NULL,
    code text NOT NULL,
    capacity integer NOT NULL DEFAULT 40,
    UNIQUE (tenant_id, code)
);

CREATE TABLE shifts (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    starts_at time NOT NULL,
    ends_at time NOT NULL,
    UNIQUE (tenant_id, name)
);

CREATE TABLE grade_levels (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    code text NOT NULL,
    sequence integer NOT NULL,
    active boolean NOT NULL DEFAULT true,
    UNIQUE (tenant_id, code)
);

CREATE TABLE subjects (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    code text NOT NULL,
    description text,
    active boolean NOT NULL DEFAULT true,
    UNIQUE (tenant_id, code)
);

CREATE TABLE curriculum_items (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    academic_year_id uuid NOT NULL REFERENCES academic_years(id) ON DELETE CASCADE,
    grade_level_id uuid NOT NULL REFERENCES grade_levels(id) ON DELETE CASCADE,
    subject_id uuid NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    weekly_hours numeric(5,2) NOT NULL,
    annual_hours numeric(7,2) NOT NULL,
    required boolean NOT NULL DEFAULT true,
    UNIQUE (tenant_id, academic_year_id, grade_level_id, subject_id)
);

CREATE TABLE classes (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    academic_year_id uuid NOT NULL REFERENCES academic_years(id) ON DELETE CASCADE,
    grade_level_id uuid NOT NULL REFERENCES grade_levels(id),
    shift_id uuid NOT NULL REFERENCES shifts(id),
    room_id uuid REFERENCES rooms(id),
    name text NOT NULL,
    code text NOT NULL,
    capacity integer NOT NULL DEFAULT 40,
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PLANNED','ACTIVE','CLOSED','ARCHIVED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, academic_year_id, code)
);

CREATE TABLE teacher_assignments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    teacher_user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    class_id uuid NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id uuid NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    starts_on date,
    ends_on date,
    UNIQUE (tenant_id, teacher_user_id, class_id, subject_id)
);

CREATE TABLE enrollment_contracts (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    guardian_id uuid REFERENCES guardians(id),
    academic_year_id uuid NOT NULL REFERENCES academic_years(id),
    contract_number text NOT NULL,
    status text NOT NULL DEFAULT 'PENDING_SIGNATURE' CHECK (status IN ('PENDING_SIGNATURE','SIGNED','CANCELLED')),
    document_url text,
    signed_at timestamptz,
    signature_ip inet,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, contract_number)
);

CREATE TABLE enrollments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    class_id uuid NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    contract_id uuid REFERENCES enrollment_contracts(id),
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PENDING','ACTIVE','TRANSFERRED','COMPLETED','CANCELLED','BLOCKED')),
    enrolled_at timestamptz NOT NULL DEFAULT now(),
    left_at timestamptz,
    UNIQUE (tenant_id, student_id, class_id)
);

CREATE TABLE attendance_sessions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    class_id uuid NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id uuid REFERENCES subjects(id),
    teacher_user_id uuid NOT NULL REFERENCES users(id),
    session_date date NOT NULL,
    lesson_content text,
    status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','CLOSED','REOPENED')),
    opened_at timestamptz NOT NULL DEFAULT now(),
    closed_at timestamptz
);

CREATE TABLE attendance_records (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    session_id uuid NOT NULL REFERENCES attendance_sessions(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    status text NOT NULL CHECK (status IN ('PRESENT','ABSENT','LATE','EXCUSED')),
    note text,
    marked_by uuid NOT NULL REFERENCES users(id),
    marked_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, session_id, student_id)
);

CREATE TABLE gradebook_entries (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    class_id uuid NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id uuid NOT NULL REFERENCES subjects(id),
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    period_id uuid NOT NULL REFERENCES academic_periods(id),
    assessment_name text NOT NULL,
    score numeric(8,3) NOT NULL,
    max_score numeric(8,3) NOT NULL,
    weight numeric(8,3) NOT NULL DEFAULT 1,
    feedback text,
    created_by uuid NOT NULL REFERENCES users(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE class_diary_entries (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    class_id uuid NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id uuid NOT NULL REFERENCES subjects(id),
    teacher_user_id uuid NOT NULL REFERENCES users(id),
    entry_date date NOT NULL,
    planned_content text,
    taught_content text NOT NULL,
    homework text,
    observations text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE tuition_plans (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name text NOT NULL,
    billing_cycle text NOT NULL CHECK (billing_cycle IN ('MONTHLY','QUARTERLY','SEMESTER','ANNUAL','ONE_TIME')),
    amount_cents bigint NOT NULL,
    installments integer NOT NULL DEFAULT 1,
    sibling_discount_percent numeric(5,2) NOT NULL DEFAULT 0,
    early_payment_discount_percent numeric(5,2) NOT NULL DEFAULT 0,
    late_fee_percent numeric(5,2) NOT NULL DEFAULT 0,
    interest_monthly_percent numeric(5,2) NOT NULL DEFAULT 0,
    active boolean NOT NULL DEFAULT true
);

CREATE TABLE invoices (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id),
    guardian_id uuid REFERENCES guardians(id),
    enrollment_id uuid REFERENCES enrollments(id),
    number text NOT NULL,
    description text NOT NULL,
    amount_cents bigint NOT NULL,
    discount_cents bigint NOT NULL DEFAULT 0,
    fine_cents bigint NOT NULL DEFAULT 0,
    interest_cents bigint NOT NULL DEFAULT 0,
    due_date date NOT NULL,
    status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('DRAFT','OPEN','PAID','OVERDUE','CANCELLED','REFUNDED','NEGOTIATED')),
    pix_copy_paste text,
    boleto_url text,
    gateway text,
    gateway_invoice_id text,
    paid_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, number)
);

CREATE TABLE payments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    invoice_id uuid NOT NULL REFERENCES invoices(id),
    gateway text NOT NULL,
    gateway_payment_id text NOT NULL,
    method text NOT NULL,
    amount_cents bigint NOT NULL,
    status text NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('PENDING','CONFIRMED','FAILED','REFUNDED','CHARGEBACK')),
    paid_at timestamptz,
    raw_payload jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, gateway, gateway_payment_id)
);

CREATE TABLE payment_webhook_events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid REFERENCES tenants(id) ON DELETE CASCADE,
    gateway text NOT NULL,
    gateway_event_id text NOT NULL,
    payload jsonb NOT NULL,
    status text NOT NULL DEFAULT 'RECEIVED',
    processed_at timestamptz,
    error_message text,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (gateway, gateway_event_id)
);

CREATE TABLE courses (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    teacher_user_id uuid REFERENCES users(id),
    title text NOT NULL,
    slug text NOT NULL,
    description text NOT NULL,
    category text NOT NULL,
    price_cents bigint NOT NULL DEFAULT 0,
    status text NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    certificate_enabled boolean NOT NULL DEFAULT true,
    cover_url text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, slug)
);

CREATE TABLE course_modules (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    course_id uuid NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    title text NOT NULL,
    position integer NOT NULL,
    UNIQUE (tenant_id, course_id, position)
);

CREATE TABLE lessons (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    module_id uuid NOT NULL REFERENCES course_modules(id) ON DELETE CASCADE,
    title text NOT NULL,
    lesson_type text NOT NULL CHECK (lesson_type IN ('VIDEO','AUDIO','TEXT','PDF','QUIZ','ASSIGNMENT','LIVE')),
    content jsonb NOT NULL DEFAULT '{}'::jsonb,
    duration_seconds integer NOT NULL DEFAULT 0,
    position integer NOT NULL,
    published boolean NOT NULL DEFAULT false,
    UNIQUE (tenant_id, module_id, position)
);

CREATE TABLE course_enrollments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    course_id uuid NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED','BLOCKED')),
    progress numeric(5,2) NOT NULL DEFAULT 0,
    enrolled_at timestamptz NOT NULL DEFAULT now(),
    completed_at timestamptz,
    UNIQUE (tenant_id, course_id, student_id)
);

CREATE TABLE lesson_progress (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    course_enrollment_id uuid NOT NULL REFERENCES course_enrollments(id) ON DELETE CASCADE,
    lesson_id uuid NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
    watched_seconds integer NOT NULL DEFAULT 0,
    last_position_seconds integer NOT NULL DEFAULT 0,
    completed boolean NOT NULL DEFAULT false,
    completed_at timestamptz,
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, course_enrollment_id, lesson_id)
);

CREATE TABLE certificates (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    course_enrollment_id uuid NOT NULL REFERENCES course_enrollments(id),
    code text NOT NULL,
    pdf_url text,
    issued_at timestamptz NOT NULL DEFAULT now(),
    revoked_at timestamptz,
    UNIQUE (tenant_id, code)
);

CREATE TABLE notifications (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid REFERENCES users(id) ON DELETE CASCADE,
    guardian_id uuid REFERENCES guardians(id) ON DELETE CASCADE,
    channel text NOT NULL CHECK (channel IN ('PUSH','EMAIL','SMS','WHATSAPP','IN_APP')),
    title text NOT NULL,
    message text NOT NULL,
    status text NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED','SENT','FAILED','READ')),
    metadata jsonb NOT NULL DEFAULT '{}'::jsonb,
    scheduled_at timestamptz NOT NULL DEFAULT now(),
    sent_at timestamptz,
    error_message text,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE audit_logs (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid REFERENCES tenants(id) ON DELETE CASCADE,
    actor_user_id uuid REFERENCES users(id) ON DELETE SET NULL,
    action text NOT NULL,
    entity_type text NOT NULL,
    entity_id text,
    before_data jsonb,
    after_data jsonb,
    ip_address inet,
    user_agent text,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE sync_operations (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id),
    client_operation_id text NOT NULL,
    entity_type text NOT NULL,
    entity_id text NOT NULL,
    operation text NOT NULL,
    payload jsonb NOT NULL,
    client_updated_at bigint NOT NULL,
    status text NOT NULL,
    error_code text,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, user_id, client_operation_id)
);

CREATE TABLE sync_changes (
    id bigserial PRIMARY KEY,
    tenant_id uuid NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    entity_type text NOT NULL,
    entity_id text NOT NULL,
    operation text NOT NULL,
    payload jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_tenant_role ON users(tenant_id, role, status);
CREATE INDEX idx_students_tenant_name ON students(tenant_id, full_name);
CREATE INDEX idx_classes_tenant_year ON classes(tenant_id, academic_year_id, status);
CREATE INDEX idx_enrollments_tenant_student ON enrollments(tenant_id, student_id, status);
CREATE INDEX idx_attendance_session_class_date ON attendance_sessions(tenant_id, class_id, session_date);
CREATE INDEX idx_gradebook_student_period ON gradebook_entries(tenant_id, student_id, period_id);
CREATE INDEX idx_invoices_tenant_status_due ON invoices(tenant_id, status, due_date);
CREATE INDEX idx_notifications_queue ON notifications(status, scheduled_at);
CREATE INDEX idx_audit_tenant_time ON audit_logs(tenant_id, created_at DESC);
CREATE INDEX idx_sync_changes_tenant_id ON sync_changes(tenant_id, id);

DO $$
DECLARE table_name text;
BEGIN
  FOREACH table_name IN ARRAY ARRAY[
    'campuses','users','refresh_tokens','guardians','students','student_guardians',
    'academic_years','academic_periods','buildings','rooms','shifts','grade_levels','subjects',
    'curriculum_items','classes','teacher_assignments','enrollment_contracts','enrollments',
    'attendance_sessions','attendance_records','gradebook_entries','class_diary_entries',
    'tuition_plans','invoices','payments','courses','course_modules','lessons','course_enrollments',
    'lesson_progress','certificates','notifications','sync_operations','sync_changes'
  ] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', table_name);
    EXECUTE format(
      'CREATE POLICY tenant_isolation_%I ON %I USING (tenant_id = app_current_tenant() OR app_is_superadmin()) WITH CHECK (tenant_id = app_current_tenant() OR app_is_superadmin())',
      table_name, table_name
    );
  END LOOP;
END $$;

INSERT INTO plans(code, name, max_students, max_staff, monthly_price_cents) VALUES
('STARTER', 'Starter', 100, 10, 14900),
('GROWTH', 'Growth', 1000, 80, 49900),
('ENTERPRISE', 'Enterprise', 1000000, 1000000, 0)
ON CONFLICT DO NOTHING;

WITH new_tenant AS (
  INSERT INTO tenants(plan_id, slug, name, legal_name, email, phone, status)
  SELECT id, 'bereano', 'Instituto Teológico Bereano', 'Instituto Teológico Bereano', 'admin@bereano.demo', '+258 84 000 0000', 'ACTIVE'
  FROM plans WHERE code = 'GROWTH'
  ON CONFLICT (slug) DO UPDATE SET updated_at = now()
  RETURNING id
), tenant_row AS (
  SELECT id FROM new_tenant
  UNION ALL SELECT id FROM tenants WHERE slug = 'bereano' LIMIT 1
), demo_users AS (
  INSERT INTO users(tenant_id, name, email, password_hash, role, status)
  SELECT id, 'Administrador Bereano', 'admin@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'SCHOOL_ADMIN', 'ACTIVE' FROM tenant_row
  UNION ALL
  SELECT id, 'Professor Bereano', 'professor@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'TEACHER', 'ACTIVE' FROM tenant_row
  UNION ALL
  SELECT id, 'Aluno Bereano', 'aluno@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'STUDENT', 'ACTIVE' FROM tenant_row
  ON CONFLICT (tenant_id, email) DO NOTHING
  RETURNING id, tenant_id, name, email, role
), campus_row AS (
  INSERT INTO campuses(tenant_id, name, code)
  SELECT id, 'Campus Principal', 'MAIN' FROM tenant_row
  ON CONFLICT (tenant_id, code) DO UPDATE SET name = excluded.name
  RETURNING id, tenant_id
), year_row AS (
  INSERT INTO academic_years(tenant_id, name, year, starts_on, ends_on, status)
  SELECT id, 'Ano Letivo 2026', 2026, '2026-01-15', '2026-12-15', 'OPEN' FROM tenant_row
  ON CONFLICT (tenant_id, year) DO UPDATE SET status = 'OPEN'
  RETURNING id, tenant_id
), level_row AS (
  INSERT INTO grade_levels(tenant_id, name, code, sequence)
  SELECT id, 'Teologia Básica', 'TB1', 1 FROM tenant_row
  ON CONFLICT (tenant_id, code) DO UPDATE SET name = excluded.name
  RETURNING id, tenant_id
), shift_row AS (
  INSERT INTO shifts(tenant_id, name, starts_at, ends_at)
  SELECT id, 'Noturno', '18:00', '21:30' FROM tenant_row
  ON CONFLICT (tenant_id, name) DO UPDATE SET starts_at = excluded.starts_at
  RETURNING id, tenant_id
), subject_row AS (
  INSERT INTO subjects(tenant_id, name, code, description)
  SELECT id, 'Introdução à Teologia', 'TEO101', 'Fundamentos da reflexão teológica.' FROM tenant_row
  ON CONFLICT (tenant_id, code) DO UPDATE SET name = excluded.name
  RETURNING id, tenant_id
), class_row AS (
  INSERT INTO classes(tenant_id, academic_year_id, grade_level_id, shift_id, name, code, capacity)
  SELECT y.tenant_id, y.id, l.id, s.id, 'Turma A — Teologia Básica', 'TB1-A', 40
  FROM year_row y JOIN level_row l ON l.tenant_id = y.tenant_id JOIN shift_row s ON s.tenant_id = y.tenant_id
  ON CONFLICT (tenant_id, academic_year_id, code) DO UPDATE SET status='ACTIVE'
  RETURNING id, tenant_id
), student_user AS (
  SELECT id, tenant_id, name, email FROM users WHERE email='aluno@bereano.demo'
), student_row AS (
  INSERT INTO students(tenant_id, user_id, registration_number, full_name, email, status, admission_date)
  SELECT tenant_id, id, '2026-0001', name, email, 'ACTIVE', '2026-01-15' FROM student_user
  ON CONFLICT (tenant_id, registration_number) DO UPDATE SET user_id=excluded.user_id
  RETURNING id, tenant_id
)
INSERT INTO enrollments(tenant_id, student_id, class_id, status)
SELECT s.tenant_id, s.id, c.id, 'ACTIVE' FROM student_row s JOIN class_row c ON c.tenant_id=s.tenant_id
ON CONFLICT (tenant_id, student_id, class_id) DO NOTHING;
