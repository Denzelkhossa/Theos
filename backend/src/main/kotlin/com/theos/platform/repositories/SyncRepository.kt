package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryList
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.AppPrincipal
import com.theos.platform.security.Role
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

class SyncRepository(
    private val database: DatabaseFactory,
    private val json: Json
) {
    fun push(principal: AppPrincipal, request: SyncPushRequest): SyncPushResponse = database.tenant(principal) { connection ->
        if (request.operations.size > 100) throw ValidationException("Envie no máximo 100 operações por lote de sincronização.")
        val accepted = mutableListOf<String>()
        val rejected = mutableListOf<SyncRejectedDto>()
        request.operations.forEach { operation ->
            if (operation.clientOperationId.isBlank() || operation.clientOperationId.length > 120) {
                throw ValidationException("Identificador da operação offline inválido.")
            }
            if (operation.entityType.isBlank() || operation.entityType.length > 80 || operation.entityId.isBlank() || operation.entityId.length > 180) {
                throw ValidationException("Identificação da entidade offline inválida.")
            }
            if (operation.payloadJson.toByteArray().size > 64 * 1024) {
                throw ValidationException("O payload da operação offline excede 64 KiB.")
            }
            val alreadyProcessed = connection.queryOne(
                "SELECT status, error_code FROM sync_operations WHERE tenant_id = ? AND user_id = ? AND client_operation_id = ?",
                {
                    setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId)); setString(3, operation.clientOperationId)
                }
            ) { getString("status") to getString("error_code") }
            if (alreadyProcessed != null) {
                if (alreadyProcessed.first == "ACCEPTED") accepted += operation.clientOperationId
                else rejected += SyncRejectedDto(operation.clientOperationId, alreadyProcessed.second ?: "REJECTED", "Operação rejeitada anteriormente.")
                return@forEach
            }

            val result = runCatching { applyOperation(connection, principal, operation) }
            val status = if (result.isSuccess) "ACCEPTED" else "REJECTED"
            val errorCode = (result.exceptionOrNull() as? DomainException)?.code ?: result.exceptionOrNull()?.javaClass?.simpleName
            connection.execute(
                """
                INSERT INTO sync_operations(tenant_id, user_id, client_operation_id, entity_type, entity_id, operation, payload, client_updated_at, status, error_code)
                VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?)
                """.trimIndent()
            ) {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId)); setString(3, operation.clientOperationId)
                setString(4, operation.entityType); setString(5, operation.entityId); setString(6, operation.operation); setString(7, operation.payloadJson)
                setLong(8, operation.clientUpdatedAt); setString(9, status); setString(10, errorCode)
            }
            if (result.isSuccess) {
                accepted += operation.clientOperationId
                connection.execute(
                    "INSERT INTO sync_changes(tenant_id, entity_type, entity_id, operation, payload) VALUES (?, ?, ?, ?, ?::jsonb)"
                ) {
                    setObject(1, UUID.fromString(principal.tenantId)); setString(2, operation.entityType); setString(3, operation.entityId)
                    setString(4, operation.operation); setString(5, operation.payloadJson)
                }
            } else {
                val error = result.exceptionOrNull()
                rejected += SyncRejectedDto(operation.clientOperationId, errorCode ?: "SYNC_REJECTED", error?.message ?: "Operação rejeitada.")
            }
        }
        SyncPushResponse(accepted, rejected)
    }

    fun pull(principal: AppPrincipal, cursor: String?, limit: Int = 200): SyncPullResponse = database.tenant(principal) { connection ->
        val afterId = cursor?.toLongOrNull()?.coerceAtLeast(0) ?: 0
        val changes = connection.queryList(
            """
            SELECT id, entity_type, entity_id, operation, payload::text, extract(epoch from created_at) * 1000 server_updated_at
            FROM sync_changes
            WHERE tenant_id = ? AND id > ?
            ORDER BY id
            LIMIT ?
            """.trimIndent(),
            { setObject(1, UUID.fromString(principal.tenantId)); setLong(2, afterId); setInt(3, limit.coerceIn(1, 500)) }
        ) {
            RemoteChangeDto(getLong("id").toString(), getString("entity_type"), getString("entity_id"), getString("operation"), getString("payload"), getDouble("server_updated_at").toLong())
        }
        SyncPullResponse(changes.lastOrNull()?.id ?: afterId.toString(), changes)
    }

    private fun applyOperation(connection: java.sql.Connection, principal: AppPrincipal, operation: SyncOperationDto) {
        val payload = runCatching { json.parseToJsonElement(operation.payloadJson) as JsonObject }
            .getOrElse { throw ValidationException("Payload de sincronização inválido.") }
        when (operation.entityType) {
            "ATTENDANCE_RECORD" -> {
                principal.require(com.theos.platform.security.Permission.TAKE_ATTENDANCE)
                val sessionId = payload.required("sessionId")
                val studentId = payload.required("studentId")
                val status = payload.required("status")
                if (status !in setOf("PRESENT", "ABSENT", "LATE", "EXCUSED")) throw ValidationException("Status de presença inválido.")
                val session = connection.queryOne(
                    """
                    SELECT class_id, subject_id, teacher_user_id, status
                    FROM attendance_sessions
                    WHERE tenant_id = ? AND id = ?
                    """.trimIndent(),
                    { setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)) }
                ) {
                    OfflineAttendanceSession(
                        classId = uuid("class_id"),
                        subjectId = getObject("subject_id")?.toString(),
                        teacherUserId = uuid("teacher_user_id"),
                        status = getString("status")
                    )
                } ?: throw NotFoundException("Sessão de presença não encontrada.")
                if (session.status == "CLOSED") throw ConflictException("A chamada já foi fechada.")
                if (principal.role == Role.TEACHER && session.teacherUserId != principal.userId) {
                    val assigned = connection.queryOne(
                        """
                        SELECT 1 FROM teacher_assignments
                        WHERE tenant_id = ? AND teacher_user_id = ? AND class_id = ?
                          AND (? IS NULL OR subject_id = ?)
                          AND (starts_on IS NULL OR starts_on <= current_date)
                          AND (ends_on IS NULL OR ends_on >= current_date)
                        LIMIT 1
                        """.trimIndent(),
                        {
                            setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId))
                            setObject(3, UUID.fromString(session.classId)); setString(4, session.subjectId); setObject(5, session.subjectId?.let(UUID::fromString))
                        }
                    ) { getInt(1) } != null
                    if (!assigned) throw AuthorizationException("O professor não está vinculado à chamada enviada offline.")
                }
                val enrolled = connection.queryOne(
                    "SELECT 1 FROM enrollments WHERE tenant_id = ? AND class_id = ? AND student_id = ? AND status = 'ACTIVE'",
                    {
                        setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(session.classId)); setObject(3, UUID.fromString(studentId))
                    }
                ) { getInt(1) } != null
                if (!enrolled) throw ValidationException("O aluno não pertence à turma desta chamada.")
                val note = payload["note"]?.jsonPrimitive?.content?.take(500)
                connection.execute(
                    """
                    INSERT INTO attendance_records(tenant_id, session_id, student_id, status, note, marked_by)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON CONFLICT (tenant_id, session_id, student_id)
                    DO UPDATE SET status = excluded.status, note = excluded.note, marked_by = excluded.marked_by, marked_at = now()
                    """.trimIndent()
                ) {
                    setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(sessionId)); setObject(3, UUID.fromString(studentId))
                    setString(4, status); setString(5, note); setObject(6, UUID.fromString(principal.userId))
                }
            }
            "STUDENT_NOTE" -> {
                principal.require(com.theos.platform.security.Permission.MANAGE_GRADES)
                // Private note is stored as an audit event until a dedicated note table is added.
            }
            else -> throw ValidationException("Tipo de operação offline não suportado: ${operation.entityType}.")
        }
    }

    private fun JsonObject.required(name: String): String = this[name]?.jsonPrimitive?.content
        ?: throw ValidationException("Campo obrigatório ausente no sync: $name")

    private data class OfflineAttendanceSession(
        val classId: String,
        val subjectId: String?,
        val teacherUserId: String,
        val status: String
    )
}
