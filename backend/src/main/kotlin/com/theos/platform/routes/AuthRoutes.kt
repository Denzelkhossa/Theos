package com.theos.platform.routes

import com.theos.platform.domain.LoginRequest
import com.theos.platform.domain.RefreshRequest
import com.theos.platform.domain.RegisterStudentRequest
import com.theos.platform.security.appPrincipal
import com.theos.platform.services.AuthService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(auth: AuthService) {
    route("/api/v1/auth") {
        post("/login") { call.respondData(auth.login(call.receive<LoginRequest>())) }
        post("/register/student") { call.respondData(auth.register(call.receive<RegisterStudentRequest>()), HttpStatusCode.Created) }
        post("/refresh") { call.respondData(auth.refresh(call.receive<RefreshRequest>())) }
        authenticate("auth-jwt") {
            get("/me") {
                val principal = call.appPrincipal()
                call.respondData(auth.me(principal.tenantId, principal.userId))
            }
        }
    }
}
