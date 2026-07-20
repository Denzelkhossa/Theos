package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.security.AppPrincipal
import java.util.UUID

class AuditRepository(private val database: DatabaseFactory) {
    fun record(
        principal: AppPrincipal,
        action: String,
        entityType: String,
        entityId: String?,
        beforeJson: String? = null,
        afterJson: String? = null,
        ip: String? = null,
        userAgent: String? = null
    ) {
        database.tenant(principal) { connection ->
            connection.execute(
                """
                INSERT INTO audit_logs(tenant_id, actor_user_id, action, entity_type, entity_id, before_data, after_data, ip_address, user_agent)
                VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?::inet, ?)
                """.trimIndent()
            ) {
                setObject(1, UUID.fromString(principal.tenantId)); setObject(2, UUID.fromString(principal.userId))
                setString(3, action); setString(4, entityType); setString(5, entityId)
                setString(6, beforeJson); setString(7, afterJson); setString(8, ip); setString(9, userAgent)
            }
        }
    }
}
