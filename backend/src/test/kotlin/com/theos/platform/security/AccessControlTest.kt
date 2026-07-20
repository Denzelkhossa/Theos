package com.theos.platform.security

import com.theos.platform.domain.AuthorizationException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AccessControlTest {
    @Test
    fun `teacher can take attendance but cannot manage finance`() {
        val principal = AppPrincipal("user", "tenant", Role.TEACHER, "teacher@example.com", "token")
        assertTrue(principal.has(Permission.TAKE_ATTENDANCE))
        assertFailsWith<AuthorizationException> { principal.require(Permission.MANAGE_FINANCE) }
    }

    @Test
    fun `super admin has every permission`() {
        val principal = AppPrincipal("user", "tenant", Role.SUPER_ADMIN, "root@example.com", "token")
        Permission.entries.forEach { assertTrue(principal.has(it)) }
    }
}
