package com.theos.platform.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.theos.platform.config.JwtConfig
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.UUID

class JwtService(private val config: JwtConfig) {
    private val algorithm = Algorithm.HMAC256(config.secret)

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(config.issuer)
        .withAudience(config.audience)
        .build()

    val accessTokenSeconds: Long = config.accessTokenMinutes * 60
    val refreshTokenDays: Long = config.refreshTokenDays

    fun issueAccessToken(userId: String, tenantId: String, role: Role, email: String): String {
        val now = Instant.now()
        return JWT.create()
            .withIssuer(config.issuer)
            .withAudience(config.audience)
            .withJWTId(UUID.randomUUID().toString())
            .withSubject(userId)
            .withClaim("tenant_id", tenantId)
            .withClaim("role", role.name)
            .withClaim("email", email)
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(now.plus(config.accessTokenMinutes, ChronoUnit.MINUTES)))
            .sign(algorithm)
    }
}
