package com.gamepulse.core.security

interface SecretCodec {
    fun encrypt(plaintext: String): String

    fun decrypt(encoded: String): String
}
