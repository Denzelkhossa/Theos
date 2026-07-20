package com.theos.platform.security

import com.theos.platform.domain.AuthorizationException
import io.ktor.server.auth.Principal

enum class Role {
    STUDENT,
    GUARDIAN,
    TEACHER,
    SCHOOL_ADMIN,
    SCHOOL_OWNER,
    FINANCE,
    SECRETARY,
    SUPER_ADMIN
}

enum class Permission {
    READ_SELF,
    READ_DASHBOARD,
    MANAGE_STUDENTS,
    MANAGE_CLASSES,
    TAKE_ATTENDANCE,
    MANAGE_GRADES,
    MANAGE_COURSES,
    MANAGE_FINANCE,
    MANAGE_BRANDING,
    MANAGE_TEAM,
    MANAGE_TENANT,
    MANAGE_PLATFORM,
    SYNC_DATA
}

private val rolePermissions = mapOf(
    Role.STUDENT to setOf(Permission.READ_SELF, Permission.SYNC_DATA),
    Role.GUARDIAN to setOf(Permission.READ_SELF),
    Role.TEACHER to setOf(
        Permission.READ_SELF,
        Permission.READ_DASHBOARD,
        Permission.TAKE_ATTENDANCE,
        Permission.MANAGE_GRADES,
        Permission.MANAGE_COURSES,
        Permission.SYNC_DATA
    ),
    Role.SECRETARY to setOf(
        Permission.READ_DASHBOARD,
        Permission.MANAGE_STUDENTS,
        Permission.MANAGE_CLASSES,
        Permission.TAKE_ATTENDANCE,
        Permission.SYNC_DATA
    ),
    Role.FINANCE to setOf(Permission.READ_DASHBOARD, Permission.MANAGE_FINANCE, Permission.SYNC_DATA),
    Role.SCHOOL_ADMIN to Permission.entries.filterNot { it == Permission.MANAGE_PLATFORM }.toSet(),
    Role.SCHOOL_OWNER to Permission.entries.filterNot { it == Permission.MANAGE_PLATFORM }.toSet(),
    Role.SUPER_ADMIN to Permission.entries.toSet()
)

data class AppPrincipal(
    val userId: String,
    val tenantId: String,
    val role: Role,
    val email: String,
    val tokenId: String
) : Principal {
    fun has(permission: Permission): Boolean = permission in rolePermissions.getValue(role)

    fun require(permission: Permission) {
        if (!has(permission)) throw AuthorizationException()
    }

    fun requireAny(vararg permissions: Permission) {
        if (permissions.none(::has)) throw AuthorizationException()
    }
}
