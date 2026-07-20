package com.theos.platform.config

import io.ktor.server.application.ApplicationEnvironment

data class DatabaseConfig(
    val jdbcUrl: String,
    val username: String,
    val password: String,
    val migrationUsername: String,
    val migrationPassword: String,
    val maximumPoolSize: Int
)

data class JwtConfig(
    val issuer: String,
    val audience: String,
    val realm: String,
    val secret: String,
    val accessTokenMinutes: Long,
    val refreshTokenDays: Long
)

data class AppConfig(
    val environment: String,
    val database: DatabaseConfig,
    val jwt: JwtConfig,
    val allowedOrigins: Set<String>
) {
    val production: Boolean get() = environment.equals("production", ignoreCase = true)

    companion object {
        fun from(environment: ApplicationEnvironment): AppConfig {
            val config = environment.config
            val jwtSecret = config.property("theos.jwt.secret").getString()
            require(jwtSecret.length >= 32) { "JWT_SECRET must contain at least 32 characters." }
            return AppConfig(
                environment = config.property("theos.environment").getString(),
                database = DatabaseConfig(
                    jdbcUrl = config.property("theos.database.jdbcUrl").getString(),
                    username = config.property("theos.database.username").getString(),
                    password = config.property("theos.database.password").getString(),
                    migrationUsername = config.property("theos.database.migrationUsername").getString(),
                    migrationPassword = config.property("theos.database.migrationPassword").getString(),
                    maximumPoolSize = config.property("theos.database.maximumPoolSize").getString().toInt()
                ),
                jwt = JwtConfig(
                    issuer = config.property("theos.jwt.issuer").getString(),
                    audience = config.property("theos.jwt.audience").getString(),
                    realm = config.property("theos.jwt.realm").getString(),
                    secret = jwtSecret,
                    accessTokenMinutes = config.property("theos.jwt.accessTokenMinutes").getString().toLong(),
                    refreshTokenDays = config.property("theos.jwt.refreshTokenDays").getString().toLong()
                ),
                allowedOrigins = config.property("theos.cors.allowedOrigins").getString()
                    .split(',').map(String::trim).filter(String::isNotBlank).toSet()
            )
        }
    }
}
