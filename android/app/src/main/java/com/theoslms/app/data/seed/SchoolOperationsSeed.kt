package com.theoslms.app.data.seed

import com.theoslms.app.data.local.*

object SchoolOperationsSeed {
    data class Bundle(
        val guardians: List<GuardianEntity>,
        val applications: List<AdmissionApplicationEntity>,
        val classes: List<ClassGroupEntity>,
        val memberships: List<ClassMembershipEntity>,
        val sessions: List<AttendanceSessionEntity>,
        val attendance: List<AttendanceRecordEntity>,
        val tuitionPlans: List<TuitionPlanEntity>,
        val invoices: List<InvoiceEntity>,
        val coupons: List<SchoolCouponEntity>,
        val grades: List<GradeEntity>,
        val notifications: List<ParentNotificationEntity>,
        val videos: List<VideoAssetEntity>,
        val resources: List<CourseResourceEntity>,
        val integrations: List<IntegrationConfigEntity>,
        val videoProgress: List<VideoWatchProgressEntity>
    )

    fun create(): Bundle {
        val now = System.currentTimeMillis()
        val guardian = GuardianEntity("guardian-1", SeedData.SCHOOL_ID, SeedData.STUDENT_ID, "Maria Bereano", "maria@familia.demo", "+258 84 111 2233", "Mãe", "Maputo")
        return Bundle(
            guardians = listOf(guardian),
            applications = listOf(
                AdmissionApplicationEntity("application-1", SeedData.SCHOOL_ID, "Paulo Mussa", "paulo@candidato.demo", "+258 86 222 3344", "2003-04-18", null, "course-hermeneutics", notes = "Deseja iniciar no próximo período."),
                AdmissionApplicationEntity("application-2", SeedData.SCHOOL_ID, "Rute Salomão", "rute@candidata.demo", "+258 87 444 5511", "2001-10-08", null, "course-systematic", status = "UNDER_REVIEW")
            ),
            classes = listOf(
                ClassGroupEntity("class-systematic-2026", SeedData.SCHOOL_ID, "course-systematic", SeedData.TEACHER_ID, "Sistemática — Turma A", "2.º semestre 2026", "2026-07-01", "2026-12-18", 45),
                ClassGroupEntity("class-herm-2026", SeedData.SCHOOL_ID, "course-hermeneutics", SeedData.TEACHER_ID, "Hermenêutica — Noturno", "2.º semestre 2026", "2026-07-08", "2026-11-28", 35)
            ),
            memberships = listOf(
                ClassMembershipEntity("class-systematic-2026", SeedData.STUDENT_ID),
                ClassMembershipEntity("class-herm-2026", SeedData.STUDENT_ID)
            ),
            sessions = listOf(AttendanceSessionEntity("attendance-session-1", SeedData.SCHOOL_ID, "class-systematic-2026", "lesson-sys-1", "2026-07-16", SeedData.TEACHER_ID, "CLOSED", now - 86_400_000)),
            attendance = listOf(AttendanceRecordEntity("attendance-session-1", SeedData.STUDENT_ID, "PRESENT")),
            tuitionPlans = listOf(
                TuitionPlanEntity("plan-monthly", SeedData.SCHOOL_ID, "Mensalidade regular", "MONTHLY", 20000, 12, 0),
                TuitionPlanEntity("plan-annual", SeedData.SCHOOL_ID, "Pacote anual", "ANNUAL", 204000, 1, 15),
                TuitionPlanEntity("plan-discipline", SeedData.SCHOOL_ID, "Por disciplina", "MONTHLY", 5000, 12, 0)
            ),
            invoices = listOf(
                InvoiceEntity("invoice-1", SeedData.SCHOOL_ID, SeedData.STUDENT_ID, "course-systematic", "plan-monthly", "IBT-2026-0001", "Mensalidade — Julho 2026", 20000, now + 7 * 86_400_000L, "OPEN"),
                InvoiceEntity("invoice-2", SeedData.SCHOOL_ID, SeedData.STUDENT_ID, "course-hermeneutics", "plan-monthly", "IBT-2026-0002", "Mensalidade — Junho 2026", 20000, now - 20 * 86_400_000L, "OVERDUE")
            ),
            coupons = listOf(
                SchoolCouponEntity("coupon-siblings", SeedData.SCHOOL_ID, "IRMAOS10", "PERCENTAGE", 10, now + 365 * 86_400_000L),
                SchoolCouponEntity("coupon-first", SeedData.SCHOOL_ID, "PRIMEIROMES", "PERCENTAGE", 100, now + 120 * 86_400_000L, 50)
            ),
            grades = listOf(
                GradeEntity("grade-1", SeedData.SCHOOL_ID, "class-systematic-2026", SeedData.STUDENT_ID, "Quiz introdutório", 18.0, 20.0, 1.0, "2.º semestre 2026", "Excelente compreensão dos fundamentos.", SeedData.TEACHER_ID)
            ),
            notifications = listOf(
                ParentNotificationEntity("parent-notification-1", SeedData.SCHOOL_ID, guardian.id, SeedData.STUDENT_ID, "Presença confirmada", "João esteve presente na aula de Teologia Sistemática.", "EMAIL", "SENT", now - 86_400_000, now - 86_300_000)
            ),
            videos = listOf(
                VideoAssetEntity("video-1", SeedData.SCHOOL_ID, "course-systematic", "lesson-sys-1", SeedData.TEACHER_ID, "O que é teologia?", "VIMEO", "https://vimeo.com/demo", "READY", 1080, 115_000_000, 100),
                VideoAssetEntity("video-2", SeedData.SCHOOL_ID, "course-hermeneutics", null, SeedData.TEACHER_ID, "Contexto histórico", "UPLOAD", "local://contexto-historico.mp4", "TRANSCODING", 0, 360_000_000, 64)
            ),
            resources = listOf(CourseResourceEntity("resource-1", "lesson-sys-1", "Guia de estudo", "PDF", "local://guia-estudo.pdf", 1_400_000)),
            integrations = listOf(
                IntegrationConfigEntity("integration-stripe", SeedData.SCHOOL_ID, "Stripe", "PAYMENT", false),
                IntegrationConfigEntity("integration-paypal", SeedData.SCHOOL_ID, "PayPal", "PAYMENT", false),
                IntegrationConfigEntity("integration-pagarme", SeedData.SCHOOL_ID, "Pagar.me", "PAYMENT", false),
                IntegrationConfigEntity("integration-vimeo", SeedData.SCHOOL_ID, "Vimeo", "VIDEO", true, "Conta demo conectada", "CONNECTED"),
                IntegrationConfigEntity("integration-youtube", SeedData.SCHOOL_ID, "YouTube não listado", "VIDEO", true, "Canal demo", "CONNECTED"),
                IntegrationConfigEntity("integration-email", SeedData.SCHOOL_ID, "E-mail transacional", "MESSAGING", false)
            ),
            videoProgress = listOf(
                VideoWatchProgressEntity("video-1", SeedData.STUDENT_ID, SeedData.SCHOOL_ID, 870, 1080, 870, false)
            )
        )
    }
}
