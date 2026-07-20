package com.theos.platform.domain

import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val data: T? = null,
    val error: ApiError? = null,
    val meta: ApiMeta? = null
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap()
)

@Serializable
data class ApiMeta(
    val requestId: String? = null,
    val nextCursor: String? = null,
    val total: Long? = null
)

open class DomainException(
    val code: String,
    override val message: String,
    val httpStatus: Int,
    val details: Map<String, String> = emptyMap()
) : RuntimeException(message)

class ValidationException(message: String, details: Map<String, String> = emptyMap()) :
    DomainException("VALIDATION_ERROR", message, 400, details)

class AuthenticationException(message: String = "Credenciais inválidas.") :
    DomainException("UNAUTHENTICATED", message, 401)

class AuthorizationException(message: String = "Não possui permissão para esta operação.") :
    DomainException("FORBIDDEN", message, 403)

class NotFoundException(message: String) : DomainException("NOT_FOUND", message, 404)

class ConflictException(message: String) : DomainException("CONFLICT", message, 409)

class TenantIsolationException : DomainException(
    "TENANT_ISOLATION_VIOLATION",
    "A operação tentou acessar dados de outra instituição.",
    403
)
