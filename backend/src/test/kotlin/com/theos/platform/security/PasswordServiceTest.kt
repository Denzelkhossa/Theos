package com.theos.platform.security

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PasswordServiceTest {
    private val service = PasswordService(cost = 4)

    @Test
    fun `hash verifies only the original password`() {
        val hash = service.hash("secure-password")
        assertTrue(service.verify("secure-password", hash))
        assertFalse(service.verify("wrong-password", hash))
    }
}
