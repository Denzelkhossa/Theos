package com.theos.platform.database

import com.theos.platform.config.DatabaseConfig
import com.theos.platform.security.AppPrincipal
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.sql.Connection
import java.sql.ResultSet
import java.util.UUID

class DatabaseFactory(private val config: DatabaseConfig) : AutoCloseable {
    private val dataSource = HikariDataSource(HikariConfig().apply {
        jdbcUrl = config.jdbcUrl
        username = config.username
        password = config.password
        maximumPoolSize = config.maximumPoolSize
        minimumIdle = 2
        isAutoCommit = false
        transactionIsolation = "TRANSACTION_READ_COMMITTED"
        validate()
    })

    /** Flyway uses an owner/migration account; application traffic uses a restricted, RLS-bound account. */
    fun migrate() {
        Flyway.configure()
            .dataSource(config.jdbcUrl, config.migrationUsername, config.migrationPassword)
            .locations("classpath:db/migration")
            .baselineOnMigrate(true)
            .load()
            .migrate()
    }

    fun ping(): Boolean = runCatching {
        raw { connection -> connection.queryOne("SELECT 1") { getInt(1) } == 1 }
    }.getOrDefault(false)

    fun <T> raw(block: (Connection) -> T): T = dataSource.connection.use { connection ->
        try {
            val result = block(connection)
            connection.commit()
            result
        } catch (t: Throwable) {
            connection.rollback()
            throw t
        }
    }

    fun <T> tenant(tenantId: String, isSuperAdmin: Boolean = false, block: (Connection) -> T): T =
        raw { connection ->
            connection.prepareStatement("select set_config('app.tenant_id', ?, true)").use {
                it.setString(1, tenantId)
                it.execute()
            }
            connection.prepareStatement("select set_config('app.is_superadmin', ?, true)").use {
                it.setString(1, isSuperAdmin.toString())
                it.execute()
            }
            block(connection)
        }

    fun <T> tenant(principal: AppPrincipal, block: (Connection) -> T): T =
        tenant(principal.tenantId, principal.role.name == "SUPER_ADMIN", block)

    override fun close() = dataSource.close()
}

fun ResultSet.uuid(column: String): String = getObject(column, UUID::class.java).toString()
fun ResultSet.stringOrNull(column: String): String? = getString(column)
