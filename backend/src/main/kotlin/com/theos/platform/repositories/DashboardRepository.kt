package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.queryOne
import com.theos.platform.domain.DashboardSummaryDto
import com.theos.platform.security.AppPrincipal
import java.util.UUID

class DashboardRepository(private val database: DatabaseFactory) {
    fun summary(principal: AppPrincipal): DashboardSummaryDto = database.tenant(principal) { connection ->
        connection.queryOne(
            """
            SELECT
              (SELECT count(*) FROM students WHERE tenant_id = ? AND status = 'ACTIVE')::int active_students,
              (SELECT count(*) FROM classes WHERE tenant_id = ? AND status = 'ACTIVE')::int active_classes,
              COALESCE((SELECT 100.0 * count(*) FILTER (WHERE status IN ('PRESENT','LATE')) / NULLIF(count(*),0) FROM attendance_records WHERE tenant_id = ?), 0)::double precision attendance_rate,
              COALESCE((SELECT sum(amount_cents + fine_cents + interest_cents - discount_cents) FROM invoices WHERE tenant_id = ? AND status = 'OPEN'),0)::bigint open_invoices,
              COALESCE((SELECT sum(amount_cents + fine_cents + interest_cents - discount_cents) FROM invoices WHERE tenant_id = ? AND status = 'OVERDUE'),0)::bigint overdue_invoices
            """.trimIndent(),
            {
                repeat(5) { setObject(it + 1, UUID.fromString(principal.tenantId)) }
            }
        ) {
            DashboardSummaryDto(getInt("active_students"), getInt("active_classes"), getDouble("attendance_rate"), getLong("open_invoices"), getLong("overdue_invoices"))
        } ?: DashboardSummaryDto(0, 0, 0.0, 0, 0)
    }
}
