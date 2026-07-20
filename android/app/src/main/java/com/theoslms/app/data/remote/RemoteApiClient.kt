package com.theoslms.app.data.remote

import com.theoslms.app.BuildConfig
import com.theoslms.app.data.preferences.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class RemoteApiException(val code: String, override val message: String) : IllegalStateException(message)

class RemoteApiClient(private val sessionStore: SessionStore) {
    private val refreshMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(json) }
        install(Logging) { level = if (BuildConfig.DEBUG) LogLevel.INFO else LogLevel.NONE }
        defaultRequest {
            url(BuildConfig.API_BASE_URL)
            contentType(ContentType.Application.Json)
            header("X-Client-Platform", "android")
            header("X-Client-Version", BuildConfig.VERSION_NAME)
        }
        HttpResponseValidator {
            handleResponseExceptionWithRequest { exception, _ ->
                val response = (exception as? ResponseException)?.response ?: return@handleResponseExceptionWithRequest
                val envelope = runCatching { response.body<ApiEnvelope<Unit>>() }.getOrNull()
                val apiError = envelope?.error
                throw RemoteApiException(apiError?.code ?: "HTTP_${response.status.value}", apiError?.message ?: "Falha ao comunicar com o servidor.")
            }
        }
    }

    suspend fun login(tenantSlug: String, email: String, password: String): RemoteSessionDto {
        val envelope: ApiEnvelope<RemoteSessionDto> = client.post("auth/login") {
            setBody(LoginRequestDto(tenantSlug, email, password))
        }.body()
        return unwrap(envelope)
    }

    suspend fun registerStudent(tenantSlug: String, name: String, email: String, password: String): RemoteSessionDto {
        val envelope: ApiEnvelope<RemoteSessionDto> = client.post("auth/register/student") {
            setBody(RegisterStudentRequestDto(tenantSlug, name, email, password))
        }.body()
        return unwrap(envelope)
    }

    suspend fun refresh(refreshToken: String): RemoteSessionDto {
        val envelope: ApiEnvelope<RemoteSessionDto> = client.post("auth/refresh") {
            setBody(RefreshRequestDto(refreshToken))
        }.body()
        return unwrap(envelope)
    }

    suspend fun dashboard(): RemoteDashboardDto = authenticatedGet("dashboard/summary")
    suspend fun students(cursor: String? = null): List<RemoteStudentDto> = authenticatedGet("academic/students${cursor?.let { "?cursor=$it" } ?: ""}")
    suspend fun classes(): List<RemoteClassDto> = authenticatedGet("academic/classes")
    suspend fun invoices(): List<RemoteInvoiceDto> = authenticatedGet("finance/invoices")
    suspend fun courses(): List<RemoteCourseDto> = authenticatedGet("lms/courses")
    suspend fun createCourse(request: CreateRemoteCourseRequestDto): RemoteCourseDto = authenticatedPost("lms/courses", request)
    suspend fun updateBrand(request: UpdateRemoteTenantBrandRequestDto): RemoteTenantBrandDto = authenticatedPut("tenant/brand", request)
    suspend fun openAttendance(request: OpenRemoteAttendanceRequestDto): RemoteAttendanceSessionDto = authenticatedPost("academic/attendance/sessions", request)
    suspend fun markAttendance(sessionId: String, marks: List<RemoteAttendanceMarkDto>): RemoteAttendanceSessionDto =
        authenticatedPut("academic/attendance/sessions/$sessionId/records", marks)
    suspend fun createInvoice(request: CreateRemoteInvoiceRequestDto): List<RemoteInvoiceDto> = authenticatedPost("finance/invoices", request)
    suspend fun confirmPayment(request: RecordRemotePaymentRequestDto): RemoteInvoiceDto = authenticatedPost("finance/payments/confirm", request)
    suspend fun recordGrade(request: RecordRemoteGradeRequestDto): RemoteGradeDto = authenticatedPost("academic/grades", request)

    suspend fun pushSync(request: SyncPushRequestDto): SyncPushResponseDto = authenticatedPost("sync/push", request)
    suspend fun pullSync(cursor: String?): SyncPullResponseDto = authenticatedGet("sync/pull${cursor?.let { "?cursor=$it" } ?: ""}")

    private suspend inline fun <reified T> authenticatedGet(path: String, retry: Boolean = true): T {
        val token = sessionStore.accessToken.first() ?: throw RemoteApiException("UNAUTHENTICATED", "Sessão remota não encontrada.")
        return try {
            val envelope: ApiEnvelope<T> = client.get(path) { bearerAuth(token) }.body()
            unwrap(envelope)
        } catch (error: RemoteApiException) {
            if (!retry || !error.isAuthenticationFailure()) throw error
            val renewed = renewAccessToken(token)
            val envelope: ApiEnvelope<T> = client.get(path) { bearerAuth(renewed) }.body()
            unwrap(envelope)
        }
    }

    private suspend inline fun <reified Request : Any, reified Response> authenticatedPost(
        path: String,
        payload: Request,
        retry: Boolean = true
    ): Response {
        val token = sessionStore.accessToken.first() ?: throw RemoteApiException("UNAUTHENTICATED", "Sessão remota não encontrada.")
        return try {
            val envelope: ApiEnvelope<Response> = client.post(path) {
                bearerAuth(token)
                setBody(payload)
            }.body()
            unwrap(envelope)
        } catch (error: RemoteApiException) {
            if (!retry || !error.isAuthenticationFailure()) throw error
            val renewed = renewAccessToken(token)
            val envelope: ApiEnvelope<Response> = client.post(path) {
                bearerAuth(renewed)
                setBody(payload)
            }.body()
            unwrap(envelope)
        }
    }

    private suspend inline fun <reified Request : Any, reified Response> authenticatedPut(
        path: String,
        payload: Request,
        retry: Boolean = true
    ): Response {
        val token = sessionStore.accessToken.first() ?: throw RemoteApiException("UNAUTHENTICATED", "Sessão remota não encontrada.")
        return try {
            val envelope: ApiEnvelope<Response> = client.put(path) {
                bearerAuth(token)
                setBody(payload)
            }.body()
            unwrap(envelope)
        } catch (error: RemoteApiException) {
            if (!retry || !error.isAuthenticationFailure()) throw error
            val renewed = renewAccessToken(token)
            val envelope: ApiEnvelope<Response> = client.put(path) {
                bearerAuth(renewed)
                setBody(payload)
            }.body()
            unwrap(envelope)
        }
    }

    private suspend fun renewAccessToken(failedToken: String): String = refreshMutex.withLock {
        val current = sessionStore.accessToken.first()
        if (!current.isNullOrBlank() && current != failedToken) return@withLock current
        val refreshToken = sessionStore.refreshToken.first()
            ?: throw RemoteApiException("UNAUTHENTICATED", "A sessão expirou. Entre novamente.")
        val session = refresh(refreshToken)
        sessionStore.saveRemoteSession(
            userId = session.user.id,
            tenantId = session.tenant.id,
            tenantSlug = session.tenant.slug,
            accessToken = session.accessToken,
            refreshToken = session.refreshToken
        )
        session.accessToken
    }

    private fun RemoteApiException.isAuthenticationFailure(): Boolean =
        code == "UNAUTHENTICATED" || code == "HTTP_401"

    private fun <T> unwrap(envelope: ApiEnvelope<T>): T {
        envelope.error?.let { throw RemoteApiException(it.code, it.message) }
        return envelope.data ?: throw RemoteApiException("EMPTY_RESPONSE", "O servidor respondeu sem dados.")
    }
}
