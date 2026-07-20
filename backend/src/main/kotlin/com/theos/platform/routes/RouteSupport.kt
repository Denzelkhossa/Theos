package com.theos.platform.routes

import com.theos.platform.domain.ApiEnvelope
import com.theos.platform.domain.ApiMeta
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import java.util.UUID

suspend fun <T : Any> ApplicationCall.respondData(
    data: T,
    status: HttpStatusCode = HttpStatusCode.OK,
    nextCursor: String? = null,
    total: Long? = null
) {
    respond(status, ApiEnvelope(data = data, meta = ApiMeta(UUID.randomUUID().toString(), nextCursor, total)))
}
