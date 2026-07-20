begin;
create extension if not exists pgtap;
select plan(10);

select has_table('public', 'schools', 'schools table exists');
select has_table('public', 'school_memberships', 'school_memberships table exists');
select has_table('public', 'subscriptions', 'subscriptions table exists');
select has_table('public', 'applications', 'applications table exists');
select has_table('public', 'students', 'students table exists');
select has_table('public', 'courses', 'courses table exists');

select ok(
  (select relrowsecurity from pg_class where oid = 'public.schools'::regclass),
  'RLS is enabled on schools'
);
select ok(
  (select relrowsecurity from pg_class where oid = 'public.students'::regclass),
  'RLS is enabled on students'
);
select ok(
  not exists (
    select 1
    from (values
      ('school_memberships'),('school_branding'),('subscriptions'),('platform_invoices'),
      ('school_payment_settings'),('students'),('teachers'),('guardians'),('classes'),
      ('applications'),('attendance_records'),('grades'),('courses'),('student_invoices'),
      ('student_payments'),('notifications')
    ) required(table_name)
    where not exists (
      select 1 from information_schema.columns c
      where c.table_schema = 'public'
        and c.table_name = required.table_name
        and c.column_name = 'school_id'
    )
  ),
  'All required domain tables contain school_id'
);
select ok(
  (select count(*) >= 30 from pg_policies where schemaname = 'public'),
  'RLS policy catalog contains the expected policy set'
);

select * from finish();
rollback;
