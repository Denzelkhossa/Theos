package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryList
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.AppPrincipal
import com.theos.platform.security.Role
import java.sql.Date
import java.util.UUID

class AcademicRepository(private val database: DatabaseFactory) {
    fun listStudents(principal: AppPrincipal, cursor: String?, limit: Int): Pair<List<StudentDto>, String?> =
        database.tenant(principal) { connection ->
            val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val safeLimit = limit.coerceIn(1, 100)
            val rows = connection.queryList(
                """
                SELECT s.id, s.registration_number, s.full_name, s.email, s.status,
                       c.name AS class_name, c.id AS class_id
                FROM students s
                LEFT JOIN enrollments e ON e.student_id = s.id AND e.tenant_id = s.tenant_id AND e.status = 'ACTIVE'
                LEFT JOIN classes c ON c.id = e.class_id AND c.tenant_id = e.tenant_id
                WHERE s.tenant_id = ?
                ORDER BY s.full_name, s.id
                LIMIT ? OFFSET ?
                """.trimIndent(),
                {
                    setObject(1, UUID.fromString(principal.tenantId)); setInt(2, safeLimit + 1); setInt(3, offset)
                }
            ) {
                StudentDto(uuid("id"), getString("registration_number"), getString("full_name"), getString("email"), getString("status"), getString("class_name"), getObject("class_id")?.toString())
            }
            val hasNext = rows.size > safeLimit
            rows.take(safeLimit) to if (hasNext) (offset + safeLimit).toString() else null
        }

    fun createStudent(principal: AppPrincipal, request: CreateStudentRequest): StudentDto = database.tenant(principal) { connection ->
        if (request.name.trim().length < 3) throw ValidationException("Informe o nome completo.")
        val studentId = UUID.randomUUID()
        val registration = "${java.time.Year.now().value}-${studentId.toString().take(7).uppercase()}"
        connection.execute(
            """
            INSERT INTO students(id, tenant_id, registration_number, full_name, email, birth_date, status, admission_date)
            VALUES (?, ?, ?, ?, ?, ?, 'APPLICANT', current_date)
            """.trimIndent()
        ) {
            setObject(1, studentId); setObject(2, UUID.fromString(principal.tenantId)); setString(3, registration)
            setString(4, request.name.trim()); setString(5, request.email?.trim()?.lowercase())
            setDate(6, request.birthDate?.takeIf(String::isNotBlank)?.let(Date::valueOf))
        }
        if (!request.guardianName.isNullOrBlank()) {
            val guardianId = UUID.randomUUID()
            connection.execute(
                "INSERT INTO guardians(id, tenant_id, name, email, phone, relationship, financial_responsible) VALUES (?, ?, ?, ?, ?, 'Responsável', true)"
            ) {
                setObject(1, guardianId); setObject(2, UUID.fromString(principal.tenantId)); setString(3, request.guardianName.trim())
                setString(4, request.guardianEmail?.trim()); setString(5, request.guardianPhone?.trim())
            }
            connection.execute(
                "INSERT INTO student_guardians(tenant_id, student_id, guardian_id, relationship, is_primary) VALUES (?, ?, ?, 'Responsável', true)"
            ) {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, studentId); setObject(3, guardianId)
            }
        }
        StudentDto(studentId.toString(), registration, request.name.trim(), request.email?.trim(), "APPLICANT", null)
    }

    fun listClasses(principal: AppPrincipal): List<ClassDto> = database.tenant(principal) { connection ->
        connection.queryList(
            """
            SELECT c.id, c.name, gl.name AS grade_level, sh.name AS shift, ay.year,
                   count(e.id) FILTER (WHERE e.status = 'ACTIVE')::int AS student_count
            FROM classes c
            JOIN grade_levels gl ON gl.id = c.grade_level_id AND gl.tenant_id = c.tenant_id
            JOIN shifts sh ON sh.id = c.shift_id AND sh.tenant_id = c.tenant_id
            JOIN academic_years ay ON ay.id = c.academic_year_id AND ay.tenant_id = c.tenant_id
            LEFT JOIN enrollments e ON e.class_id = c.id AND e.tenant_id = c.tenant_id
            WHERE c.tenant_id = ? AND c.status IN ('PLANNED','ACTIVE')
              AND (? <> 'TEACHER' OR EXISTS (
                    SELECT 1 FROM teacher_assignments ta
                    WHERE ta.tenant_id = c.tenant_id
                      AND ta.class_id = c.id
                      AND ta.teacher_user_id = ?
                      AND (ta.starts_on IS NULL OR ta.starts_on <= current_date)
                      AND (ta.ends_on IS NULL OR ta.ends_on >= current_date)
              ))
            GROUP BY c.id, c.name, gl.name, sh.name, ay.year, gl.sequence
            ORDER BY ay.year DESC, gl.sequence, c.name
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId))
                setString(2, principal.role.name)
                setObject(3, UUID.fromString(principal.userId))
            }
        ) { ClassDto(uuid("id"), getString("name"), getString("grade_level"), getString("shift"), getInt("year"), getInt("student_count")) }
    }

    fun setup(principal: AppPrincipal): AcademicSetupDto = database.tenant(principal) { connection ->
        val tenant = UUID.fromString(principal.tenantId)
        val years = connection.queryList(
            "SELECT id, name, year FROM academic_years WHERE tenant_id = ? ORDER BY year DESC",
            { setObject(1, tenant) }
        ) { AcademicReferenceDto(uuid("id"), getString("name"), year = getInt("year")) }
        val levels = connection.queryList(
            "SELECT id, name, code FROM grade_levels WHERE tenant_id = ? AND active = true ORDER BY sequence, name",
            { setObject(1, tenant) }
        ) { AcademicReferenceDto(uuid("id"), getString("name"), getString("code")) }
        val shifts = connection.queryList(
            "SELECT id, name FROM shifts WHERE tenant_id = ? ORDER BY starts_at, name",
            { setObject(1, tenant) }
        ) { AcademicReferenceDto(uuid("id"), getString("name")) }
        val subjects = connection.queryList(
            """
            SELECT DISTINCT s.id, s.name, s.code
            FROM subjects s
            WHERE s.tenant_id = ? AND s.active = true
              AND (? <> 'TEACHER' OR EXISTS (
                    SELECT 1 FROM teacher_assignments ta
                    WHERE ta.tenant_id = s.tenant_id
                      AND ta.subject_id = s.id
                      AND ta.teacher_user_id = ?
                      AND (ta.starts_on IS NULL OR ta.starts_on <= current_date)
                      AND (ta.ends_on IS NULL OR ta.ends_on >= current_date)
              ))
            ORDER BY s.name
            """.trimIndent(),
            {
                setObject(1, tenant); setString(2, principal.role.name); setObject(3, UUID.fromString(principal.userId))
            }
        ) { AcademicReferenceDto(uuid("id"), getString("name"), getString("code")) }
        val rooms = connection.queryList(
            "SELECT id, name, code FROM rooms WHERE tenant_id = ? ORDER BY name",
            { setObject(1, tenant) }
        ) { AcademicReferenceDto(uuid("id"), getString("name"), getString("code")) }
        val periods = connection.queryList(
            """
            SELECT p.id, p.name, p.sequence::text AS code, ay.year
            FROM academic_periods p
            JOIN academic_years ay ON ay.id = p.academic_year_id AND ay.tenant_id = p.tenant_id
            WHERE p.tenant_id = ?
            ORDER BY ay.year DESC, p.sequence
            """.trimIndent(),
            { setObject(1, tenant) }
        ) { AcademicReferenceDto(uuid("id"), getString("name"), getString("code"), getInt("year")) }
        AcademicSetupDto(years, levels, shifts, subjects, rooms, periods)
    }

    fun createClass(principal: AppPrincipal, request: CreateClassRequest): ClassDto = database.tenant(principal) { connection ->
        if (request.name.trim().length < 2) throw ValidationException("Informe o nome da turma.")
        val year = connection.queryOne(
            "SELECT year FROM academic_years WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.academicYearId)) }
        ) { getInt("year") } ?: throw NotFoundException("Ano letivo não encontrado.")
        val level = connection.queryOne(
            "SELECT name FROM grade_levels WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.gradeLevelId)) }
        ) { getString("name") } ?: throw NotFoundException("Nível de ensino não encontrado.")
        val shift = connection.queryOne(
            "SELECT name FROM shifts WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.shiftId)) }
        ) { getString("name") } ?: throw NotFoundException("Turno não encontrado.")
        val id = UUID.randomUUID()
        val code = request.name.uppercase().replace(Regex("[^A-Z0-9]+"), "-").trim('-').take(20) + "-${id.toString().take(4).uppercase()}"
        connection.execute(
            """
            INSERT INTO classes(id, tenant_id, academic_year_id, grade_level_id, shift_id, room_id, name, code, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.academicYearId))
            setObject(4, UUID.fromString(request.gradeLevelId)); setObject(5, UUID.fromString(request.shiftId))
            setObject(6, request.roomId?.let(UUID::fromString)); setString(7, request.name.trim()); setString(8, code); setInt(9, request.capacity.coerceIn(1, 200))
        }
        ClassDto(id.toString(), request.name.trim(), level, shift, year, 0)
    }

    fun enrollStudent(principal: AppPrincipal, request: CreateEnrollmentRequest): EnrollmentDto = database.tenant(principal) { connection ->
        val tenantId = UUID.fromString(principal.tenantId)
        val student = connection.queryOne(
            "SELECT id, status FROM students WHERE tenant_id = ? AND id = ? FOR UPDATE",
            { setObject(1, tenantId); setObject(2, UUID.fromString(request.studentId)) }
        ) { uuid("id") to getString("status") } ?: throw NotFoundException("Aluno não encontrado.")
        if (student.second in setOf("TRANSFERRED", "GRADUATED", "CANCELLED")) {
            throw ConflictException("O estado atual do aluno não permite uma nova matrícula.")
        }
        val classInfo = connection.queryOne(
            """
            SELECT c.id, c.capacity, count(e.id) FILTER (WHERE e.status = 'ACTIVE')::int AS enrolled
            FROM classes c
            LEFT JOIN enrollments e ON e.class_id = c.id AND e.tenant_id = c.tenant_id
            WHERE c.tenant_id = ? AND c.id = ? AND c.status = 'ACTIVE'
            GROUP BY c.id, c.capacity
            FOR UPDATE OF c
            """.trimIndent(),
            { setObject(1, tenantId); setObject(2, UUID.fromString(request.classId)) }
        ) { Triple(uuid("id"), getInt("capacity"), getInt("enrolled")) }
            ?: throw NotFoundException("Turma não encontrada ou inativa.")
        if (classInfo.third >= classInfo.second) throw ConflictException("A turma atingiu a capacidade máxima.")

        val enrollmentId = connection.queryOne(
            "SELECT id FROM enrollments WHERE tenant_id = ? AND student_id = ? AND class_id = ?",
            { setObject(1, tenantId); setObject(2, UUID.fromString(request.studentId)); setObject(3, UUID.fromString(request.classId)) }
        ) { uuid("id") } ?: UUID.randomUUID().toString()
        connection.execute(
            """
            INSERT INTO enrollments(id, tenant_id, student_id, class_id, status)
            VALUES (?, ?, ?, ?, 'ACTIVE')
            ON CONFLICT (tenant_id, student_id, class_id)
            DO UPDATE SET status = 'ACTIVE', left_at = NULL
            """.trimIndent()
        ) {
            setObject(1, UUID.fromString(enrollmentId)); setObject(2, tenantId)
            setObject(3, UUID.fromString(request.studentId)); setObject(4, UUID.fromString(request.classId))
        }
        connection.execute("UPDATE students SET status = 'ACTIVE', updated_at = now() WHERE tenant_id = ? AND id = ?") {
            setObject(1, tenantId); setObject(2, UUID.fromString(request.studentId))
        }
        val enrolledAt = connection.queryOne(
            "SELECT enrolled_at FROM enrollments WHERE tenant_id = ? AND id = ?",
            { setObject(1, tenantId); setObject(2, UUID.fromString(enrollmentId)) }
        ) { getTimestamp("enrolled_at").toInstant().toString() } ?: java.time.Instant.now().toString()
        EnrollmentDto(enrollmentId, request.studentId, request.classId, "ACTIVE", enrolledAt)
    }

    fun openAttendance(principal: AppPrincipal, request: OpenAttendanceRequest): AttendanceSessionDto = database.tenant(principal) { connection ->
        val classExists = connection.queryOne(
            "SELECT 1 FROM classes WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId)) }
        ) { getInt(1) } != null
        if (!classExists) throw NotFoundException("Turma não encontrada.")
        requireTeacherAssignment(connection, principal, request.classId, request.subjectId)
        val sessionDate = runCatching { Date.valueOf(request.date) }
            .getOrElse { throw ValidationException("Data da chamada inválida. Use AAAA-MM-DD.") }
        val existing = connection.queryOne(
            """
            SELECT id, status FROM attendance_sessions
            WHERE tenant_id = ? AND class_id = ? AND session_date = ?
              AND subject_id IS NOT DISTINCT FROM ? AND status IN ('OPEN','REOPENED')
            ORDER BY opened_at DESC LIMIT 1
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId))
                setDate(3, sessionDate); setObject(4, request.subjectId?.let(UUID::fromString))
            }
        ) { uuid("id") to getString("status") }
        if (existing != null) return@tenant AttendanceSessionDto(existing.first, request.classId, request.date, existing.second)

        val id = UUID.randomUUID()
        connection.execute(
            """
            INSERT INTO attendance_sessions(id, tenant_id, class_id, subject_id, teacher_user_id, session_date, lesson_content, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN')
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.classId))
            setObject(4, request.subjectId?.let(UUID::fromString)); setObject(5, UUID.fromString(principal.userId)); setDate(6, sessionDate)
            setString(7, request.lessonContent?.trim()?.takeIf(String::isNotBlank))
        }
        AttendanceSessionDto(id.toString(), request.classId, request.date, "OPEN")
    }

    fun markAttendance(principal: AppPrincipal, sessionId: String, marks: List<AttendanceMarkRequest>): AttendanceSessionDto =
        database.tenant(principal) { connection ->
            val session = connection.queryOne(
                "SELECT class_id, subject_id, teacher_user_id, session_date, status FROM attendance_sessions WHERE tenant_id = ? AND id = ?",
                { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)) }
            ) {
                AttendanceSessionRecord(
                    classId = uuid("class_id"),
                    subjectId = getObject("subject_id")?.toString(),
                    teacherUserId = uuid("teacher_user_id"),
                    date = getDate("session_date").toString(),
                    status = getString("status")
                )
            } ?: throw NotFoundException("Sessão de presença não encontrada.")
            if (session.status == "CLOSED") throw ConflictException("A chamada já foi fechada.")
            if (principal.role == Role.TEACHER && session.teacherUserId != principal.userId) {
                requireTeacherAssignment(connection, principal, session.classId, session.subjectId)
            }
            if (marks.isEmpty()) throw ValidationException("Informe ao menos um aluno na chamada.")
            if (marks.size > 500) throw ValidationException("A chamada excede o limite de 500 alunos por envio.")
            if (marks.map { it.studentId }.distinct().size != marks.size) throw ValidationException("Há alunos duplicados na chamada.")
            val validStatuses = setOf("PRESENT", "ABSENT", "LATE", "EXCUSED")
            marks.forEach { mark ->
                if (mark.status !in validStatuses) throw ValidationException("Status de presença inválido.")
                val enrolled = connection.queryOne(
                    "SELECT 1 FROM enrollments WHERE tenant_id = ? AND class_id = ? AND student_id = ? AND status = 'ACTIVE'",
                    {
                        setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(session.classId)); setObject(3, UUID.fromString(mark.studentId))
                    }
                ) { getInt(1) } != null
                if (!enrolled) throw ValidationException("Um dos alunos não pertence à turma da chamada.")
                connection.execute(
                    """
                    INSERT INTO attendance_records(tenant_id, session_id, student_id, status, note, marked_by)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON CONFLICT (tenant_id, session_id, student_id)
                    DO UPDATE SET status = excluded.status, note = excluded.note, marked_by = excluded.marked_by, marked_at = now()
                    """.trimIndent()
                ) {
                    setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)); setObject(3, UUID.fromString(mark.studentId))
                    setString(4, mark.status); setString(5, mark.note); setObject(6, UUID.fromString(principal.userId))
                }
            }
            AttendanceSessionDto(sessionId, session.classId, session.date, session.status, marks)
        }

    fun closeAttendance(principal: AppPrincipal, sessionId: String): AttendanceSessionDto = database.tenant(principal) { connection ->
        val session = connection.queryOne(
            "SELECT class_id, subject_id, teacher_user_id, session_date, status FROM attendance_sessions WHERE tenant_id = ? AND id = ? FOR UPDATE",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)) }
        ) {
            AttendanceSessionRecord(uuid("class_id"), getObject("subject_id")?.toString(), uuid("teacher_user_id"), getDate("session_date").toString(), getString("status"))
        } ?: throw NotFoundException("Sessão de presença não encontrada.")
        if (principal.role == Role.TEACHER && session.teacherUserId != principal.userId) {
            requireTeacherAssignment(connection, principal, session.classId, session.subjectId)
        }
        if (session.status != "CLOSED") {
            connection.execute("UPDATE attendance_sessions SET status = 'CLOSED', closed_at = now() WHERE tenant_id = ? AND id = ?") {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId))
            }
        }
        val records = connection.queryList(
            "SELECT student_id, status, note FROM attendance_records WHERE tenant_id = ? AND session_id = ? ORDER BY student_id",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)) }
        ) { AttendanceMarkRequest(uuid("student_id"), getString("status"), getString("note")) }
        AttendanceSessionDto(sessionId, session.classId, session.date, "CLOSED", records)
    }

    fun saveDiary(principal: AppPrincipal, request: ClassDiaryRequest): ClassDiaryEntryDto = database.tenant(principal) { connection ->
        if (request.taughtContent.trim().length < 3) throw ValidationException("Informe o conteúdo ministrado.")
        val entryDate = runCatching { Date.valueOf(request.date) }
            .getOrElse { throw ValidationException("Data do diário inválida. Use AAAA-MM-DD.") }
        requireTeacherAssignment(connection, principal, request.classId, request.subjectId)
        val subjectName = connection.queryOne(
            "SELECT name FROM subjects WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.subjectId)) }
        ) { getString("name") } ?: throw NotFoundException("Disciplina não encontrada.")
        val teacherName = connection.queryOne(
            "SELECT name FROM users WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId)) }
        ) { getString("name") } ?: throw NotFoundException("Professor não encontrado.")
        val id = connection.queryOne(
            "SELECT id FROM class_diary_entries WHERE tenant_id = ? AND class_id = ? AND subject_id = ? AND teacher_user_id = ? AND entry_date = ?",
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId)); setObject(3, UUID.fromString(request.subjectId))
                setObject(4, UUID.fromString(principal.userId)); setDate(5, entryDate)
            }
        ) { uuid("id") } ?: UUID.randomUUID().toString()
        connection.execute(
            """
            INSERT INTO class_diary_entries(
                id, tenant_id, class_id, subject_id, teacher_user_id, entry_date,
                planned_content, taught_content, homework, observations
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tenant_id, class_id, subject_id, teacher_user_id, entry_date)
            DO UPDATE SET planned_content = excluded.planned_content, taught_content = excluded.taught_content,
                          homework = excluded.homework, observations = excluded.observations, updated_at = now()
            """.trimIndent()
        ) {
            setObject(1, UUID.fromString(id)); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.classId))
            setObject(4, UUID.fromString(request.subjectId)); setObject(5, UUID.fromString(principal.userId)); setDate(6, entryDate)
            setString(7, request.plannedContent?.trim()?.takeIf(String::isNotBlank)); setString(8, request.taughtContent.trim())
            setString(9, request.homework?.trim()?.takeIf(String::isNotBlank)); setString(10, request.observations?.trim()?.takeIf(String::isNotBlank))
        }
        ClassDiaryEntryDto(id, request.classId, request.subjectId, subjectName, request.date, request.plannedContent, request.taughtContent.trim(), request.homework, request.observations, teacherName)
    }

    fun listDiary(principal: AppPrincipal, classId: String): List<ClassDiaryEntryDto> = database.tenant(principal) { connection ->
        requireTeacherAssignment(connection, principal, classId, null)
        connection.queryList(
            """
            SELECT d.id, d.class_id, d.subject_id, s.name AS subject_name, d.entry_date,
                   d.planned_content, d.taught_content, d.homework, d.observations, u.name AS teacher_name
            FROM class_diary_entries d
            JOIN subjects s ON s.id = d.subject_id AND s.tenant_id = d.tenant_id
            JOIN users u ON u.id = d.teacher_user_id AND u.tenant_id = d.tenant_id
            WHERE d.tenant_id = ? AND d.class_id = ?
              AND (? <> 'TEACHER' OR d.teacher_user_id = ?)
            ORDER BY d.entry_date DESC, d.created_at DESC
            LIMIT 300
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(classId))
                setString(3, principal.role.name); setObject(4, UUID.fromString(principal.userId))
            }
        ) {
            ClassDiaryEntryDto(uuid("id"), uuid("class_id"), uuid("subject_id"), getString("subject_name"), getDate("entry_date").toString(), getString("planned_content"), getString("taught_content"), getString("homework"), getString("observations"), getString("teacher_name"))
        }
    }

    fun recordGrade(principal: AppPrincipal, request: GradeRequest): GradeDto = database.tenant(principal) { connection ->
        if (request.maxScore <= 0 || request.score < 0 || request.score > request.maxScore) throw ValidationException("Nota fora da escala permitida.")
        if (request.weight <= 0 || request.weight > 100) throw ValidationException("O peso da avaliação deve estar entre 0 e 100.")
        if (request.assessmentName.trim().length < 2) throw ValidationException("Informe o nome da avaliação.")

        val subjectId = request.subjectId ?: connection.queryOne(
            """
            SELECT s.id
            FROM subjects s
            LEFT JOIN teacher_assignments ta ON ta.subject_id = s.id AND ta.tenant_id = s.tenant_id
            WHERE s.tenant_id = ?
              AND (ta.class_id = ? AND ta.teacher_user_id = ? OR ? <> 'TEACHER')
            ORDER BY CASE WHEN ta.teacher_user_id = ? THEN 0 ELSE 1 END, s.name
            LIMIT 1
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId)); setObject(3, UUID.fromString(principal.userId))
                setString(4, principal.role.name); setObject(5, UUID.fromString(principal.userId))
            }
        ) { uuid("id") } ?: throw NotFoundException("Nenhuma disciplina foi configurada para esta turma.")

        requireTeacherAssignment(connection, principal, request.classId, subjectId)
        val enrolled = connection.queryOne(
            "SELECT 1 FROM enrollments WHERE tenant_id = ? AND class_id = ? AND student_id = ? AND status = 'ACTIVE'",
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId)); setObject(3, UUID.fromString(request.studentId))
            }
        ) { getInt(1) } != null
        if (!enrolled) throw ValidationException("O aluno não possui matrícula ativa nesta turma.")

        val period = if (request.periodId != null) {
            connection.queryOne(
                "SELECT id, name FROM academic_periods WHERE tenant_id = ? AND id = ?",
                { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.periodId)) }
            ) { uuid("id") to getString("name") }
        } else {
            connection.queryOne(
                """
                SELECT p.id, p.name
                FROM academic_periods p
                JOIN classes c ON c.academic_year_id = p.academic_year_id AND c.tenant_id = p.tenant_id
                WHERE p.tenant_id = ? AND c.id = ?
                  AND (? IS NULL OR lower(p.name) = lower(?))
                ORDER BY CASE WHEN p.status = 'OPEN' THEN 0 ELSE 1 END, p.sequence
                LIMIT 1
                """.trimIndent(),
                {
                    setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(request.classId))
                    setString(3, request.termName); setString(4, request.termName)
                }
            ) { uuid("id") to getString("name") }
        } ?: throw NotFoundException("Período acadêmico não encontrado.")

        val id = UUID.randomUUID()
        connection.execute(
            """
            INSERT INTO gradebook_entries(id, tenant_id, class_id, subject_id, student_id, period_id, assessment_name, score, max_score, weight, feedback, created_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ) {
            setObject(1, id); setObject(2, UUID.fromString(principal.tenantId)); setObject(3, UUID.fromString(request.classId))
            setObject(4, UUID.fromString(subjectId)); setObject(5, UUID.fromString(request.studentId)); setObject(6, UUID.fromString(period.first))
            setString(7, request.assessmentName.trim()); setDouble(8, request.score); setDouble(9, request.maxScore); setDouble(10, request.weight)
            setString(11, request.feedback); setObject(12, UUID.fromString(principal.userId))
        }
        GradeDto(id.toString(), request.studentId, request.assessmentName.trim(), request.score, request.maxScore, period.second, request.feedback)
    }

    fun listGrades(principal: AppPrincipal, studentId: String): List<GradeDto> = database.tenant(principal) { connection ->
        val teacherFilter = if (principal.role == Role.TEACHER) {
            """AND EXISTS (
                SELECT 1 FROM teacher_assignments ta
                WHERE ta.tenant_id = g.tenant_id
                  AND ta.teacher_user_id = ?
                  AND ta.class_id = g.class_id
                  AND ta.subject_id = g.subject_id
                  AND (ta.starts_on IS NULL OR ta.starts_on <= current_date)
                  AND (ta.ends_on IS NULL OR ta.ends_on >= current_date)
            )"""
        } else ""
        connection.queryList(
            """
            SELECT g.id, g.student_id, g.assessment_name, g.score, g.max_score, p.name period_name, g.feedback
            FROM gradebook_entries g JOIN academic_periods p ON p.id = g.period_id AND p.tenant_id = g.tenant_id
            WHERE g.tenant_id = ? AND g.student_id = ?
            $teacherFilter
            ORDER BY p.sequence, g.created_at
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(studentId))
                if (principal.role == Role.TEACHER) setObject(3, UUID.fromString(principal.userId))
            }
        ) { GradeDto(uuid("id"), uuid("student_id"), getString("assessment_name"), getDouble("score"), getDouble("max_score"), getString("period_name"), getString("feedback")) }
    }

    fun listClassStudents(principal: AppPrincipal, classId: String): List<StudentDto> = database.tenant(principal) { connection ->
        requireTeacherAssignment(connection, principal, classId, null)
        connection.queryList(
            """
            SELECT s.id, s.registration_number, s.full_name, s.email, s.status, c.name AS class_name, c.id AS class_id
            FROM enrollments e
            JOIN students s ON s.id = e.student_id AND s.tenant_id = e.tenant_id
            JOIN classes c ON c.id = e.class_id AND c.tenant_id = e.tenant_id
            WHERE e.tenant_id = ? AND e.class_id = ? AND e.status = 'ACTIVE'
            ORDER BY s.full_name
            """.trimIndent(),
            { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(classId)) }
        ) { StudentDto(uuid("id"), getString("registration_number"), getString("full_name"), getString("email"), getString("status"), getString("class_name"), getObject("class_id")?.toString()) }
    }

    private fun requireTeacherAssignment(
        connection: java.sql.Connection,
        principal: AppPrincipal,
        classId: String,
        subjectId: String?
    ) {
        if (principal.role != Role.TEACHER) return
        val allowed = connection.queryOne(
            """
            SELECT 1
            FROM teacher_assignments
            WHERE tenant_id = ?
              AND teacher_user_id = ?
              AND class_id = ?
              AND (? IS NULL OR subject_id = ?)
              AND (starts_on IS NULL OR starts_on <= current_date)
              AND (ends_on IS NULL OR ends_on >= current_date)
            LIMIT 1
            """.trimIndent(),
            {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId))
                setObject(3, UUID.fromString(classId)); setString(4, subjectId); setObject(5, subjectId?.let(UUID::fromString))
            }
        ) { getInt(1) } != null
        if (!allowed) throw AuthorizationException("O professor não está vinculado a esta turma ou disciplina.")
    }

    private data class AttendanceSessionRecord(
        val classId: String,
        val subjectId: String?,
        val teacherUserId: String,
        val date: String,
        val status: String
    )
}
