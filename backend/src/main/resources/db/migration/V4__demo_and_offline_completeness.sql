-- Completes the local development tenant so every core role can exercise the cloud flows.
-- The migration is idempotent and never runs outside the explicit `bereano` demo tenant.
DO $$
DECLARE
    v_tenant uuid;
    v_year uuid;
    v_campus uuid;
    v_building uuid;
    v_room uuid;
    v_level uuid;
    v_period uuid;
    v_class uuid;
    v_subject uuid;
    v_teacher uuid;
    v_student uuid;
    v_student_user uuid;
    v_guardian_user uuid;
    v_guardian uuid;
    v_course uuid;
    v_module uuid;
    v_lesson uuid;
    v_course_enrollment uuid;
BEGIN
    SELECT id INTO v_tenant FROM tenants WHERE slug = 'bereano';
    IF v_tenant IS NULL THEN
        RETURN;
    END IF;

    -- FORCE RLS is active from V3. Setting the tenant also keeps this migration portable to
    -- non-superuser migration roles that are subject to row-level security.
    PERFORM set_config('app.tenant_id', v_tenant::text, true);
    PERFORM set_config('app.is_superadmin', 'false', true);

    INSERT INTO users(tenant_id, name, email, password_hash, role, status)
    VALUES
      (v_tenant, 'Proprietário Bereano', 'dono@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'SCHOOL_OWNER', 'ACTIVE'),
      (v_tenant, 'Financeiro Bereano', 'financeiro@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'FINANCE', 'ACTIVE'),
      (v_tenant, 'Secretaria Bereano', 'secretaria@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'SECRETARY', 'ACTIVE'),
      (v_tenant, 'Responsável Bereano', 'responsavel@bereano.demo', crypt('12345678', gen_salt('bf', 12)), 'GUARDIAN', 'ACTIVE'),
      (v_tenant, 'Superadministrador Theos', 'superadmin@theos.demo', crypt('12345678', gen_salt('bf', 12)), 'SUPER_ADMIN', 'ACTIVE')
    ON CONFLICT (tenant_id, email) DO NOTHING;

    SELECT id INTO v_year FROM academic_years WHERE tenant_id = v_tenant AND year = 2026;
    SELECT id INTO v_campus FROM campuses WHERE tenant_id = v_tenant AND code = 'MAIN';
    SELECT id INTO v_level FROM grade_levels WHERE tenant_id = v_tenant AND code = 'TB1';
    SELECT id INTO v_class FROM classes WHERE tenant_id = v_tenant AND code = 'TB1-A';
    SELECT id INTO v_subject FROM subjects WHERE tenant_id = v_tenant AND code = 'TEO101';
    SELECT id INTO v_teacher FROM users WHERE tenant_id = v_tenant AND email = 'professor@bereano.demo';
    SELECT id INTO v_student_user FROM users WHERE tenant_id = v_tenant AND email = 'aluno@bereano.demo';
    SELECT id INTO v_student FROM students WHERE tenant_id = v_tenant AND user_id = v_student_user;
    SELECT id INTO v_guardian_user FROM users WHERE tenant_id = v_tenant AND email = 'responsavel@bereano.demo';

    IF v_campus IS NOT NULL THEN
        INSERT INTO buildings(tenant_id, campus_id, name, code)
        VALUES (v_tenant, v_campus, 'Bloco Acadêmico', 'ACADEMIC')
        ON CONFLICT (tenant_id, campus_id, code)
        DO UPDATE SET name = excluded.name
        RETURNING id INTO v_building;
        IF v_building IS NULL THEN
            SELECT id INTO v_building FROM buildings
            WHERE tenant_id = v_tenant AND campus_id = v_campus AND code = 'ACADEMIC';
        END IF;
    END IF;

    IF v_building IS NOT NULL THEN
        INSERT INTO rooms(tenant_id, building_id, name, code, capacity)
        VALUES (v_tenant, v_building, 'Sala 101', 'SALA-101', 45)
        ON CONFLICT (tenant_id, code)
        DO UPDATE SET building_id = excluded.building_id, name = excluded.name, capacity = excluded.capacity
        RETURNING id INTO v_room;
        IF v_room IS NULL THEN
            SELECT id INTO v_room FROM rooms WHERE tenant_id = v_tenant AND code = 'SALA-101';
        END IF;
    END IF;

    IF v_class IS NOT NULL AND v_room IS NOT NULL THEN
        UPDATE classes SET room_id = v_room WHERE tenant_id = v_tenant AND id = v_class;
    END IF;

    IF v_year IS NOT NULL AND v_level IS NOT NULL AND v_subject IS NOT NULL THEN
        INSERT INTO curriculum_items(
            tenant_id, academic_year_id, grade_level_id, subject_id,
            weekly_hours, annual_hours, required
        ) VALUES (v_tenant, v_year, v_level, v_subject, 3, 120, true)
        ON CONFLICT (tenant_id, academic_year_id, grade_level_id, subject_id)
        DO UPDATE SET weekly_hours = excluded.weekly_hours, annual_hours = excluded.annual_hours;
    END IF;

    IF v_year IS NOT NULL THEN
        INSERT INTO academic_periods(tenant_id, academic_year_id, name, sequence, starts_on, ends_on, status)
        VALUES
          (v_tenant, v_year, '1º Semestre', 1, '2026-01-15', '2026-06-30', 'OPEN'),
          (v_tenant, v_year, '2º Semestre', 2, '2026-07-01', '2026-12-15', 'PLANNED')
        ON CONFLICT (tenant_id, academic_year_id, sequence)
        DO UPDATE SET name = excluded.name, starts_on = excluded.starts_on, ends_on = excluded.ends_on;
        SELECT id INTO v_period
        FROM academic_periods
        WHERE tenant_id = v_tenant AND academic_year_id = v_year AND sequence = 1;
    END IF;

    IF v_teacher IS NOT NULL AND v_class IS NOT NULL AND v_subject IS NOT NULL THEN
        INSERT INTO teacher_assignments(tenant_id, teacher_user_id, class_id, subject_id, starts_on, ends_on)
        VALUES (v_tenant, v_teacher, v_class, v_subject, '2026-01-15', '2026-12-15')
        ON CONFLICT (tenant_id, teacher_user_id, class_id, subject_id)
        DO UPDATE SET starts_on = excluded.starts_on, ends_on = excluded.ends_on;
    END IF;

    IF v_student IS NOT NULL AND v_guardian_user IS NOT NULL THEN
        INSERT INTO guardians(tenant_id, user_id, name, email, phone, relationship, financial_responsible)
        VALUES (v_tenant, v_guardian_user, 'Responsável Bereano', 'responsavel@bereano.demo', '+258 84 111 1111', 'Responsável', true)
        ON CONFLICT DO NOTHING
        RETURNING id INTO v_guardian;
        IF v_guardian IS NULL THEN
            SELECT id INTO v_guardian FROM guardians WHERE tenant_id = v_tenant AND user_id = v_guardian_user LIMIT 1;
        END IF;
        IF v_guardian IS NOT NULL THEN
            INSERT INTO student_guardians(tenant_id, student_id, guardian_id, relationship, is_primary, can_pick_up)
            VALUES (v_tenant, v_student, v_guardian, 'Responsável', true, true)
            ON CONFLICT (student_id, guardian_id)
            DO UPDATE SET is_primary = true, can_pick_up = true;
        END IF;
    END IF;

    INSERT INTO tuition_plans(
        tenant_id, name, billing_cycle, amount_cents, installments,
        sibling_discount_percent, early_payment_discount_percent, late_fee_percent, interest_monthly_percent
    )
    SELECT v_tenant, 'Mensalidade Teologia Básica', 'MONTHLY', 200000, 12, 10, 5, 2, 1
    WHERE NOT EXISTS (
        SELECT 1 FROM tuition_plans WHERE tenant_id = v_tenant AND name = 'Mensalidade Teologia Básica'
    );

    IF v_student IS NOT NULL THEN
        INSERT INTO invoices(
            tenant_id, student_id, guardian_id, number, description, amount_cents,
            due_date, status, pix_copy_paste, gateway
        )
        VALUES (
            v_tenant, v_student, v_guardian, 'DEMO-2026-001', 'Mensalidade demonstrativa — março de 2026',
            200000, '2026-03-10', 'OPEN', '00020126580014BR.GOV.BCB.PIX0136theos-demo-pix-key', 'DEMO'
        )
        ON CONFLICT (tenant_id, number) DO NOTHING;
    END IF;

    SELECT id INTO v_course
    FROM courses WHERE tenant_id = v_tenant AND slug = 'fundamentos-da-teologia';
    IF v_course IS NULL THEN
        INSERT INTO courses(
            tenant_id, teacher_user_id, title, slug, description, category,
            price_cents, status, certificate_enabled
        ) VALUES (
            v_tenant, v_teacher, 'Fundamentos da Teologia', 'fundamentos-da-teologia',
            'Curso demonstrativo sincronizado pela Theos Cloud, com conteúdo, progresso e certificado.',
            'Teologia Sistemática', 350000, 'PUBLISHED', true
        ) RETURNING id INTO v_course;
    END IF;

    SELECT id INTO v_module FROM course_modules
    WHERE tenant_id = v_tenant AND course_id = v_course AND position = 1;
    IF v_module IS NULL THEN
        INSERT INTO course_modules(tenant_id, course_id, title, position)
        VALUES (v_tenant, v_course, 'Módulo 1 — Introdução', 1)
        RETURNING id INTO v_module;
    END IF;

    SELECT id INTO v_lesson FROM lessons
    WHERE tenant_id = v_tenant AND module_id = v_module AND position = 1;
    IF v_lesson IS NULL THEN
        INSERT INTO lessons(tenant_id, module_id, title, lesson_type, content, duration_seconds, position, published)
        VALUES (
            v_tenant, v_module, 'O que é Teologia?', 'VIDEO',
            '{"provider":"DEMO","videoUrl":"https://example.invalid/video","summary":"Introdução ao estudo teológico."}'::jsonb,
            900, 1, true
        ) RETURNING id INTO v_lesson;
    END IF;

    IF v_student IS NOT NULL AND v_course IS NOT NULL THEN
        INSERT INTO course_enrollments(tenant_id, course_id, student_id, status, progress)
        VALUES (v_tenant, v_course, v_student, 'ACTIVE', 35)
        ON CONFLICT (tenant_id, course_id, student_id)
        DO UPDATE SET status = 'ACTIVE'
        RETURNING id INTO v_course_enrollment;
        IF v_course_enrollment IS NULL THEN
            SELECT id INTO v_course_enrollment FROM course_enrollments
            WHERE tenant_id = v_tenant AND course_id = v_course AND student_id = v_student;
        END IF;
        IF v_course_enrollment IS NOT NULL AND v_lesson IS NOT NULL THEN
            INSERT INTO lesson_progress(
                tenant_id, course_enrollment_id, lesson_id, watched_seconds,
                last_position_seconds, completed
            ) VALUES (v_tenant, v_course_enrollment, v_lesson, 420, 420, false)
            ON CONFLICT (tenant_id, course_enrollment_id, lesson_id)
            DO UPDATE SET watched_seconds = greatest(lesson_progress.watched_seconds, excluded.watched_seconds),
                          last_position_seconds = greatest(lesson_progress.last_position_seconds, excluded.last_position_seconds);
        END IF;
    END IF;

    INSERT INTO crm_leads(tenant_id, name, email, phone, source, status, owner_user_id, notes)
    SELECT v_tenant, 'Candidato Demonstração', 'candidato@example.com', '+258 84 222 2222', 'SITE', 'QUALIFIED',
           (SELECT id FROM users WHERE tenant_id = v_tenant AND email = 'admin@bereano.demo'),
           'Interessado no curso de Fundamentos da Teologia.'
    WHERE NOT EXISTS (
        SELECT 1 FROM crm_leads WHERE tenant_id = v_tenant AND email = 'candidato@example.com'
    );

    IF v_course IS NOT NULL THEN
        INSERT INTO marketplace_offers(
            tenant_id, course_id, title, description, license_type, price_cents, status
        )
        SELECT v_tenant, v_course, 'Fundamentos da Teologia — Licença institucional',
               'Licença demonstrativa para uso do curso por outra instituição.', 'PER_TERM', 1500000, 'PUBLISHED'
        WHERE NOT EXISTS (
            SELECT 1 FROM marketplace_offers WHERE tenant_id = v_tenant AND course_id = v_course
        );
    END IF;
END $$;
