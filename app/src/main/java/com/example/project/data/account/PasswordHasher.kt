package com.example.project.data.account

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

    private const val ITERATIONS = 120000
    private const val KEY_LENGTH = 256

    fun generateSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        return salt.joinToString("") {
            "%02x".format(it)
        }
    }

    fun hashPassword(
        password: String,
        salt: String
    ): String {

        val saltBytes = salt.chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()

        val spec = PBEKeySpec(
            password.toCharArray(),
            saltBytes,
            ITERATIONS,
            KEY_LENGTH
        )

        val factory = SecretKeyFactory.getInstance(
            "PBKDF2WithHmacSHA256"
        )

        val hash = factory.generateSecret(spec).encoded

        spec.clearPassword()

        return hash.joinToString("") {
            "%02x".format(it)
        }
    }

    fun verifyPassword(
        password: String,
        salt: String,
        expectedHash: String
    ): Boolean {

        val actualHash = hashPassword(password, salt)

        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}