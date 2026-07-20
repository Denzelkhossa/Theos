-- RLS e funções de autorização. O service_role do Supabase ignora RLS;
-- nunca exponha a service role ao browser ou ao Android.

create or replace function public.is_platform_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.platform_admins pa where pa.user_id = auth.uid()
  );
$$;

create or replace function public.has_school_role(target_school_id uuid, allowed_roles text[])
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.school_memberships sm
    where sm.school_id = target_school_id
      and sm.user_id = auth.uid()
      and sm.status = 'ACTIVE'
      and sm.role_code = any(allowed_roles)
  );
$$;

create or replace function public.can_access_school(target_school_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select public.is_platform_admin() or exists (
    select 1
    from public.school_memberships sm
    where sm.school_id = target_school_id
      and sm.user_id = auth.uid()
      and sm.status = 'ACTIVE'
  );
$$;

create or replace function public.current_student_id(target_school_id uuid)
returns uuid
language sql
stable
security definer
set search_path = public
as $$
  select s.id
  from public.students s
  where s.school_id = target_school_id and s.user_id = auth.uid()
  limit 1;
$$;

create or replace function public.current_guardian_id(target_school_id uuid)
returns uuid
language sql
stable
security definer
set search_path = public
as $$
  select g.id
  from public.guardians g
  where g.school_id = target_school_id and g.user_id = auth.uid()
  limit 1;
$$;

create or replace function public.guardian_can_access_student(target_school_id uuid, target_student_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.student_guardians sg
    join public.guardians g on g.id = sg.guardian_id
    where sg.school_id = target_school_id
      and sg.student_id = target_student_id
      and g.user_id = auth.uid()
  );
$$;

revoke all on function public.is_platform_admin() from public;
revoke all on function public.has_school_role(uuid, text[]) from public;
revoke all on function public.can_access_school(uuid) from public;
revoke all on function public.current_student_id(uuid) from public;
revoke all on function public.current_guardian_id(uuid) from public;
revoke all on function public.guardian_can_access_student(uuid, uuid) from public;
grant execute on function public.is_platform_admin() to authenticated;
grant execute on function public.has_school_role(uuid, text[]) to authenticated;
grant execute on function public.can_access_school(uuid) to authenticated;
grant execute on function public.current_student_id(uuid) to authenticated;
grant execute on function public.current_guardian_id(uuid) to authenticated;
grant execute on function public.guardian_can_access_student(uuid, uuid) to authenticated;

-- Ativa e força RLS nas tabelas de domínio.
do $$
declare t text;
begin
  foreach t in array array[
    'plans','schools','platform_admins','profiles','roles','permissions','role_permissions',
    'school_memberships','school_branding','subscriptions','platform_invoices','platform_payments',
    'school_payment_settings','feature_flags','audit_logs','campuses','academic_years','academic_terms',
    'students','teachers','guardians','student_guardians','subjects','classes','teacher_assignments',
    'enrollments','applications','attendance_sessions','attendance_records','assessments','grades',
    'courses','course_modules','lessons','course_enrollments','lesson_progress','student_invoices',
    'student_payments','receipts','documents','notifications','calendar_events'
  ] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('alter table public.%I force row level security', t);
  end loop;
end $$;

-- Planos: catálogo público; alteração somente pela plataforma.
create policy plans_public_read on public.plans for select using (active or public.is_platform_admin());
create policy plans_platform_write on public.plans for all
using (public.is_platform_admin()) with check (public.is_platform_admin());

-- Escolas e marca.
create policy schools_member_read on public.schools for select
using (public.can_access_school(id));
create policy schools_platform_insert on public.schools for insert
with check (public.is_platform_admin());
create policy schools_admin_update on public.schools for update
using (public.is_platform_admin() or public.has_school_role(id, array['SCHOOL_OWNER','SCHOOL_ADMIN']))
with check (public.is_platform_admin() or public.has_school_role(id, array['SCHOOL_OWNER','SCHOOL_ADMIN']));
create policy schools_platform_delete on public.schools for delete using (public.is_platform_admin());

create policy branding_member_read on public.school_branding for select
using (public.can_access_school(school_id));
create policy branding_admin_write on public.school_branding for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN']));

-- Perfis e membros.
create policy profiles_self_read on public.profiles for select using (id = auth.uid());
create policy profiles_school_admin_read on public.profiles for select using (
  public.is_platform_admin() or exists (
    select 1 from public.school_memberships target
    join public.school_memberships actor on actor.school_id = target.school_id
    where target.user_id = profiles.id
      and actor.user_id = auth.uid()
      and actor.status = 'ACTIVE'
      and actor.role_code in ('SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY')
  )
);
create policy profiles_self_insert on public.profiles for insert with check (id = auth.uid());
create policy profiles_self_update on public.profiles for update using (id = auth.uid()) with check (id = auth.uid());
create policy profiles_platform_delete on public.profiles for delete using (public.is_platform_admin());

create policy platform_admins_platform_only on public.platform_admins for all
using (public.is_platform_admin()) with check (public.is_platform_admin());
create policy roles_authenticated_read on public.roles for select to authenticated using (true);
create policy permissions_authenticated_read on public.permissions for select to authenticated using (true);
create policy role_permissions_authenticated_read on public.role_permissions for select to authenticated using (true);
create policy roles_platform_write on public.roles for all using (public.is_platform_admin()) with check (public.is_platform_admin());
create policy permissions_platform_write on public.permissions for all using (public.is_platform_admin()) with check (public.is_platform_admin());
create policy role_permissions_platform_write on public.role_permissions for all using (public.is_platform_admin()) with check (public.is_platform_admin());

create policy memberships_self_or_admin_read on public.school_memberships for select using (
  user_id = auth.uid() or public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
);
create policy memberships_admin_insert on public.school_memberships for insert with check (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);
create policy memberships_admin_update on public.school_memberships for update using (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN'])
) with check (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);
create policy memberships_admin_delete on public.school_memberships for delete using (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);

-- Assinaturas, faturamento SaaS e configurações de pagamento.
do $$
declare t text;
begin
  foreach t in array array['subscriptions','platform_invoices','platform_payments'] loop
    execute format(
      'create policy %I_admin_read on public.%I for select using (public.is_platform_admin() or public.has_school_role(school_id, array[''SCHOOL_OWNER'',''SCHOOL_ADMIN'',''FINANCE'']))', t, t
    );
    execute format(
      'create policy %I_platform_write on public.%I for all using (public.is_platform_admin()) with check (public.is_platform_admin())', t, t
    );
  end loop;
end $$;

create policy school_payment_settings_admin_read on public.school_payment_settings for select using (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE'])
);
create policy school_payment_settings_admin_write on public.school_payment_settings for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE']));

create policy feature_flags_member_read on public.feature_flags for select using (
  school_id is null or public.can_access_school(school_id)
);
create policy feature_flags_platform_write on public.feature_flags for all
using (public.is_platform_admin()) with check (public.is_platform_admin());
create policy audit_admin_read on public.audit_logs for select using (
  public.is_platform_admin() or (school_id is not null and public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN']))
);
-- Escrita de auditoria deve ocorrer por trigger/Edge Function/service role.

-- Tabelas escolares de referência: todos os membros leem; equipe autorizada escreve.
do $$
declare t text;
begin
  foreach t in array array['campuses','academic_years','academic_terms','subjects','classes'] loop
    execute format('create policy %I_member_read on public.%I for select using (public.can_access_school(school_id))', t, t);
    execute format(
      'create policy %I_staff_write on public.%I for all using (public.is_platform_admin() or public.has_school_role(school_id, array[''SCHOOL_OWNER'',''SCHOOL_ADMIN'',''SECRETARY'',''TEACHER''])) with check (public.is_platform_admin() or public.has_school_role(school_id, array[''SCHOOL_OWNER'',''SCHOOL_ADMIN'',''SECRETARY'',''TEACHER'']))', t, t
    );
  end loop;
end $$;

-- Alunos: equipe, o próprio aluno e seus responsáveis.
create policy students_scoped_read on public.students for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','FINANCE','TEACHER'])
  or user_id = auth.uid()
  or public.guardian_can_access_student(school_id, id)
);
create policy students_admin_write on public.students for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy teachers_school_read on public.teachers for select using (public.can_access_school(school_id));
create policy teachers_admin_write on public.teachers for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy guardians_scoped_read on public.guardians for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','FINANCE','TEACHER'])
  or user_id = auth.uid()
);
create policy guardians_admin_write on public.guardians for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy student_guardians_scoped_read on public.student_guardians for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER'])
  or student_id = public.current_student_id(school_id)
  or guardian_id = public.current_guardian_id(school_id)
);
create policy student_guardians_admin_write on public.student_guardians for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy assignments_member_read on public.teacher_assignments for select using (public.can_access_school(school_id));
create policy assignments_admin_write on public.teacher_assignments for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy enrollments_scoped_read on public.enrollments for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','FINANCE','TEACHER'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
create policy enrollments_admin_write on public.enrollments for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

-- Candidaturas: candidato autenticado vê a sua; escola analisa.
create policy applications_scoped_read on public.applications for select using (
  public.is_platform_admin()
  or applicant_user_id = auth.uid()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','FINANCE'])
);
create policy applications_self_insert on public.applications for insert to authenticated
with check (applicant_user_id = auth.uid());
create policy applications_admin_update on public.applications for update using (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
) with check (
  public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
);

-- Presença e notas.
create policy attendance_sessions_member_read on public.attendance_sessions for select using (public.can_access_school(school_id));
create policy attendance_sessions_teacher_write on public.attendance_sessions for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']));

create policy attendance_records_scoped_read on public.attendance_records for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
create policy attendance_records_teacher_write on public.attendance_records for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']));

create policy assessments_member_read on public.assessments for select using (public.can_access_school(school_id));
create policy assessments_teacher_write on public.assessments for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']));

create policy grades_scoped_read on public.grades for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
create policy grades_teacher_write on public.grades for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']));

-- LMS.
create policy courses_member_read on public.courses for select using (
  public.can_access_school(school_id) and (status = 'PUBLISHED' or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']))
);
create policy courses_teacher_write on public.courses for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER']));

do $$
declare t text;
begin
  foreach t in array array['course_modules','lessons'] loop
    execute format('create policy %I_member_read on public.%I for select using (public.can_access_school(school_id))', t, t);
    execute format(
      'create policy %I_teacher_write on public.%I for all using (public.is_platform_admin() or public.has_school_role(school_id, array[''SCHOOL_OWNER'',''SCHOOL_ADMIN'',''TEACHER''])) with check (public.is_platform_admin() or public.has_school_role(school_id, array[''SCHOOL_OWNER'',''SCHOOL_ADMIN'',''TEACHER'']))', t, t
    );
  end loop;
end $$;

create policy course_enrollments_scoped_read on public.course_enrollments for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
create policy course_enrollments_staff_write on public.course_enrollments for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']));

create policy lesson_progress_scoped_read on public.lesson_progress for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
  or exists (
    select 1 from public.course_enrollments ce
    where ce.id = lesson_progress.course_enrollment_id
      and (ce.student_id = public.current_student_id(school_id) or public.guardian_can_access_student(school_id, ce.student_id))
  )
);
create policy lesson_progress_student_write on public.lesson_progress for all
using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
  or exists (
    select 1 from public.course_enrollments ce
    where ce.id = lesson_progress.course_enrollment_id
      and ce.student_id = public.current_student_id(school_id)
  )
) with check (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
  or exists (
    select 1 from public.course_enrollments ce
    where ce.id = lesson_progress.course_enrollment_id
      and ce.student_id = public.current_student_id(school_id)
  )
);

-- Financeiro escolar.
create policy student_invoices_scoped_read on public.student_invoices for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','FINANCE'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
create policy student_invoices_finance_write on public.student_invoices for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE']));

create policy student_payments_scoped_read on public.student_payments for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE'])
  or student_id = public.current_student_id(school_id)
  or public.guardian_can_access_student(school_id, student_id)
);
-- Criação/atualização de pagamento somente por Edge Function/backend com service role.

create policy receipts_scoped_read on public.receipts for select using (
  public.is_platform_admin()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','FINANCE'])
  or exists (
    select 1 from public.student_payments p
    where p.id = receipts.payment_id
      and (p.student_id = public.current_student_id(school_id) or public.guardian_can_access_student(school_id, p.student_id))
  )
);

-- Documentos, notificações e calendário.
create policy documents_scoped_read on public.documents for select using (
  public.is_platform_admin()
  or owner_user_id = auth.uid()
  or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
  or (student_id is not null and (student_id = public.current_student_id(school_id) or public.guardian_can_access_student(school_id, student_id)))
);
create policy documents_owner_insert on public.documents for insert to authenticated
with check (owner_user_id = auth.uid() and public.can_access_school(school_id));
create policy documents_admin_write on public.documents for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY']));

create policy notifications_owner_read on public.notifications for select using (
  user_id = auth.uid() or public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);
create policy notifications_owner_update on public.notifications for update
using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy calendar_member_read on public.calendar_events for select using (public.can_access_school(school_id));
create policy calendar_staff_write on public.calendar_events for all
using (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']))
with check (public.is_platform_admin() or public.has_school_role(school_id, array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER']));

-- Diretório público de escolas: retorna somente dados de descoberta, nunca dados fiscais.
create or replace function public.list_public_schools(search_text text default null)
returns table (
  id uuid,
  slug citext,
  official_name text,
  trade_name text,
  city text,
  country_code char(2),
  logo_url text,
  primary_color text,
  secondary_color text
)
language sql
stable
security definer
set search_path = public
as $$
  select s.id, s.slug, s.official_name, s.trade_name, s.city, s.country_code, s.logo_url,
         coalesce(b.primary_color, '#14213D'), coalesce(b.secondary_color, '#D4A017')
  from public.schools s
  left join public.school_branding b on b.school_id = s.id
  where s.status in ('TRIAL','ACTIVE')
    and (search_text is null or s.official_name ilike '%' || search_text || '%' or s.trade_name ilike '%' || search_text || '%')
  order by coalesce(s.trade_name, s.official_name);
$$;

grant execute on function public.list_public_schools(text) to anon, authenticated;
