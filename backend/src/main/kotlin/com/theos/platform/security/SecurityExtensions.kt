package com.theos.platform.security

import com.theos.platform.domain.AuthenticationException
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.principal

fun ApplicationCall.appPrincipal(): AppPrincipal =
    principal<AppPrincipal>() ?: throw AuthenticationException()

fun ApplicationCall.require(permission: Permission): AppPrincipal =
    appPrincipal().also { it.require(permission) }

fun ApplicationCall.requireAny(vararg permissions: Permission): AppPrincipal =
    appPrincipal().also { it.requireAny(*permissions) }
