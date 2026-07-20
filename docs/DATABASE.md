# Banco de dados Supabase

## Núcleo SaaS

- `schools`
- `school_memberships`
- `school_branding`
- `plans`
- `subscriptions`
- `platform_invoices`
- `platform_payments`
- `feature_flags`
- `audit_logs`

## Acadêmico

- `campuses`
- `academic_years`
- `academic_terms`
- `students`
- `teachers`
- `guardians`
- `classes`
- `subjects`
- `teacher_assignments`
- `enrollments`
- `attendance_sessions`
- `attendance_records`
- `assessments`
- `grades`

## Matrícula e documentos

- `applications`
- `documents`
- bucket `application-documents`
- bucket `school-documents`

## LMS

- `courses`
- `course_modules`
- `lessons`
- `course_enrollments`
- `lesson_progress`
- bucket `course-videos`

## Financeiro escolar

- `school_payment_settings`
- `student_invoices`
- `student_payments`
- `receipts`

As migrations estão em `supabase/migrations` e são aplicadas em ordem cronológica.
