package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryList
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.AppPrincipal
import com.theos.platform.security.Role
import java.text.Normalizer
import java.util.UUID

class LmsRepository(private val database: DatabaseFactory) {
    fun listCourses(principal: AppPrincipal): List<CourseDto> = database.tenant(principal) { connection ->
        val visibility = when (principal.role) {
            Role.STUDENT, Role.GUARDIAN -> "AND c.status = 'PUBLISHED'"
            Role.TEACHER -> "AND (c.status = 'PUBLISHED' OR c.teacher_user_id = ?)"
            else -> ""
        }
        connection.queryList(
            """
            SELECT c.id, c.title, c.status, c.price_cents,
                   count(ce.id)::int AS student_count,
                   CASE WHEN count(ce.id) = 0 THEN NULL ELSE avg(ce.progress)::double precision END AS average_progress
            FROM courses c
            LEFT JOIN course_enrollments ce ON ce.course_id = c.id AND ce.tenant_id = c.tenant_id
            WHERE c.tenant_id = ?
            $visibility
            GROUP BY c.id, c.title, c.status, c.price_cents
            ORDER BY c.updated_at DESC
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId))
                if (principal.role == Role.TEACHER) setObject(2, UUID.fromString(principal.userId))
            }
        ) {
            CourseDto(uuid("id"), getString("title"), getString("status"), getLong("price_cents"), getInt("student_count"), getObject("average_progress")?.let { getDouble("average_progress") })
        }
    }

    fun createCourse(principal: AppPrincipal, request: CreateCourseRequest): CourseDto = database.tenant(principal) { connection ->
        if (request.title.trim().length < 4) throw ValidationException("Informe um título de curso válido.")
        if (request.description.trim().length < 20) throw ValidationException("A descrição deve conter pelo menos 20 caracteres.")
        val id = UUID.randomUUID()
        val slugBase = Normalizer.normalize(request.title.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), "-").trim('-').take(70)
        val slug = "$slugBase-${id.toString().take(6)}"
        connection.execute(
            """
            INSERT INTO courses(id, tenant_id, teacher_user_id, title, slug, description, category, price_cents, status, certificate_enabled)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'DRAFT', ?)
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(principal.userId))
            setString(4, request.title.trim()); setString(5, slug); setString(6, request.description.trim()); setString(7, request.category.trim())
            setLong(8, request.priceCents.coerceAtLeast(0)); setBoolean(9, request.certificateEnabled)
        }
        CourseDto(id.toString(), request.title.trim(), "DRAFT", request.priceCents.coerceAtLeast(0))
    }

    fun publish(principal: AppPrincipal, courseId: String): CourseDto = database.tenant(principal) { connection ->
        val ownershipFilter = if (principal.role == Role.TEACHER) " AND teacher_user_id = ?" else ""
        val course = connection.queryOne(
            "SELECT id, title, status, price_cents FROM courses WHERE tenant_id = ? AND id = ?$ownershipFilter FOR UPDATE",
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(courseId))
                if (principal.role == Role.TEACHER) setObject(3, UUID.fromString(principal.userId))
            }
        ) { CourseDto(uuid("id"), getString("title"), getString("status"), getLong("price_cents")) }
            ?: throw NotFoundException("Curso não encontrado.")
        val lessonCount = connection.queryOne(
            "SELECT count(*) FROM lessons l JOIN course_modules m ON m.id = l.module_id AND m.tenant_id = l.tenant_id WHERE m.tenant_id = ? AND m.course_id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(courseId)) }
        ) { getInt(1) } ?: 0
        if (lessonCount == 0) throw ConflictException("Adicione pelo menos uma aula antes de publicar.")
        connection.execute("UPDATE courses SET status='PUBLISHED', updated_at=now() WHERE tenant_id=? AND id=?") {
            setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(courseId))
        }
        course.copy(status = "PUBLISHED")
    }
}
