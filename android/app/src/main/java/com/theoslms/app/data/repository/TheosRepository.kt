package com.theoslms.app.data.repository

import com.theoslms.app.BuildConfig
import com.theoslms.app.core.business.CertificateCodeGenerator
import com.theoslms.app.core.business.CouponValidator
import com.theoslms.app.core.business.FinancialCalculator
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.model.UserStatus
import com.theoslms.app.core.security.AccessRuleEngine
import com.theoslms.app.core.security.PasswordHasher
import com.theoslms.app.data.local.*
import com.theoslms.app.data.preferences.SessionStore
import com.theoslms.app.data.seed.SeedData
import com.theoslms.app.data.seed.SchoolOperationsSeed
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TheosRepository(
    private val dao: TheosDao,
    private val sessionStore: SessionStore,
    private val cloudRepository: CloudRepository? = null
) {
    val sessionUserId: Flow<String?> = sessionStore.userId
    val themeMode = sessionStore.themeMode
    val onboardingDone = sessionStore.onboardingDone

    suspend fun bootstrap() {
        if (!BuildConfig.DEMO_MODE) return
        if (dao.schoolCount() == 0) {
            val seed = SeedData.create()
            dao.seed(seed.schools, seed.users, seed.courses, seed.modules, seed.lessons, seed.enrollments, seed.payments, seed.questions, seed.flashcards, seed.notes, seed.certificates, seed.notifications)
        }
        if (dao.operationSeedCount() == 0) {
            val operations = SchoolOperationsSeed.create()
            dao.seedSchoolOperations(
                operations.guardians, operations.applications, operations.classes, operations.memberships,
                operations.sessions, operations.attendance, operations.tuitionPlans, operations.invoices,
                operations.coupons, operations.grades, operations.notifications, operations.videos,
                operations.resources, operations.integrations, operations.videoProgress
            )
        }
    }

    suspend fun currentUser(): SessionUser? = sessionStore.userId.first()?.let { id -> dao.userById(id)?.toSession() }

    suspend fun login(email: String, password: String, tenantSlug: String = BuildConfig.TENANT_SLUG): Result<SessionUser> = runCatching {
        require(email.isNotBlank() && password.isNotBlank()) { "Preencha o e-mail e a senha." }
        if (!BuildConfig.DEMO_MODE) {
            return@runCatching requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .login(tenantSlug, email, password)
        }
        val user = dao.userByEmail(email.trim()) ?: error("Conta não encontrada.")
        require(user.status == UserStatus.ACTIVE.name) { "Esta conta não está ativa." }
        require(PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) { "E-mail ou senha incorretos." }
        dao.updateUser(user.copy(lastLoginAt = System.currentTimeMillis()))
        sessionStore.saveSession(user.id)
        user.toSession()
    }

    suspend fun quickLogin(role: UserRole): Result<SessionUser> {
        if (!BuildConfig.DEMO_MODE) return Result.failure(IllegalStateException("Os acessos rápidos existem apenas na variante demo."))
        val email = when (role) {
            UserRole.STUDENT -> "aluno@bereano.demo"
            UserRole.GUARDIAN -> "responsavel@bereano.demo"
            UserRole.TEACHER -> "professor@bereano.demo"
            UserRole.SECRETARY -> "secretaria@bereano.demo"
            UserRole.SCHOOL_ADMIN -> "admin@bereano.demo"
            UserRole.SCHOOL_OWNER -> "dono@bereano.demo"
            UserRole.FINANCE -> "financeiro@bereano.demo"
            UserRole.SUPER_ADMIN -> "superadmin@theos.demo"
        }
        return login(email, "123456")
    }

    suspend fun registerStudent(name: String, email: String, password: String, tenantSlug: String = BuildConfig.TENANT_SLUG): Result<SessionUser> = runCatching {
        require(name.trim().length >= 3) { "Informe o nome completo." }
        if (!BuildConfig.DEMO_MODE) {
            return@runCatching requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .registerStudent(tenantSlug, name, email, password)
        }
        require(email.contains('@') && email.contains('.')) { "Informe um e-mail válido." }
        require(password.length >= 8) { "A senha deve ter pelo menos 8 caracteres." }
        require(dao.userByEmail(email.trim()) == null) { "Já existe uma conta com este e-mail." }
        val salt = PasswordHasher.generateSalt()
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            schoolId = SeedData.SCHOOL_ID,
            name = name.trim(),
            email = email.trim().lowercase(),
            passwordHash = PasswordHasher.hash(password, salt),
            passwordSalt = salt,
            role = UserRole.STUDENT.name
        )
        dao.insertUser(user)
        sessionStore.saveSession(user.id)
        user.toSession()
    }

    suspend fun logout() = sessionStore.clearSession()
    suspend fun finishOnboarding() = sessionStore.finishOnboarding()
    suspend fun setTheme(mode: com.theoslms.app.core.model.AppThemeMode) = sessionStore.setTheme(mode)

    fun courses(): Flow<List<CourseEntity>> = dao.publishedCourses()
    fun coursesBySchool(schoolId: String): Flow<List<CourseEntity>> = dao.coursesBySchool(schoolId)
    fun course(id: String): Flow<CourseEntity?> = dao.course(id)
    fun modules(id: String): Flow<List<ModuleEntity>> = dao.modules(id)
    fun lessons(id: String): Flow<List<LessonEntity>> = dao.lessons(id)
    fun lesson(id: String): Flow<LessonEntity?> = dao.lesson(id)
    fun questions(lessonId: String): Flow<List<QuizQuestionEntity>> = dao.questions(lessonId)
    fun flashcards(courseId: String): Flow<List<FlashcardEntity>> = dao.flashcards(courseId)
    fun notes(userId: String): Flow<List<NoteEntity>> = dao.notes(userId)
    fun certificates(userId: String): Flow<List<CertificateEntity>> = dao.certificates(userId)
    fun notifications(userId: String): Flow<List<NotificationEntity>> = dao.notifications(userId)
    fun usersBySchool(schoolId: String): Flow<List<UserEntity>> = dao.usersBySchool(schoolId)
    fun allUsers(): Flow<List<UserEntity>> = dao.allUsers()
    fun schools(): Flow<List<SchoolEntity>> = dao.schools()
    fun school(id: String): Flow<SchoolEntity?> = dao.school(id)
    fun paymentsBySchool(id: String): Flow<List<PaymentEntity>> = dao.paymentsBySchool(id)
    fun allPayments(): Flow<List<PaymentEntity>> = dao.allPayments()
    fun enrollments(userId: String): Flow<List<EnrollmentEntity>> = dao.enrollments(userId)
    fun guardiansBySchool(schoolId: String): Flow<List<GuardianEntity>> = dao.guardiansBySchool(schoolId)
    fun admissionApplications(schoolId: String): Flow<List<AdmissionApplicationEntity>> = dao.admissionApplications(schoolId)
    fun classGroups(schoolId: String): Flow<List<ClassGroupEntity>> = dao.classGroups(schoolId)
    fun attendanceSessions(schoolId: String): Flow<List<AttendanceSessionEntity>> = dao.attendanceSessions(schoolId)
    fun attendanceRecords(schoolId: String): Flow<List<AttendanceRecordEntity>> = dao.attendanceRecordsBySchool(schoolId)
    fun tuitionPlans(schoolId: String): Flow<List<TuitionPlanEntity>> = dao.tuitionPlans(schoolId)
    fun invoices(schoolId: String): Flow<List<InvoiceEntity>> = dao.invoicesBySchool(schoolId)
    fun schoolCoupons(schoolId: String): Flow<List<SchoolCouponEntity>> = dao.schoolCoupons(schoolId)
    fun grades(schoolId: String): Flow<List<GradeEntity>> = dao.gradesBySchool(schoolId)
    fun parentNotifications(schoolId: String): Flow<List<ParentNotificationEntity>> = dao.parentNotifications(schoolId)
    fun videoAssets(schoolId: String): Flow<List<VideoAssetEntity>> = dao.videoAssets(schoolId)
    fun videoWatchProgress(schoolId: String): Flow<List<VideoWatchProgressEntity>> = dao.videoWatchProgress(schoolId)
    fun integrationConfigs(schoolId: String): Flow<List<IntegrationConfigEntity>> = dao.integrationConfigs(schoolId)

    suspend fun purchaseCourse(user: SessionUser, course: CourseEntity, method: String, coupon: String): Result<PaymentEntity> = runCatching {
        require(user.role == UserRole.STUDENT) { "Somente estudantes podem comprar cursos por este fluxo." }
        require(user.schoolId == course.schoolId) { "Este curso pertence a outra escola." }
        val normalizedCoupon = coupon.trim().uppercase()
        val storedCoupon = normalizedCoupon.takeIf { it.isNotBlank() }?.let {
            dao.schoolCouponByCode(course.schoolId, it)
        }
        val couponResult = when {
            normalizedCoupon.isBlank() -> null
            storedCoupon != null -> CouponValidator.validateStoredCoupon(
                storedCoupon.active,
                storedCoupon.validUntil,
                storedCoupon.usedCount,
                storedCoupon.maxUses,
                storedCoupon.discountType,
                storedCoupon.value,
                System.currentTimeMillis()
            )
            else -> CouponValidator.validate(normalizedCoupon)
        }
        couponResult?.let { require(it.valid) { it.message } }
        val finalPrice = when {
            couponResult == null -> course.priceCents
            couponResult.discountCents > 0 -> (course.priceCents - couponResult.discountCents).coerceAtLeast(0)
            else -> FinancialCalculator.applyPercentageDiscount(course.priceCents, couponResult.discountPercent)
        }
        val invoice = InvoiceEntity(
            id = UUID.randomUUID().toString(),
            schoolId = course.schoolId,
            userId = user.id,
            courseId = course.id,
            number = "TH-${System.currentTimeMillis().toString().takeLast(9)}",
            description = "Compra do curso ${course.title}",
            amountCents = finalPrice,
            dueAt = System.currentTimeMillis(),
            status = "OPEN"
        )
        dao.upsertInvoice(invoice)
        val payment = PaymentEntity(
            id = UUID.randomUUID().toString(),
            schoolId = course.schoolId,
            userId = user.id,
            courseId = course.id,
            amountCents = finalPrice,
            status = "APPROVED",
            method = method,
            couponCode = coupon.takeIf { it.isNotBlank() }
        )
        dao.upsertPayment(payment)
        dao.upsertInvoice(invoice.copy(status = "PAID", paidAt = System.currentTimeMillis(), paymentId = payment.id))
        dao.upsertEnrollment(EnrollmentEntity(user.id, course.id))
        storedCoupon?.let { dao.upsertSchoolCoupon(it.copy(usedCount = it.usedCount + 1)) }
        payment
    }

    suspend fun markLessonComplete(userId: String, courseId: String, lessonId: String, totalLessons: Int) {
        val current = dao.enrollment(userId, courseId) ?: EnrollmentEntity(userId, courseId)
        val completed = current.completedLessonIds.split(',').filter { it.isNotBlank() }.toMutableSet().apply { add(lessonId) }
        val progress = (completed.size.toFloat() / totalLessons.coerceAtLeast(1)).coerceIn(0f, 1f)
        dao.upsertEnrollment(current.copy(
            completedLessonIds = completed.joinToString(","),
            progress = progress,
            lastLessonId = lessonId,
            status = if (progress >= 1f) "COMPLETED" else "ACTIVE",
            completedAt = if (progress >= 1f) System.currentTimeMillis() else null
        ))
        dao.videoAssetByLesson(lessonId)?.let { video ->
            dao.upsertVideoWatchProgress(VideoWatchProgressEntity(
                videoId = video.id, userId = userId, schoolId = video.schoolId,
                watchedSeconds = video.durationSeconds.coerceAtLeast(1),
                totalSeconds = video.durationSeconds.coerceAtLeast(1),
                lastPositionSeconds = video.durationSeconds.coerceAtLeast(1), completed = true
            ))
        }
        if (progress >= 1f) {
            dao.insertCertificates(listOf(CertificateEntity(UUID.randomUUID().toString(), userId, courseId, CertificateCodeGenerator.generate())))
        }
    }

    suspend fun saveNote(userId: String, courseId: String?, lessonId: String?, title: String, body: String) {
        require(title.isNotBlank() || body.isNotBlank()) { "A anotação está vazia." }
        dao.upsertNote(NoteEntity(UUID.randomUUID().toString(), userId, courseId, lessonId, title.ifBlank { "Sem título" }, body))
    }

    suspend fun createCourse(
        actor: SessionUser,
        title: String,
        description: String,
        category: String,
        priceCents: Int,
        certificateEnabled: Boolean
    ): Result<CourseEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.CREATE_COURSES)
        require(actor.schoolId != null) { "O utilizador não está associado a uma escola." }
        require(title.trim().length >= 4) { "Informe um título válido." }
        require(description.trim().length >= 20) { "Adicione uma descrição mais completa." }
        require(category.isNotBlank()) { "Informe a categoria." }
        if (!BuildConfig.DEMO_MODE) {
            val remote = requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .createCourse(title.trim(), description.trim(), category.trim(), priceCents, certificateEnabled)
            val course = CourseEntity(
                id = remote.id,
                schoolId = actor.schoolId,
                teacherId = actor.id,
                slug = "cloud-${remote.id}",
                title = remote.title,
                subtitle = "Curso sincronizado com a Theos Cloud",
                description = description.trim(),
                category = category.trim(),
                level = "Todos os níveis",
                durationHours = 0,
                priceCents = remote.priceCents.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                rating = 0.0,
                studentsCount = remote.studentCount,
                status = remote.status,
                accent = 0xFF375DFB,
                certificateEnabled = certificateEnabled
            )
            dao.upsertCourse(course)
            return@runCatching course
        }
        val id = UUID.randomUUID().toString()
        val course = CourseEntity(
            id = id,
            schoolId = actor.schoolId,
            teacherId = if (actor.role == UserRole.TEACHER) actor.id else SeedData.TEACHER_ID,
            slug = title.trim().lowercase().replace(Regex("[^a-z0-9áàâãéêíóôõúç]+"), "-").trim('-') + "-${id.take(6)}",
            title = title.trim(),
            subtitle = "Novo curso em preparação",
            description = description.trim(),
            category = category.trim(),
            level = "Introdutório",
            durationHours = 1,
            priceCents = priceCents.coerceAtLeast(0),
            rating = 0.0,
            studentsCount = 0,
            status = "DRAFT",
            accent = 0xFF375DFB,
            certificateEnabled = certificateEnabled
        )
        dao.upsertCourse(course)
        course
    }

    suspend fun inviteMember(actor: SessionUser, name: String, email: String, role: UserRole): Result<UserEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_TEAM)
        require(actor.schoolId != null) { "Escola não encontrada." }
        require(role != UserRole.STUDENT && role != UserRole.SUPER_ADMIN && role != UserRole.SCHOOL_OWNER) { "Função de convite inválida." }
        require(name.trim().length >= 3) { "Informe o nome do membro." }
        require(email.contains('@') && email.contains('.')) { "Informe um e-mail válido." }
        require(dao.userByEmail(email.trim()) == null) { "Já existe uma conta com este e-mail." }
        val salt = PasswordHasher.generateSalt()
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            schoolId = actor.schoolId,
            name = name.trim(),
            email = email.trim().lowercase(),
            passwordHash = PasswordHasher.hash(UUID.randomUUID().toString(), salt),
            passwordSalt = salt,
            role = role.name,
            status = UserStatus.INVITED.name
        )
        dao.insertUser(user)
        user
    }

    suspend fun updateSchoolBrand(
        actor: SessionUser,
        name: String,
        slogan: String,
        primaryColor: Long,
        email: String,
        phone: String
    ): Result<SchoolEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_BRANDING)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        val current = dao.school(schoolId).first() ?: error("Escola não encontrada.")
        require(name.trim().length >= 3) { "Informe o nome da escola." }
        if (!BuildConfig.DEMO_MODE) {
            val primaryHex = "#%06X".format(primaryColor and 0xFFFFFF)
            val secondaryHex = "#%06X".format(current.secondaryColor and 0xFFFFFF)
            requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .updateBrand(name.trim(), primaryHex, secondaryHex)
        }
        val updated = current.copy(
            name = name.trim(),
            slogan = slogan.trim(),
            primaryColor = primaryColor,
            email = email.trim(),
            phone = phone.trim()
        )
        dao.upsertSchool(updated)
        updated
    }

    suspend fun createSchool(actor: SessionUser, name: String, ownerEmail: String): Result<SchoolEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_PLATFORM)
        require(name.trim().length >= 3) { "Informe o nome da escola." }
        require(ownerEmail.contains('@')) { "Informe o e-mail do proprietário." }
        require(dao.userByEmail(ownerEmail.trim()) == null) { "Já existe uma conta com este e-mail." }
        val id = UUID.randomUUID().toString()
        val slug = name.trim().lowercase().replace(Regex("[^a-z0-9áàâãéêíóôõúç]+"), "-").trim('-') + "-${id.take(4)}"
        val school = SchoolEntity(id, name.trim(), slug, "Formação teológica com excelência.", ownerEmail.trim(), "", 0xFF14213D, 0xFFD4A017)
        dao.upsertSchool(school)
        val salt = PasswordHasher.generateSalt()
        dao.insertUser(UserEntity(UUID.randomUUID().toString(), id, "Proprietário de ${name.trim()}", ownerEmail.trim().lowercase(), PasswordHasher.hash(UUID.randomUUID().toString(), salt), salt, UserRole.SCHOOL_OWNER.name, UserStatus.INVITED.name))
        school
    }

    suspend fun setSchoolActive(actor: SessionUser, school: SchoolEntity, active: Boolean) {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_PLATFORM)
        dao.upsertSchool(school.copy(isActive = active))
    }


    suspend fun submitAdmissionApplication(
        applicantName: String,
        email: String,
        phone: String,
        birthDate: String,
        guardianName: String,
        guardianEmail: String,
        guardianPhone: String,
        courseId: String,
        notes: String
    ): Result<AdmissionApplicationEntity> = runCatching {
        require(applicantName.trim().length >= 3) { "Informe o nome completo." }
        require(email.contains('@')) { "Informe um e-mail válido." }
        require(phone.trim().length >= 7) { "Informe um telefone válido." }
        require(courseId.isNotBlank()) { "Selecione um curso." }
        val guardianId = guardianName.takeIf { it.isNotBlank() }?.let {
            val guardian = GuardianEntity(
                id = UUID.randomUUID().toString(),
                schoolId = SeedData.SCHOOL_ID,
                name = guardianName.trim(),
                email = guardianEmail.trim(),
                phone = guardianPhone.trim(),
                relationship = "Responsável"
            )
            dao.upsertGuardian(guardian)
            guardian.id
        }
        val application = AdmissionApplicationEntity(
            id = UUID.randomUUID().toString(),
            schoolId = SeedData.SCHOOL_ID,
            applicantName = applicantName.trim(),
            email = email.trim().lowercase(),
            phone = phone.trim(),
            birthDate = birthDate.trim(),
            guardianId = guardianId,
            courseId = courseId,
            notes = notes.trim()
        )
        dao.upsertAdmissionApplication(application)
        application
    }

    suspend fun reviewAdmission(actor: SessionUser, applicationId: String, approve: Boolean): Result<AdmissionApplicationEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_ADMISSIONS)
        val application = dao.admissionApplication(applicationId) ?: error("Candidatura não encontrada.")
        requireTenant(actor, application.schoolId)
        val status = if (approve) "APPROVED" else "REJECTED"
        if (approve && dao.userByEmail(application.email) == null) {
            val salt = PasswordHasher.generateSalt()
            val newUser = UserEntity(
                id = UUID.randomUUID().toString(),
                schoolId = application.schoolId,
                name = application.applicantName,
                email = application.email,
                passwordHash = PasswordHasher.hash(UUID.randomUUID().toString(), salt),
                passwordSalt = salt,
                role = UserRole.STUDENT.name,
                status = UserStatus.INVITED.name,
                phone = application.phone
            )
            dao.insertUser(newUser)
            application.guardianId?.let { guardianId ->
                dao.guardianById(guardianId)?.let { dao.upsertGuardian(it.copy(studentUserId = newUser.id)) }
            }
            val course = dao.course(application.courseId).first()
            if (course != null) {
                dao.upsertInvoice(InvoiceEntity(
                    id = UUID.randomUUID().toString(),
                    schoolId = application.schoolId,
                    userId = newUser.id,
                    courseId = course.id,
                    number = "ADM-${UUID.randomUUID().toString().take(8).uppercase()}",
                    description = "Matrícula em ${course.title}",
                    amountCents = course.priceCents,
                    dueAt = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000
                ))
            }
        }
        application.copy(status = status, reviewedAt = System.currentTimeMillis(), reviewedBy = actor.id)
            .also { dao.upsertAdmissionApplication(it) }
    }

    suspend fun createClassGroup(actor: SessionUser, name: String, courseId: String, teacherId: String, term: String, startDate: String, endDate: String): Result<ClassGroupEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_ATTENDANCE)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        require(name.trim().length >= 3) { "Informe o nome da turma." }
        require(courseId.isNotBlank() && teacherId.isNotBlank()) { "Selecione curso e professor." }
        ClassGroupEntity(UUID.randomUUID().toString(), schoolId, courseId, teacherId, name.trim(), term.trim(), startDate.trim(), endDate.trim())
            .also { dao.upsertClassGroup(it) }
    }

    suspend fun addStudentToClass(actor: SessionUser, classId: String, studentId: String): Result<ClassMembershipEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_STUDENTS)
        val group = dao.classGroup(classId) ?: error("Turma não encontrada.")
        requireTenant(actor, group.schoolId)
        val student = dao.userById(studentId) ?: error("Aluno não encontrado.")
        require(student.schoolId == group.schoolId && student.role == UserRole.STUDENT.name) { "Aluno inválido para esta escola." }
        ClassMembershipEntity(classId, studentId).also { dao.upsertClassMembership(it) }
    }

    suspend fun openAttendance(actor: SessionUser, classId: String, date: String): Result<AttendanceSessionEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_ATTENDANCE)
        val group = dao.classGroup(classId) ?: error("Turma não encontrada.")
        requireTenant(actor, group.schoolId)
        val normalizedDate = date.takeIf { runCatching { java.time.LocalDate.parse(it) }.isSuccess }
            ?: java.time.LocalDate.now().toString()
        val session = if (!BuildConfig.DEMO_MODE) {
            val remote = requireNotNull(cloudRepository) { "Cliente remoto não configurado." }.openAttendance(classId, normalizedDate)
            AttendanceSessionEntity(remote.id, group.schoolId, classId, date = remote.date, openedBy = actor.id, status = remote.status)
        } else {
            AttendanceSessionEntity(UUID.randomUUID().toString(), group.schoolId, classId, date = normalizedDate, openedBy = actor.id)
        }
        session.also { dao.upsertAttendanceSession(it) }
    }

    suspend fun markAttendance(actor: SessionUser, sessionId: String, studentId: String, status: String, note: String = ""): Result<AttendanceRecordEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_ATTENDANCE)
        val session = dao.attendanceSession(sessionId) ?: error("Sessão de presença não encontrada.")
        requireTenant(actor, session.schoolId)
        val student = dao.userById(studentId) ?: error("Aluno não encontrado.")
        require(student.schoolId == session.schoolId && student.role == UserRole.STUDENT.name) { "Aluno inválido para esta sessão." }
        require(status in setOf("PRESENT", "ABSENT", "LATE", "EXCUSED")) { "Estado de presença inválido." }
        val record = AttendanceRecordEntity(sessionId, studentId, status, note.trim())
        dao.upsertAttendanceRecord(record)
        if (!BuildConfig.DEMO_MODE) {
            val syncResult = runCatching {
                requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                    .markAttendance(sessionId, studentId, status, note.trim())
            }
            if (syncResult.isFailure) {
                val safeNote = note.trim()
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                dao.upsertSyncOperation(
                    SyncQueueEntity(
                        id = UUID.randomUUID().toString(),
                        tenantId = session.schoolId,
                        entityType = "ATTENDANCE_RECORD",
                        entityId = "$sessionId:$studentId",
                        operation = "UPSERT",
                        payloadJson = """{"sessionId":"$sessionId","studentId":"$studentId","status":"$status","note":"$safeNote"}""",
                        lastError = syncResult.exceptionOrNull()?.message
                    )
                )
            }
        }
        if (status == "ABSENT" || status == "LATE") {
            actor.schoolId?.let { schoolId ->
                dao.upsertParentNotification(ParentNotificationEntity(
                    id = UUID.randomUUID().toString(), schoolId = schoolId, studentId = studentId,
                    title = if (status == "ABSENT") "Ausência registada" else "Atraso registado",
                    message = "A escola registou ${if (status == "ABSENT") "uma ausência" else "um atraso"} na aula de hoje.",
                    channel = "EMAIL", status = "QUEUED"
                ))
            }
        }
        record
    }

    suspend fun createTuitionPlan(actor: SessionUser, name: String, billingCycle: String, amountCents: Int, installments: Int, discount: Int): Result<TuitionPlanEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_TUITION)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        require(name.trim().length >= 3 && amountCents > 0) { "Informe nome e valor válidos." }
        TuitionPlanEntity(UUID.randomUUID().toString(), schoolId, name.trim(), billingCycle, amountCents, installments.coerceAtLeast(1), discount.coerceIn(0, 100))
            .also { dao.upsertTuitionPlan(it) }
    }

    suspend fun createInvoice(actor: SessionUser, userId: String, courseId: String, planId: String?, description: String, amountCents: Int, dueAt: Long): Result<InvoiceEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_TUITION)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        val student = dao.userById(userId) ?: error("Aluno não encontrado.")
        require(student.schoolId == schoolId && student.role == UserRole.STUDENT.name) { "Aluno inválido para esta escola." }
        require(description.trim().length >= 3 && amountCents > 0) { "Descrição e valor da cobrança são obrigatórios." }
        if (!BuildConfig.DEMO_MODE) {
            val dueDate = java.time.Instant.ofEpochMilli(dueAt).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
            val remote = requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .createInvoice(userId, description.trim(), amountCents, dueDate).firstOrNull()
                ?: error("O servidor não criou a fatura.")
            val invoice = InvoiceEntity(
                id = remote.id,
                schoolId = schoolId,
                userId = remote.studentId,
                courseId = courseId.ifBlank { "tuition" },
                planId = planId,
                number = remote.number,
                description = remote.description,
                amountCents = remote.amountCents.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                dueAt = java.time.LocalDate.parse(remote.dueDate).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
                status = remote.status
            )
            dao.upsertInvoice(invoice)
            return@runCatching invoice
        }
        val course = dao.course(courseId).first() ?: error("Curso não encontrado.")
        require(course.schoolId == schoolId) { "Curso inválido para esta escola." }
        val number = "TH-${System.currentTimeMillis().toString().takeLast(9)}"
        InvoiceEntity(UUID.randomUUID().toString(), schoolId, userId, courseId, planId, number, description.trim(), amountCents, dueAt)
            .also { dao.upsertInvoice(it) }
    }

    suspend fun markInvoicePaid(actor: SessionUser, invoiceId: String, method: String): Result<InvoiceEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_TUITION)
        val invoice = dao.invoice(invoiceId) ?: error("Fatura não encontrada.")
        requireTenant(actor, invoice.schoolId)
        if (!BuildConfig.DEMO_MODE) {
            val remote = requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .confirmPayment(invoice.id, invoice.amountCents, method)
            val updated = invoice.copy(status = remote.status, paidAt = System.currentTimeMillis())
            dao.upsertInvoice(updated)
            return@runCatching updated
        }
        val payment = PaymentEntity(UUID.randomUUID().toString(), invoice.schoolId, invoice.userId, invoice.courseId, invoice.amountCents, "APPROVED", method)
        dao.upsertPayment(payment)
        dao.upsertEnrollment(EnrollmentEntity(invoice.userId, invoice.courseId))
        invoice.copy(status = "PAID", paidAt = System.currentTimeMillis(), paymentId = payment.id).also { dao.upsertInvoice(it) }
    }

    suspend fun createSchoolCoupon(actor: SessionUser, code: String, type: String, value: Int, validUntil: Long, maxUses: Int): Result<SchoolCouponEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_TUITION)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        require(code.trim().length >= 4) { "O cupom deve ter pelo menos 4 caracteres." }
        require(type in setOf("PERCENTAGE", "FIXED")) { "Tipo de desconto inválido." }
        require(value > 0) { "Informe o valor do desconto." }
        SchoolCouponEntity(UUID.randomUUID().toString(), schoolId, code.trim().uppercase(), type, value, validUntil, maxUses.coerceAtLeast(1))
            .also { dao.upsertSchoolCoupon(it) }
    }

    suspend fun saveGrade(actor: SessionUser, classId: String, studentId: String, assessment: String, score: Double, maxScore: Double, term: String, feedback: String): Result<GradeEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_GRADES)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        val group = dao.classGroup(classId) ?: error("Turma não encontrada.")
        val student = dao.userById(studentId) ?: error("Aluno não encontrado.")
        require(group.schoolId == schoolId && student.schoolId == schoolId) { "Turma ou aluno pertence a outra escola." }
        require(score >= 0 && maxScore > 0 && score <= maxScore) { "Nota inválida." }
        val grade = if (!BuildConfig.DEMO_MODE) {
            val remote = requireNotNull(cloudRepository) { "Cliente remoto não configurado." }
                .recordGrade(classId, studentId, assessment.trim(), score, maxScore, term.trim(), feedback.trim())
            GradeEntity(remote.id, schoolId, classId, studentId, remote.assessmentName, remote.score, remote.maxScore, term = remote.periodName, feedback = remote.feedback.orEmpty(), createdBy = actor.id)
        } else {
            GradeEntity(UUID.randomUUID().toString(), schoolId, classId, studentId, assessment.trim(), score, maxScore, term = term.trim(), feedback = feedback.trim(), createdBy = actor.id)
        }
        grade.also { dao.upsertGrade(it) }
    }

    suspend fun sendGuardianNotification(actor: SessionUser, studentId: String, guardianId: String?, title: String, message: String, channel: String): Result<ParentNotificationEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.NOTIFY_GUARDIANS)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        val student = dao.userById(studentId) ?: error("Aluno não encontrado.")
        require(student.schoolId == schoolId) { "Aluno pertence a outra escola." }
        require(title.isNotBlank() && message.isNotBlank()) { "Informe título e mensagem." }
        ParentNotificationEntity(UUID.randomUUID().toString(), schoolId, guardianId, studentId, title.trim(), message.trim(), channel, "SENT", sentAt = System.currentTimeMillis())
            .also { dao.upsertParentNotification(it) }
    }

    suspend fun registerVideo(actor: SessionUser, courseId: String, title: String, sourceType: String, sourceUrl: String): Result<VideoAssetEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_VIDEO)
        val schoolId = actor.schoolId ?: error("Escola não encontrada.")
        val course = dao.course(courseId).first() ?: error("Curso não encontrado.")
        require(course.schoolId == schoolId) { "Curso pertence a outra escola." }
        require(title.trim().length >= 3 && sourceUrl.isNotBlank()) { "Informe título e origem do vídeo." }
        val status = if (sourceType in setOf("YOUTUBE", "VIMEO")) "READY" else "UPLOADING"
        VideoAssetEntity(UUID.randomUUID().toString(), schoolId, courseId, teacherId = actor.id, title = title.trim(), sourceType = sourceType, sourceUrl = sourceUrl.trim(), status = status, progressPercent = if (status == "READY") 100 else 5)
            .also { dao.upsertVideoAsset(it) }
    }

    suspend fun advanceVideoProcessing(actor: SessionUser, videoId: String): Result<VideoAssetEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_VIDEO)
        val current = dao.videoAsset(videoId) ?: error("Vídeo não encontrado.")
        requireTenant(actor, current.schoolId)
        val progress = (current.progressPercent + 35).coerceAtMost(100)
        current.copy(progressPercent = progress, status = if (progress == 100) "READY" else "TRANSCODING")
            .also { dao.upsertVideoAsset(it) }
    }

    suspend fun toggleIntegration(actor: SessionUser, integrationId: String): Result<IntegrationConfigEntity> = runCatching {
        requirePermission(actor, AccessRuleEngine.Permission.MANAGE_INTEGRATIONS)
        val current = dao.integrationConfig(integrationId) ?: error("Integração não encontrada.")
        requireTenant(actor, current.schoolId)
        current.copy(enabled = !current.enabled, status = if (!current.enabled) "CONNECTED" else "DISCONNECTED", credentialHint = if (!current.enabled) "Configuração de demonstração" else "Não configurado", updatedAt = System.currentTimeMillis())
            .also { dao.upsertIntegrationConfig(it) }
    }

    private fun requirePermission(actor: SessionUser, permission: AccessRuleEngine.Permission) {
        require(AccessRuleEngine.can(actor.role, permission)) { "Não possui permissão para esta operação." }
    }

    private fun requireTenant(actor: SessionUser, schoolId: String) {
        if (actor.role != UserRole.SUPER_ADMIN) require(actor.schoolId == schoolId) { "Acesso negado a dados de outra escola." }
    }

    suspend fun deleteNote(userId: String, noteId: String) = dao.deleteNote(noteId, userId)
    suspend fun markNotificationRead(userId: String, notificationId: String) = dao.markNotificationRead(notificationId, userId)

    private fun UserEntity.toSession() = SessionUser(
        id = id,
        schoolId = schoolId,
        name = name,
        email = email,
        role = runCatching { UserRole.valueOf(role) }.getOrElse { error("Função de utilizador inválida: $role") },
        status = runCatching { UserStatus.valueOf(status) }.getOrElse { error("Estado de utilizador inválido: $status") }
    )
}
