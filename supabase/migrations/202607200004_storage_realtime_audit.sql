-- Storage, Realtime, criação automática de perfil e auditoria.

-- is_platform_admin pode ser chamado por política pública e retorna false para anon.
grant execute on function public.is_platform_admin() to anon;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('public-assets', 'public-assets', true, 10485760, array['image/png','image/jpeg','image/webp','image/svg+xml']),
  ('school-documents', 'school-documents', false, 52428800, array['application/pdf','image/png','image/jpeg','image/webp']),
  ('course-videos', 'course-videos', false, 524288000, array['video/mp4','video/webm','video/quicktime']),
  ('application-documents', 'application-documents', false, 52428800, array['application/pdf','image/png','image/jpeg','image/webp'])
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;


create or replace function public.storage_school_id(object_name text)
returns uuid
language plpgsql
immutable
security invoker
set search_path = public, storage
as $$
begin
  return ((storage.foldername(object_name))[1])::uuid;
exception when others then
  return null;
end;
$$;

grant execute on function public.storage_school_id(text) to anon, authenticated;

-- Objetos públicos: leitura livre; escrita somente por administradores da escola indicada no primeiro diretório.
create policy public_assets_read on storage.objects for select
using (bucket_id = 'public-assets');
create policy public_assets_admin_insert on storage.objects for insert to authenticated
with check (
  bucket_id = 'public-assets'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);
create policy public_assets_admin_update on storage.objects for update to authenticated
using (
  bucket_id = 'public-assets'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
) with check (
  bucket_id = 'public-assets'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);
create policy public_assets_admin_delete on storage.objects for delete to authenticated
using (
  bucket_id = 'public-assets'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);

-- Documentos escolares privados. Convenção: school_id/entidade/id/arquivo.ext
create policy school_documents_member_read on storage.objects for select to authenticated
using (
  bucket_id = 'school-documents'
  and public.can_access_school(public.storage_school_id(name))
);
create policy school_documents_staff_insert on storage.objects for insert to authenticated
with check (
  bucket_id = 'school-documents'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY','TEACHER'])
);
create policy school_documents_staff_update on storage.objects for update to authenticated
using (
  bucket_id = 'school-documents'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
) with check (
  bucket_id = 'school-documents'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
);
create policy school_documents_admin_delete on storage.objects for delete to authenticated
using (
  bucket_id = 'school-documents'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);

-- Vídeos privados. URLs devem ser assinadas no servidor/Edge Function.
create policy course_videos_member_read on storage.objects for select to authenticated
using (
  bucket_id = 'course-videos'
  and public.can_access_school(public.storage_school_id(name))
);
create policy course_videos_teacher_insert on storage.objects for insert to authenticated
with check (
  bucket_id = 'course-videos'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
);
create policy course_videos_teacher_update on storage.objects for update to authenticated
using (
  bucket_id = 'course-videos'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
) with check (
  bucket_id = 'course-videos'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','TEACHER'])
);
create policy course_videos_admin_delete on storage.objects for delete to authenticated
using (
  bucket_id = 'course-videos'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN'])
);

-- Candidatura: school_id/user_id/arquivo. Usuário só manipula a própria pasta.
create policy application_documents_owner_read on storage.objects for select to authenticated
using (
  bucket_id = 'application-documents'
  and (storage.foldername(name))[2] = auth.uid()::text
);
create policy application_documents_owner_insert on storage.objects for insert to authenticated
with check (
  bucket_id = 'application-documents'
  and (storage.foldername(name))[2] = auth.uid()::text
);
create policy application_documents_school_staff_read on storage.objects for select to authenticated
using (
  bucket_id = 'application-documents'
  and public.has_school_role(public.storage_school_id(name), array['SCHOOL_OWNER','SCHOOL_ADMIN','SECRETARY'])
);

-- Cria o perfil após registro no Supabase Auth.
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, full_name, phone)
  values (
    new.id,
    coalesce(nullif(new.raw_user_meta_data ->> 'full_name', ''), split_part(new.email, '@', 1), 'Utilizador'),
    nullif(new.raw_user_meta_data ->> 'phone', '')
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_auth_user();

-- Auditoria genérica para alterações sensíveis.
create or replace function public.audit_row_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  target_school_id uuid;
  target_id text;
begin
  target_school_id := coalesce(
    case when tg_op = 'DELETE' then (to_jsonb(old) ->> 'school_id')::uuid else (to_jsonb(new) ->> 'school_id')::uuid end,
    case when tg_table_name = 'schools' then (case when tg_op = 'DELETE' then old.id else new.id end) else null end
  );
  target_id := coalesce(
    case when tg_op = 'DELETE' then to_jsonb(old) ->> 'id' else to_jsonb(new) ->> 'id' end,
    ''
  );

  insert into public.audit_logs (
    school_id, actor_user_id, action, entity_type, entity_id, old_data, new_data
  ) values (
    target_school_id,
    auth.uid(),
    tg_op,
    tg_table_name,
    target_id,
    case when tg_op in ('UPDATE','DELETE') then to_jsonb(old) else null end,
    case when tg_op in ('INSERT','UPDATE') then to_jsonb(new) else null end
  );

  return case when tg_op = 'DELETE' then old else new end;
end;
$$;

do $$
declare t text;
begin
  foreach t in array array[
    'schools','school_memberships','subscriptions','students','enrollments','applications',
    'attendance_records','grades','student_invoices','student_payments','school_payment_settings'
  ] loop
    execute format('drop trigger if exists audit_%I on public.%I', t, t);
    execute format('create trigger audit_%I after insert or update or delete on public.%I for each row execute function public.audit_row_change()', t, t);
  end loop;
end $$;

-- Realtime somente para dados de experiência do usuário; RLS continua valendo.
do $$
declare t text;
begin
  foreach t in array array['notifications','calendar_events','attendance_records','grades','student_invoices','lesson_progress'] loop
    begin
      execute format('alter publication supabase_realtime add table public.%I', t);
    exception when duplicate_object then
      null;
    end;
  end loop;
end $$;
