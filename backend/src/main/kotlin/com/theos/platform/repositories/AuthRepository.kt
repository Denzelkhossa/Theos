package com.theos.platform.repositories

import com.theos.platform.database.DatabaseFactory
import com.theos.platform.database.execute
import com.theos.platform.database.queryOne
import com.theos.platform.database.uuid
import com.theos.platform.domain.*
import com.theos.platform.security.PasswordService
import com.theos.platform.security.Role
import java.security.MessageDigest
import java.sql.Connection
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.HexFormat
import java.util.UUID

data class TenantRecord(val id: String, val slug: String, val name: String, val primaryColor: String?)
data class UserRecord(
    val id: String,
    val tenantId: String,
    val name: String,
    val email: String,
    val passwordHash: String,
    val role: Role,
    val status: String
)

class AuthRepository(
    private val database: DatabaseFactory,
    private val passwords: PasswordService
) {
    fun findTenant(slug: String): TenantRecord = database.raw { connection ->
        connection.queryOne(
            "SELECT id, slug, name, primary_color FROM tenants WHERE slug = ? AND status IN ('TRIAL','ACTIVE')",
            { setString(1, slug.trim()) }
        ) {
            TenantRecord(uuid("id"), getString("slug"), getString("name"), getString("primary_color"))
        } ?: throw AuthenticationException("Instituição não encontrada ou inativa.")
    }

    fun authenticate(tenant: TenantRecord, email: String, password: String): UserRecord =
        database.tenant(tenant.id) { connection ->
            val user = connection.queryOne(
                "SELECT id, tenant_id, name, email, password_hash, role, status FROM users WHERE tenant_id = ? AND email = ?",
                { setObject(1, UUID.fromString(tenant.id)); setString(2, email.trim()) }
            ) { toUserRecord() } ?: throw AuthenticationException()
            if (user.status != "ACTIVE" || !passwords.verify(password, user.passwordHash)) throw AuthenticationException()
            connection.execute("UPDATE users SET last_login_at = now(), updated_at = now() WHERE tenant_id = ? AND id = ?") {
                setObject(1, UUID.fromString(tenant.id)); setObject(2, UUID.fromString(user.id))
            }
            user
        }

    fun registerStudent(tenant: TenantRecord, name: String, email: String, password: String): UserRecord =
        database.tenant(tenant.id) { connection ->
            validateRegistration(name, email, password)
            val exists = connection.queryOne(
                "SELECT 1 FROM users WHERE tenant_id = ? AND email = ?",
                { setObject(1, UUID.fromString(tenant.id)); setString(2, email.trim()) }
            ) { getInt(1) } != null
            if (exists) throw ConflictException("Já existe uma conta com este e-mail.")

            val userId = UUID.randomUUID()
            val studentId = UUID.randomUUID()
            val registration = "${Instant.now().atZone(java.time.ZoneOffset.UTC).year}-${userId.toString().take(6).uppercase()}"
            connection.execute(
                "INSERT INTO users(id, tenant_id, name, email, password_hash, role, status) VALUES (?, ?, ?, ?, ?, 'STUDENT', 'ACTIVE')"
            ) {
                setObject(1, userId); setObject(2, UUID.fromString(tenant.id)); setString(3, name.trim())
                setString(4, email.trim().lowercase()); setString(5, passwords.hash(password))
            }
            connection.execute(
                "INSERT INTO students(id, tenant_id, user_id, registration_number, full_name, email, status, admission_date) VALUES (?, ?, ?, ?, ?, ?, 'APPLICANT', current_date)"
            ) {
                setObject(1, studentId); setObject(2, UUID.fromString(tenant.id)); setObject(3, userId)
                setString(4, registration); setString(5, name.trim()); setString(6, email.trim().lowercase())
            }
            connection.queryOne(
                "SELECT id, tenant_id, name, email, password_hash, role, status FROM users WHERE id = ?",
                { setObject(1, userId) }
            ) { toUserRecord() } ?: error("Failed to load the created user.")
        }

    fun userById(tenantId: String, userId: String): UserRecord = database.tenant(tenantId) { connection ->
        connection.queryOne(
            "SELECT id, tenant_id, name, email, password_hash, role, status FROM users WHERE tenant_id = ? AND id = ?",
            { setObject(1, UUID.fromString(tenantId)); setObject(2, UUID.fromString(userId)) }
        ) { toUserRecord() } ?: throw AuthenticationException()
    }

    fun createRefreshToken(tenantId: String, userId: String, rawToken: String, days: Long) {
        database.tenant(tenantId) { connection ->
            connection.execute(
                "INSERT INTO refresh_tokens(tenant_id, user_id, token_hash, expires_at) VALUES (?, ?, ?, ?)"
            ) {
                setObject(1, UUID.fromString(tenantId)); setObject(2, UUID.fromString(userId))
                setString(3, hashToken(rawToken)); setObject(4, java.sql.Timestamp.from(Instant.now().plus(days, ChronoUnit.DAYS)))
            }
        }
    }

    fun rotateRefreshToken(rawToken: String, replacementToken: String, days: Long): Pair<TenantRecord, UserRecord> {
        val resolved = database.raw { connection ->
            connection.queryOne(
                "SELECT * FROM resolve_refresh_token(?)",
                { setString(1, hashToken(rawToken)) }
            ) {
                Triple(
                    getObject("refresh_id", UUID::class.java),
                    TenantRecord(uuid("tenant_id"), getString("slug"), getString("tenant_name"), getString("primary_color")),
                    UserRecord(uuid("user_id"), uuid("tenant_id"), getString("user_name"), getString("email"), "", Role.valueOf(getString("role")), getString("user_status"))
                )
            }
        } ?: throw AuthenticationException("Refresh token inválido ou expirado.")

        database.tenant(resolved.second.id) { connection ->
            val active = connection.queryOne(
                "SELECT id FROM refresh_tokens WHERE tenant_id = ? AND id = ? AND token_hash = ? AND revoked_at IS NULL AND expires_at > now() FOR UPDATE",
                {
                    setObject(1, UUID.fromString(resolved.second.id)); setObject(2, resolved.first); setString(3, hashToken(rawToken))
                }
            ) { getObject("id", UUID::class.java) } ?: throw AuthenticationException("Refresh token já utilizado ou expirado.")
            connection.execute("UPDATE refresh_tokens SET revoked_at = now() WHERE tenant_id = ? AND id = ?") {
                setObject(1, UUID.fromString(resolved.second.id)); setObject(2, active)
            }
            connection.execute(
                "INSERT INTO refresh_tokens(tenant_id, user_id, token_hash, expires_at) VALUES (?, ?, ?, ?)"
            ) {
                setObject(1, UUID.fromString(resolved.second.id)); setObject(2, UUID.fromString(resolved.third.id))
                setString(3, hashToken(replacementToken)); setObject(4, java.sql.Timestamp.from(Instant.now().plus(days, ChronoUnit.DAYS)))
            }
        }
        return resolved.second to resolved.third
    }

    fun revokeAll(tenantId: String, userId: String) {
        database.tenant(tenantId) { connection ->
            connection.execute("UPDATE refresh_tokens SET revoked_at = now() WHERE tenant_id = ? AND user_id = ? AND revoked_at IS NULL") {
                setObject(1, UUID.fromString(tenantId)); setObject(2, UUID.fromString(userId))
            }
        }
    }

    private fun validateRegistration(name: String, email: String, password: String) {
        if (name.trim().length < 3) throw ValidationException("Informe o nome completo.")
        if (!email.contains('@') || !email.substringAfter('@').contains('.')) throw ValidationException("Informe um e-mail válido.")
        if (password.length < 8) throw ValidationException("A senha deve conter pelo menos 8 caracteres.")
    }

    private fun java.sql.ResultSet.toUserRecord() = UserRecord(
        id = uuid("id"), tenantId = uuid("tenant_id"), name = getString("name"), email = getString("email"),
        passwordHash = getString("password_hash"), role = Role.valueOf(getString("role")), status = getString("status")
    )

    private fun hashToken(token: String): String = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.toByteArray()))
}

fun TenantRecord.toDto() = TenantDto(id, slug, name, primaryColor)
fun UserRecord.toDto() = UserDto(id, tenantId, name, email, role.name, status)
