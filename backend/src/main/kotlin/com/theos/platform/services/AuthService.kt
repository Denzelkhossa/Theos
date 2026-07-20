package com.theos.platform.services

import com.theos.platform.domain.*
import com.theos.platform.repositories.AuthRepository
import com.theos.platform.repositories.TenantRecord
import com.theos.platform.repositories.UserRecord
import com.theos.platform.repositories.toDto
import com.theos.platform.security.JwtService
import java.util.UUID

class AuthService(
    private val repository: AuthRepository,
    private val jwt: JwtService
) {
    fun login(request: LoginRequest): SessionDto {
        val tenant = repository.findTenant(request.tenantSlug)
        val user = repository.authenticate(tenant, request.email, request.password)
        return issueSession(tenant, user)
    }

    fun register(request: RegisterStudentRequest): SessionDto {
        val tenant = repository.findTenant(request.tenantSlug)
        val user = repository.registerStudent(tenant, request.name, request.email, request.password)
        return issueSession(tenant, user)
    }

    fun refresh(request: RefreshRequest): SessionDto {
        if (request.refreshToken.isBlank()) throw AuthenticationException("Refresh token ausente.")
        val replacement = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        val (tenant, user) = repository.rotateRefreshToken(request.refreshToken, replacement, jwt.refreshTokenDays)
        return SessionDto(
            accessToken = jwt.issueAccessToken(user.id, tenant.id, user.role, user.email),
            refreshToken = replacement,
            expiresInSeconds = jwt.accessTokenSeconds,
            tenant = tenant.toDto(),
            user = user.toDto()
        )
    }

    fun me(tenantId: String, userId: String): UserDto = repository.userById(tenantId, userId).toDto()

    private fun issueSession(tenant: TenantRecord, user: UserRecord): SessionDto {
        val refresh = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        repository.createRefreshToken(tenant.id, user.id, refresh, jwt.refreshTokenDays)
        return SessionDto(
            accessToken = jwt.issueAccessToken(user.id, tenant.id, user.role, user.email),
            refreshToken = refresh,
            expiresInSeconds = jwt.accessTokenSeconds,
            tenant = tenant.toDto(),
            user = user.toDto()
        )
    }
}
