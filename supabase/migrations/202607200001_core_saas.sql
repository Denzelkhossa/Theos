-- Theos Platform: núcleo SaaS multi-tenant para Supabase.
-- Todas as entidades escolares usam school_id e são protegidas por RLS.

create extension if not exists pgcrypto;
create extension if not exists citext;

create or replace function public.set_updated_at()
returns trigger
language plpgsql
security invoker
set search_path = public
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create table if not exists public.plans (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  name text not null,
  description text,
  price_monthly_cents bigint not null default 0 check (price_monthly_cents >= 0),
  price_yearly_cents bigint not null default 0 check (price_yearly_cents >= 0),
  currency char(3) not null default 'USD',
  max_students integer not null default 50 check (max_students >= 0),
  max_staff integer not null default 5 check (max_staff >= 0),
  storage_bytes bigint not null default 1073741824 check (storage_bytes >= 0),
  features jsonb not null default '{}'::jsonb,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.schools (
  id uuid primary key default gen_random_uuid(),
  slug citext not null unique,
  official_name text not null,
  trade_name text,
  country_code char(2) not null,
  city text,
  address_line text,
  institutional_email citext not null,
  phone text,
  website text,
  logo_url text,
  registration_document_url text,
  tax_id text,
  administrative_contact_name text not null,
  administrative_contact_email citext not null,
  domain citext unique,
  subdomain citext unique,
  timezone text not null default 'UTC',
  locale text not null default 'pt',
  currency char(3) not null default 'USD',
  status text not null default 'PENDING_VERIFICATION'
    check (status in ('PENDING_VERIFICATION','TRIAL','ACTIVE','SUSPENDED','CANCELLED','REJECTED')),
  verified_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.platform_admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null,
  phone text,
  avatar_url text,
  locale text not null default 'pt',
  status text not null default 'ACTIVE' check (status in ('ACTIVE','SUSPENDED','DELETED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.roles (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  name text not null,
  scope text not null check (scope in ('PLATFORM','SCHOOL')),
  created_at timestamptz not null default now()
);

create table if not exists public.permissions (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  description text not null,
  created_at timestamptz not null default now()
);

create table if not exists public.role_permissions (
  role_id uuid not null references public.roles(id) on delete cascade,
  permission_id uuid not null references public.permissions(id) on delete cascade,
  primary key (role_id, permission_id)
);

create table if not exists public.school_memberships (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role_code text not null check (role_code in ('SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER','STUDENT','PARENT','FINANCE','SECRETARY')),
  status text not null default 'ACTIVE' check (status in ('INVITED','ACTIVE','SUSPENDED','REMOVED')),
  invited_by uuid references auth.users(id) on delete set null,
  joined_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, user_id)
);

create table if not exists public.school_branding (
  school_id uuid primary key references public.schools(id) on delete cascade,
  app_name text not null,
  logo_url text,
  icon_url text,
  splash_url text,
  primary_color text not null default '#14213D',
  secondary_color text not null default '#D4A017',
  background_color text not null default '#F8FAFF',
  package_name text,
  custom_domain citext,
  android_config jsonb not null default '{}'::jsonb,
  web_config jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create table if not exists public.subscriptions (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  plan_id uuid not null references public.plans(id),
  provider text,
  provider_customer_id text,
  provider_subscription_id text,
  status text not null default 'TRIALING'
    check (status in ('TRIALING','ACTIVE','PAST_DUE','PAUSED','SUSPENDED','CANCELLED','EXPIRED')),
  started_at timestamptz not null default now(),
  current_period_start timestamptz,
  current_period_end timestamptz,
  renews_at timestamptz,
  cancelled_at timestamptz,
  payment_method_summary jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists subscriptions_one_current_per_school
on public.subscriptions(school_id)
where status in ('TRIALING','ACTIVE','PAST_DUE','PAUSED','SUSPENDED');

create table if not exists public.platform_invoices (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  subscription_id uuid references public.subscriptions(id) on delete set null,
  provider text,
  provider_invoice_id text,
  number text not null,
  currency char(3) not null,
  subtotal_cents bigint not null check (subtotal_cents >= 0),
  tax_cents bigint not null default 0 check (tax_cents >= 0),
  total_cents bigint not null check (total_cents >= 0),
  status text not null check (status in ('DRAFT','OPEN','PAID','VOID','UNCOLLECTIBLE','REFUNDED')),
  due_at timestamptz,
  paid_at timestamptz,
  invoice_url text,
  receipt_url text,
  created_at timestamptz not null default now(),
  unique (provider, provider_invoice_id)
);

create table if not exists public.platform_payments (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  invoice_id uuid references public.platform_invoices(id) on delete set null,
  provider text not null,
  provider_transaction_id text,
  amount_cents bigint not null check (amount_cents >= 0),
  currency char(3) not null,
  status text not null check (status in ('PENDING','AUTHORIZED','PAID','FAILED','CANCELLED','REFUNDED','PARTIALLY_REFUNDED')),
  processed_at timestamptz,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  unique (provider, provider_transaction_id)
);

create table if not exists public.school_payment_settings (
  id uuid primary key default gen_random_uuid(),
  school_id uuid not null references public.schools(id) on delete cascade,
  payment_provider text not null,
  provider_account_id text not null,
  currency char(3) not null,
  enabled boolean not null default false,
  configuration jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (school_id, payment_provider, provider_account_id)
);

create table if not exists public.feature_flags (
  id uuid primary key default gen_random_uuid(),
  school_id uuid references public.schools(id) on delete cascade,
  key text not null,
  enabled boolean not null default false,
  value jsonb not null default 'null'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique nulls not distinct (school_id, key)
);

create table if not exists public.audit_logs (
  id bigint generated always as identity primary key,
  school_id uuid references public.schools(id) on delete set null,
  actor_user_id uuid references auth.users(id) on delete set null,
  action text not null,
  entity_type text not null,
  entity_id text,
  old_data jsonb,
  new_data jsonb,
  ip_address inet,
  user_agent text,
  request_id text,
  created_at timestamptz not null default now()
);

create index if not exists idx_memberships_user on public.school_memberships(user_id, status);
create index if not exists idx_memberships_school_role on public.school_memberships(school_id, role_code, status);
create index if not exists idx_subscriptions_school_status on public.subscriptions(school_id, status);
create index if not exists idx_platform_invoices_school on public.platform_invoices(school_id, created_at desc);
create index if not exists idx_audit_school_created on public.audit_logs(school_id, created_at desc);

create trigger plans_set_updated_at before update on public.plans
for each row execute function public.set_updated_at();
create trigger schools_set_updated_at before update on public.schools
for each row execute function public.set_updated_at();
create trigger profiles_set_updated_at before update on public.profiles
for each row execute function public.set_updated_at();
create trigger memberships_set_updated_at before update on public.school_memberships
for each row execute function public.set_updated_at();
create trigger branding_set_updated_at before update on public.school_branding
for each row execute function public.set_updated_at();
create trigger subscriptions_set_updated_at before update on public.subscriptions
for each row execute function public.set_updated_at();
create trigger payment_settings_set_updated_at before update on public.school_payment_settings
for each row execute function public.set_updated_at();
create trigger feature_flags_set_updated_at before update on public.feature_flags
for each row execute function public.set_updated_at();
