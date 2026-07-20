package com.theoslms.app

import com.theoslms.app.core.security.PasswordHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityTest {
    @Test fun verifiesCorrectPasswordAndRejectsWrongPassword() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("123456", salt)
        assertTrue(PasswordHasher.verify("123456", salt, hash))
        assertFalse(PasswordHasher.verify("wrong", salt, hash))
    }
}
