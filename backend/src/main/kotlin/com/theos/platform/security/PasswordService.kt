package com.theos.platform.security

import at.favre.lib.crypto.bcrypt.BCrypt

class PasswordService(private val cost: Int = 12) {
    fun hash(password: String): String {
        require(password.length >= 8) { "A senha deve conter pelo menos 8 caracteres." }
        return BCrypt.withDefaults().hashToString(cost, password.toCharArray())
    }

    fun verify(password: String, hash: String): Boolean =
        BCrypt.verifyer().verify(password.toCharArray(), hash).verified
}
