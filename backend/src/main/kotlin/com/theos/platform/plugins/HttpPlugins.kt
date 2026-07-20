package com.theos.platform.plugins

import com.theos.platform.config.AppConfig
import com.theos.platform.domain.ApiEnvelope
import com.theos.platform.domain.ApiError
import com.theos.platform.domain.ApiMeta
import com.theos.platform.domain.DomainException
import com.theos.platform.security.AppPrincipal
import com.theos.platform.security.JwtService
import com.theos.platform.security.Role
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.forwardedheaders.ForwardedHeaders
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import java.net.URI
import java.util.UUID

fun Application.configureHttp(config: AppConfig, jwtService: JwtService) {
    install(ForwardedHeaders)
    install(Compression) { gzip() }
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
            prettyPrint = !config.production
        })
    }
    install(CallLogging) {
        level = Level.INFO
        filter { call -> !call.request.path().startsWith("/health") }
    }
    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Patch)
        allowMethod(HttpMethod.Delete)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader("X-Client-Platform")
        allowHeader("X-Client-Version")
        allowCredentials = true
        config.allowedOrigins.forEach { origin ->
            val uri = URI(origin)
            allowHost(uri.host + if (uri.port > 0) ":${uri.port}" else "", schemes = listOfNotNull(uri.scheme))
        }
    }
    install(Authentication) {
        jwt("auth-jwt") {
            realm = config.jwt.realm
            verifier(jwtService.verifier)
            validate { credential ->
                val userId = credential.payload.subject ?: return@validate null
                val tenantId = credential.payload.getClaim("tenant_id").asString() ?: return@validate null
                val role = runCatching { Role.valueOf(credential.payload.getClaim("role").asString()) }.getOrNull() ?: return@validate null
                val email = credential.payload.getClaim("email").asString() ?: ""
                AppPrincipal(userId, tenantId, role, email, credential.payload.id ?: "")
            }
        }
    }
    install(StatusPages) {
        exception<DomainException> { call, cause ->
            call.respond(
                HttpStatusCode.fromValue(cause.httpStatus),
                ApiEnvelope<Unit>(error = ApiError(cause.code, cause.message, cause.details), meta = ApiMeta(requestId = UUID.randomUUID().toString()))
            )
        }
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ApiEnvelope<Unit>(error = ApiError("VALIDATION_ERROR", cause.message ?: "Requisição inválida.")))
        }
        exception<Throwable> { call, cause ->
            environment.log.error("Unhandled request failure", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiEnvelope<Unit>(error = ApiError("INTERNAL_ERROR", if (config.production) "Falha interna do servidor." else (cause.message ?: "Falha interna.")))
            )
        }
    }
}
