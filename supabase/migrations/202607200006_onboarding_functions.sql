-- Funções transacionais de onboarding. A validação de CAPTCHA e documentos deve
-- ocorrer na Edge Function antes de chamar estas funções.

create or replace function public.create_school_for_current_user(
  p_slug text,
  p_official_name text,
  p_trade_name text,
  p_country_code char(2),
  p_city text,
  p_address_line text,
  p_institutional_email text,
  p_phone text,
  p_website text,
  p_tax_id text,
  p_administrative_contact_name text,
  p_administrative_contact_email text,
  p_plan_code text default 'FREE'
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  actor_id uuid := auth.uid();
  school_id uuid;
  selected_plan_id uuid;
begin
  if actor_id is null then
    raise exception 'AUTH_REQUIRED' using errcode = '28000';
  end if;

  if length(trim(p_slug)) < 3 or p_slug !~ '^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$' then
    raise exception 'INVALID_SLUG' using errcode = '22023';
  end if;

  select id into selected_plan_id from public.plans where code = upper(p_plan_code) and active = true;
  if selected_plan_id is null then
    raise exception 'PLAN_NOT_FOUND' using errcode = '22023';
  end if;

  insert into public.schools (
    slug, official_name, trade_name, country_code, city, address_line,
    institutional_email, phone, website, tax_id,
    administrative_contact_name, administrative_contact_email,
    status
  ) values (
    lower(trim(p_slug)), trim(p_official_name), nullif(trim(p_trade_name), ''), upper(p_country_code),
    nullif(trim(p_city), ''), nullif(trim(p_address_line), ''), p_institutional_email::citext,
    nullif(trim(p_phone), ''), nullif(trim(p_website), ''), nullif(trim(p_tax_id), ''),
    trim(p_administrative_contact_name), p_administrative_contact_email::citext,
    'PENDING_VERIFICATION'
  ) returning id into school_id;

  insert into public.school_branding (school_id, app_name)
  values (school_id, coalesce(nullif(trim(p_trade_name), ''), trim(p_official_name)));

  insert into public.school_memberships (school_id, user_id, role_code, status, joined_at)
  values (school_id, actor_id, 'SCHOOL_OWNER', 'ACTIVE', now());

  insert into public.subscriptions (
    school_id, plan_id, status, started_at, current_period_start, current_period_end, renews_at
  ) values (
    school_id, selected_plan_id, case when upper(p_plan_code) = 'FREE' then 'ACTIVE' else 'TRIALING' end,
    now(), now(), now() + interval '30 days', now() + interval '30 days'
  );

  insert into public.audit_logs (school_id, actor_user_id, action, entity_type, entity_id, new_data)
  values (school_id, actor_id, 'CREATE_SCHOOL', 'schools', school_id::text,
          jsonb_build_object('slug', lower(trim(p_slug)), 'plan', upper(p_plan_code)));

  return school_id;
end;
$$;

revoke all on function public.create_school_for_current_user(text,text,text,char,text,text,text,text,text,text,text,text,text) from public;
grant execute on function public.create_school_for_current_user(text,text,text,char,text,text,text,text,text,text,text,text,text) to authenticated;

create or replace function public.submit_application(
  p_school_id uuid,
  p_student_name text,
  p_birth_date date,
  p_guardian_name text,
  p_guardian_email text,
  p_guardian_phone text,
  p_desired_course text,
  p_desired_class_id uuid default null,
  p_documents jsonb default '[]'::jsonb
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  actor_id uuid := auth.uid();
  application_id uuid;
begin
  if actor_id is null then
    raise exception 'AUTH_REQUIRED' using errcode = '28000';
  end if;

  if not exists (select 1 from public.schools where id = p_school_id and status in ('TRIAL','ACTIVE')) then
    raise exception 'SCHOOL_NOT_AVAILABLE' using errcode = '22023';
  end if;

  insert into public.applications (
    school_id, applicant_user_id, student_name, birth_date, guardian_name,
    guardian_email, guardian_phone, desired_course, desired_class_id, documents, status
  ) values (
    p_school_id, actor_id, trim(p_student_name), p_birth_date, nullif(trim(p_guardian_name), ''),
    nullif(trim(p_guardian_email), '')::citext, nullif(trim(p_guardian_phone), ''),
    nullif(trim(p_desired_course), ''), p_desired_class_id, coalesce(p_documents, '[]'::jsonb), 'PENDING'
  ) returning id into application_id;

  return application_id;
end;
$$;

revoke all on function public.submit_application(uuid,text,date,text,text,text,text,uuid,jsonb) from public;
grant execute on function public.submit_application(uuid,text,date,text,text,text,text,uuid,jsonb) to authenticated;
