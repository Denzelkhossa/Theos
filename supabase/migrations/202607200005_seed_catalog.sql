-- Catálogo base. Não cria senhas nem usuários de produção.

insert into public.plans (
  code, name, description, price_monthly_cents, price_yearly_cents, currency,
  max_students, max_staff, storage_bytes, features
) values
  ('FREE', 'Free', 'Para testar a plataforma.', 0, 0, 'USD', 50, 5, 1073741824,
   '{"lms":true,"finance":false,"white_label":false,"ai":false,"reports":"basic"}'::jsonb),
  ('BASIC', 'Basic', 'Gestão escolar e LMS para instituições em crescimento.', 4900, 49000, 'USD', 500, 50, 10737418240,
   '{"lms":true,"finance":true,"white_label":false,"ai":false,"reports":"advanced"}'::jsonb),
  ('PREMIUM', 'Premium', 'White label, automações e recursos avançados.', 14900, 149000, 'USD', 5000, 500, 107374182400,
   '{"lms":true,"finance":true,"white_label":true,"ai":true,"reports":"enterprise","custom_domain":true}'::jsonb)
on conflict (code) do update set
  name = excluded.name,
  description = excluded.description,
  price_monthly_cents = excluded.price_monthly_cents,
  price_yearly_cents = excluded.price_yearly_cents,
  max_students = excluded.max_students,
  max_staff = excluded.max_staff,
  storage_bytes = excluded.storage_bytes,
  features = excluded.features,
  active = true;

insert into public.roles (code, name, scope) values
  ('PLATFORM_ADMIN', 'Administrador da Plataforma', 'PLATFORM'),
  ('SCHOOL_OWNER', 'Proprietário da Escola', 'SCHOOL'),
  ('SCHOOL_ADMIN', 'Administrador da Escola', 'SCHOOL'),
  ('TEACHER', 'Professor', 'SCHOOL'),
  ('STUDENT', 'Aluno', 'SCHOOL'),
  ('PARENT', 'Responsável', 'SCHOOL'),
  ('FINANCE', 'Financeiro', 'SCHOOL'),
  ('SECRETARY', 'Secretaria', 'SCHOOL')
on conflict (code) do update set name = excluded.name, scope = excluded.scope;

insert into public.permissions (code, description) values
  ('platform.schools.manage', 'Gerir escolas da plataforma'),
  ('platform.billing.manage', 'Gerir assinaturas SaaS'),
  ('school.settings.manage', 'Gerir configurações da escola'),
  ('school.members.manage', 'Gerir membros e convites'),
  ('academic.manage', 'Gerir estrutura acadêmica'),
  ('attendance.manage', 'Registar e corrigir presença'),
  ('grades.manage', 'Criar avaliações e lançar notas'),
  ('finance.manage', 'Gerir faturas e pagamentos'),
  ('lms.manage', 'Criar e publicar cursos'),
  ('reports.view', 'Consultar relatórios')
on conflict (code) do update set description = excluded.description;
