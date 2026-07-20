package com.theoslms.app.data.repository

import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.model.UserStatus
import com.theoslms.app.data.local.ClassGroupEntity
import com.theoslms.app.data.local.CourseEntity
import com.theoslms.app.data.local.InvoiceEntity
import com.theoslms.app.data.local.SchoolEntity
import com.theoslms.app.data.local.TheosDao
import com.theoslms.app.data.local.UserEntity
import com.theoslms.app.data.preferences.SessionStore
import com.theoslms.app.data.remote.*
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first

/**
 * Cloud gateway plus Room cache adapter.
 *
 * The server remains authoritative. Room stores a presentation cache so the existing Compose
 * screens remain usable during short network interruptions while the deeper domain sync evolves.
 */
class CloudRepository(
    private val api: RemoteApiClient,
    private val sessionStore: SessionStore,
    private val dao: TheosDao
) {
    suspend fun login(tenantSlug: String, email: String, password: String): SessionUser =
        api.login(tenantSlug, email.trim(), password).persistAndRefresh()

    suspend fun registerStudent(tenantSlug: String, name: String, email: String, password: String): SessionUser =
        api.registerStudent(tenantSlug, name.trim(), email.trim(), password).persistAndRefresh()

    suspend fun dashboard() = api.dashboard()
    suspend fun students() = api.students()
    suspend fun classes() = api.classes()
    suspend fun invoices() = api.invoices()
    suspend fun courses() = api.courses()
    suspend fun createCourse(title: String, description: String, category: String, priceCents: Int, certificateEnabled: Boolean) =
        api.createCourse(CreateRemoteCourseRequestDto(title, description, category, priceCents.toLong(), certificateEnabled))

    suspend fun updateBrand(name: String, primaryColor: String, secondaryColor: String) =
        api.updateBrand(UpdateRemoteTenantBrandRequestDto(name, primaryColor, secondaryColor))

    suspend fun openAttendance(classId: String, date: String) =
        api.openAttendance(OpenRemoteAttendanceRequestDto(classId = classId, date = date))

    suspend fun markAttendance(sessionId: String, studentId: String, status: String, note: String) =
        api.markAttendance(sessionId, listOf(RemoteAttendanceMarkDto(studentId, status, note.takeIf { it.isNotBlank() })))

    suspend fun createInvoice(studentId: String, description: String, amountCents: Int, dueDate: String) =
        api.createInvoice(CreateRemoteInvoiceRequestDto(studentId, description, amountCents.toLong(), dueDate))

    suspend fun confirmPayment(invoiceId: String, amountCents: Int, method: String) =
        api.confirmPayment(
            RecordRemotePaymentRequestDto(
                invoiceId = invoiceId,
                gateway = "MANUAL",
                gatewayPaymentId = "android-${System.currentTimeMillis()}-$invoiceId",
                amountCents = amountCents.toLong(),
                method = method
            )
        )

    suspend fun recordGrade(
        classId: String,
        studentId: String,
        assessmentName: String,
        score: Double,
        maxScore: Double,
        termName: String,
        feedback: String
    ) = api.recordGrade(
        RecordRemoteGradeRequestDto(
            classId = classId,
            studentId = studentId,
            termName = termName.takeIf { it.isNotBlank() },
            assessmentName = assessmentName,
            score = score,
            maxScore = maxScore,
            feedback = feedback.takeIf { it.isNotBlank() }
        )
    )

    suspend fun refreshPresentationCache() {
        val tenantId = sessionStore.tenantId.firstOrNullValue() ?: return
        val currentUserId = sessionStore.userId.firstOrNullValue() ?: return
        val school = dao.schoolSnapshot(tenantId) ?: return

        runCatching { api.courses() }.getOrNull()?.let { remote ->
            dao.insertCourses(remote.map { course ->
                CourseEntity(
                    id = course.id,
                    schoolId = tenantId,
                    teacherId = currentUserId,
                    slug = "cloud-${course.id}",
                    title = course.title,
                    subtitle = "Conteúdo sincronizado com a Theos Cloud",
                    description = "Curso gerido pela instituição e sincronizado pelo backend multi-tenant.",
                    category = "Formação",
                    level = "Todos os níveis",
                    durationHours = 0,
                    priceCents = course.priceCents.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                    rating = 0.0,
                    studentsCount = course.studentCount,
                    status = course.status,
                    accent = school.primaryColor,
                    certificateEnabled = true,
                    featured = false
                )
            })
        }

        runCatching { api.students() }.getOrNull()?.let { remote ->
            dao.insertUsers(remote.map { student ->
                UserEntity(
                    id = student.id,
                    schoolId = tenantId,
                    name = student.name,
                    email = "student-${student.id}@cloud.invalid",
                    passwordHash = "REMOTE",
                    passwordSalt = "REMOTE",
                    role = UserRole.STUDENT.name,
                    status = student.status,
                    phone = ""
                )
            })
        }

        runCatching { api.classes() }.getOrNull()?.let { remote ->
            dao.insertClassGroups(remote.map { group ->
                ClassGroupEntity(
                    id = group.id,
                    schoolId = tenantId,
                    courseId = "academic-${group.gradeLevel.lowercase().replace(' ', '-')}",
                    teacherId = currentUserId,
                    name = group.name,
                    term = "${group.academicYear} • ${group.gradeLevel} • ${group.shift}",
                    startDate = "${group.academicYear}-01-01",
                    endDate = "${group.academicYear}-12-31",
                    capacity = maxOf(group.studentCount, 40),
                    status = "ACTIVE"
                )
            })
        }

        runCatching { api.invoices() }.getOrNull()?.let { remote ->
            dao.insertInvoices(remote.map { invoice ->
                InvoiceEntity(
                    id = invoice.id,
                    schoolId = tenantId,
                    userId = invoice.studentId,
                    courseId = "tuition",
                    number = invoice.number,
                    description = invoice.description,
                    amountCents = invoice.amountCents.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                    dueAt = invoice.dueDate.toEpochMillisOrNow(),
                    status = invoice.status
                )
            })
        }
    }

    private suspend fun RemoteSessionDto.persistAndRefresh(): SessionUser {
        val primary = tenant.primaryColor.toColorLongOrDefault(0xFF14213D)
        dao.insertSchools(
            listOf(
                SchoolEntity(
                    id = tenant.id,
                    name = tenant.name,
                    slug = tenant.slug,
                    slogan = "Formação e gestão conectadas.",
                    email = "",
                    phone = "",
                    primaryColor = primary,
                    secondaryColor = 0xFFD4A017
                )
            )
        )
        dao.insertUsers(
            listOf(
                UserEntity(
                    id = user.id,
                    schoolId = tenant.id,
                    name = user.name,
                    email = user.email,
                    passwordHash = "REMOTE",
                    passwordSalt = "REMOTE",
                    role = user.role,
                    status = user.status,
                    lastLoginAt = System.currentTimeMillis()
                )
            )
        )
        sessionStore.saveRemoteSession(
            userId = user.id,
            tenantId = tenant.id,
            tenantSlug = tenant.slug,
            accessToken = accessToken,
            refreshToken = refreshToken
        )
        refreshPresentationCache()
        return SessionUser(
            id = user.id,
            schoolId = tenant.id,
            name = user.name,
            email = user.email,
            role = runCatching { UserRole.valueOf(user.role) }.getOrElse { error("Perfil remoto não suportado: ${user.role}") },
            status = runCatching { UserStatus.valueOf(user.status) }.getOrElse { error("Estado remoto inválido: ${user.status}") }
        )
    }

    private fun String?.toColorLongOrDefault(fallback: Long): Long {
        val rgb = this?.removePrefix("#")?.toLongOrNull(16) ?: return fallback
        return 0xFF000000L or rgb
    }

    private fun String.toEpochMillisOrNow(): Long = runCatching {
        LocalDate.parse(this).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    }.getOrDefault(System.currentTimeMillis())

    private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.firstOrNullValue(): T? =
        runCatching { first() }.getOrNull()
}
