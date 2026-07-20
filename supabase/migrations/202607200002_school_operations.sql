-- Theos Platform: operações escolares, financeiro, LMS e comunicação.

create table if not exists public.campuses (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  name text not null,
  code text not null,
  address jsonb not null default '{}'::jsonb,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, code)
);

create table if not exists public.academic_years (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  name text not null,
  starts_on date not null,
  ends_on date not null,
  status text not null default 'PLANNED' check (status in ('PLANNED','ACTIVE','CLOSED','ARCHIVED')),
  evaluation_config jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (ends_on >= starts_on),
  unique (school_id, name)
);

create table if not exists public.academic_terms (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  academic_year_id uuid not null references public.academic_years(id) on delete cascade,
  name text not null,
  sequence integer not null,
  starts_on date not null,
  ends_on date not null,
  status text not null default 'PLANNED' check (status in ('PLANNED','ACTIVE','CLOSED')),
  unique (school_id, academic_year_id, sequence)
);

create table if not exists public.students (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  user_id uuid references auth.users(id) on delete set null,
  registration_number text not null,
  full_name text not null,
  birth_date date,
  gender text,
  document_number text,
  email citext,
  phone text,
  status text not null default 'ACTIVE' check (status in ('APPLICANT','ACTIVE','TRANSFERRED','GRADUATED','SUSPENDED','CANCELLED')),
  admission_date date,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, registration_number)
);

create table if not exists public.teachers (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  user_id uuid references auth.users(id) on delete set null,
  employee_number text,
  full_name text not null,
  email citext,
  phone text,
  qualifications jsonb not null default '[]'::jsonb,
  status text not null default 'ACTIVE' check (status in ('ACTIVE','ON_LEAVE','SUSPENDED','LEFT')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, employee_number)
);

create table if not exists public.guardians (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  user_id uuid references auth.users(id) on delete set null,
  full_name text not null,
  relationship text,
  email citext,
  phone text,
  financial_responsible boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.student_guardians (
  school_id uuid not null references public.schools(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  guardian_id uuid not null references public.guardians(id) on delete cascade,
  can_pick_up boolean not null default false,
  receives_notifications boolean not null default true,
  primary key (student_id, guardian_id)
);

create table if not exists public.subjects (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  code text not null,
  name text not null,
  description text,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, code)
);

create table if not exists public.classes (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  campus_id uuid references public.campuses(id) on delete set null,
  academic_year_id uuid not null references public.academic_years(id) on delete cascade,
  name text not null,
  code text not null,
  grade_level text,
  shift text,
  room text,
  capacity integer not null default 40 check (capacity > 0),
  status text not null default 'ACTIVE' check (status in ('PLANNED','ACTIVE','CLOSED','ARCHIVED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, academic_year_id, code)
);

create table if not exists public.teacher_assignments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  teacher_id uuid not null references public.teachers(id) on delete cascade,
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  starts_on date,
  ends_on date,
  unique (school_id, teacher_id, class_id, subject_id)
);

create table if not exists public.enrollments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  class_id uuid not null references public.classes(id) on delete cascade,
  status text not null default 'ACTIVE' check (status in ('PENDING','ACTIVE','TRANSFERRED','COMPLETED','CANCELLED','BLOCKED')),
  enrolled_at timestamptz not null default now(),
  left_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, student_id, class_id)
);

create table if not exists public.applications (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  applicant_user_id uuid references auth.users(id) on delete set null,
  student_name text not null,
  birth_date date,
  guardian_name text,
  guardian_email citext,
  guardian_phone text,
  desired_course text,
  desired_class_id uuid references public.classes(id) on delete set null,
  documents jsonb not null default '[]'::jsonb,
  enrollment_payment_id uuid,
  status text not null default 'PENDING' check (status in ('PENDING','UNDER_REVIEW','APPROVED','REJECTED','ENROLLED','CANCELLED')),
  notes text,
  submitted_at timestamptz not null default now(),
  reviewed_by uuid references auth.users(id) on delete set null,
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.attendance_sessions (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid references public.subjects(id) on delete set null,
  teacher_id uuid references public.teachers(id) on delete set null,
  session_date date not null,
  starts_at time,
  ends_at time,
  status text not null default 'OPEN' check (status in ('OPEN','CLOSED','CANCELLED')),
  content_summary text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, class_id, subject_id, session_date, starts_at)
);

create table if not exists public.attendance_records (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  session_id uuid not null references public.attendance_sessions(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  status text not null check (status in ('PRESENT','ABSENT','LATE','EXCUSED')),
  note text,
  marked_by uuid references auth.users(id) on delete set null,
  marked_at timestamptz not null default now(),
  unique (session_id, student_id)
);

create table if not exists public.assessments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  term_id uuid references public.academic_terms(id) on delete set null,
  title text not null,
  max_score numeric(8,2) not null check (max_score > 0),
  weight numeric(8,4) not null default 1 check (weight > 0),
  due_at timestamptz,
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.grades (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  assessment_id uuid not null references public.assessments(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  score numeric(8,2) not null check (score >= 0),
  feedback text,
  graded_by uuid references auth.users(id) on delete set null,
  graded_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (assessment_id, student_id)
);

create table if not exists public.courses (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  title text not null,
  slug text not null,
  subtitle text,
  description text,
  cover_url text,
  price_cents bigint not null default 0 check (price_cents >= 0),
  currency char(3) not null default 'USD',
  status text not null default 'DRAFT' check (status in ('DRAFT','REVIEW','PUBLISHED','ARCHIVED')),
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, slug)
);

create table if not exists public.course_modules (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  course_id uuid not null references public.courses(id) on delete cascade,
  title text not null,
  position integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.lessons (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  module_id uuid not null references public.course_modules(id) on delete cascade,
  title text not null,
  lesson_type text not null check (lesson_type in ('VIDEO','AUDIO','TEXT','QUIZ','ASSIGNMENT','LIVE')),
  content jsonb not null default '{}'::jsonb,
  position integer not null default 0,
  duration_seconds integer not null default 0,
  published boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.course_enrollments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  course_id uuid not null references public.courses(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  status text not null default 'ACTIVE' check (status in ('PENDING','ACTIVE','COMPLETED','CANCELLED','BLOCKED')),
  progress_percent numeric(5,2) not null default 0 check (progress_percent between 0 and 100),
  enrolled_at timestamptz not null default now(),
  completed_at timestamptz,
  unique (course_id, student_id)
);

create table if not exists public.lesson_progress (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  course_enrollment_id uuid not null references public.course_enrollments(id) on delete cascade,
  lesson_id uuid not null references public.lessons(id) on delete cascade,
  watched_seconds integer not null default 0,
  completed boolean not null default false,
  completed_at timestamptz,
  updated_at timestamptz not null default now(),
  unique (course_enrollment_id, lesson_id)
);

create table if not exists public.student_invoices (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  number text not null,
  description text not null,
  currency char(3) not null,
  subtotal_cents bigint not null check (subtotal_cents >= 0),
  discount_cents bigint not null default 0 check (discount_cents >= 0),
  penalty_cents bigint not null default 0 check (penalty_cents >= 0),
  total_cents bigint not null check (total_cents >= 0),
  due_at timestamptz not null,
  status text not null default 'OPEN' check (status in ('DRAFT','OPEN','PARTIALLY_PAID','PAID','OVERDUE','CANCELLED','REFUNDED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, number)
);

create table if not exists public.student_payments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  invoice_id uuid not null references public.student_invoices(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  provider text not null,
  provider_transaction_id text,
  amount_cents bigint not null check (amount_cents > 0),
  currency char(3) not null,
  status text not null check (status in ('PENDING','AUTHORIZED','PAID','FAILED','CANCELLED','REFUNDED')),
  paid_at timestamptz,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  unique (provider, provider_transaction_id)
);

alter table public.applications
  add constraint applications_payment_fk
  foreign key (enrollment_payment_id) references public.student_payments(id) on delete set null;

create table if not exists public.receipts (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  payment_id uuid not null unique references public.student_payments(id) on delete cascade,
  number text not null,
  issued_at timestamptz not null default now(),
  document_url text,
  unique (school_id, number)
);

create table if not exists public.documents (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  owner_user_id uuid references auth.users(id) on delete set null,
  student_id uuid references public.students(id) on delete cascade,
  application_id uuid references public.applications(id) on delete cascade,
  document_type text not null,
  storage_path text not null,
  file_name text not null,
  mime_type text,
  size_bytes bigint,
  status text not null default 'UPLOADED' check (status in ('UPLOADED','VERIFIED','REJECTED','DELETED')),
  created_at timestamptz not null default now()
);

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  user_id uuid references auth.users(id) on delete cascade,
  channel text not null default 'IN_APP' check (channel in ('IN_APP','EMAIL','SMS','PUSH','WHATSAPP')),
  title text not null,
  body text not null,
  data jsonb not null default '{}'::jsonb,
  status text not null default 'QUEUED' check (status in ('QUEUED','SENT','DELIVERED','READ','FAILED','CANCELLED')),
  scheduled_at timestamptz,
  sent_at timestamptz,
  read_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.calendar_events (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  title text not null,
  description text,
  event_type text not null default 'GENERAL',
  starts_at timestamptz not null,
  ends_at timestamptz not null,
  audience jsonb not null default '{}'::jsonb,
  location text,
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (ends_at >= starts_at)
);

create index if not exists idx_students_school_name on public.students(school_id, full_name);
create index if not exists idx_classes_school_year on public.classes(school_id, academic_year_id, status);
create index if not exists idx_applications_school_status on public.applications(school_id, status, submitted_at desc);
create index if not exists idx_attendance_session_class_date on public.attendance_sessions(school_id, class_id, session_date desc);
create index if not exists idx_grades_student on public.grades(school_id, student_id, graded_at desc);
create index if not exists idx_courses_school_status on public.courses(school_id, status, updated_at desc);
create index if not exists idx_student_invoices_status on public.student_invoices(school_id, status, due_at);
create index if not exists idx_notifications_user on public.notifications(user_id, status, created_at desc);
create index if not exists idx_calendar_school_start on public.calendar_events(school_id, starts_at);

-- Atualização automática.
do $$
declare t text;
begin
  foreach t in array array[
    'campuses','academic_years','students','teachers','guardians','subjects','classes',
    'enrollments','applications','attendance_sessions','assessments','grades','courses',
    'course_modules','lessons','lesson_progress','student_invoices','calendar_events'
  ] loop
    execute format('drop trigger if exists %I_set_updated_at on public.%I', t, t);
    execute format('create trigger %I_set_updated_at before update on public.%I for each row execute function public.set_updated_at()', t, t);
  end loop;
end $$;
