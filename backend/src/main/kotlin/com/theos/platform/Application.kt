package com.theos.platform

import com.theos.platform.config.AppConfig
import com.theos.platform.database.DatabaseFactory
import com.theos.platform.plugins.configureHttp
import com.theos.platform.repositories.*
import com.theos.platform.routes.authRoutes
import com.theos.platform.routes.platformRoutes
import com.theos.platform.routes.growthRoutes
import com.theos.platform.security.JwtService
import com.theos.platform.security.PasswordService
import com.theos.platform.services.AuthService
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

fun Application.module() {
    val config = AppConfig.from(environment)
    val database = DatabaseFactory(config.database).also { it.migrate() }
    environment.monitor.subscribe(ApplicationStopped) { database.close() }

    val jwt = JwtService(config.jwt)
    val authRepository = AuthRepository(database, PasswordService())
    val authService = AuthService(authRepository, jwt)
    val dashboardRepository = DashboardRepository(database)
    val academicRepository = AcademicRepository(database)
    val financeRepository = FinanceRepository(database)
    val lmsRepository = LmsRepository(database)
    val auditRepository = AuditRepository(database)
    val syncRepository = SyncRepository(database, Json { ignoreUnknownKeys = true; explicitNulls = false })
    val growthRepository = GrowthRepository(database)

    configureHttp(config, jwt)

    routing {
        get("/health/live") { call.respond(HttpStatusCode.OK, mapOf("status" to "live")) }
        get("/health/ready") {
            if (database.ping()) call.respond(HttpStatusCode.OK, mapOf("status" to "ready", "environment" to config.environment))
            else call.respond(HttpStatusCode.ServiceUnavailable, mapOf("status" to "not-ready"))
        }
        authRoutes(authService)
        platformRoutes(dashboardRepository, academicRepository, financeRepository, lmsRepository, syncRepository, auditRepository)
        growthRoutes(growthRepository, auditRepository)
    }
}
