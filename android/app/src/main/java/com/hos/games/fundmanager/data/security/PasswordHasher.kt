package com.hos.games.fundmanager.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 65536
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(hash)
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHash: String): Boolean {
        val computed = hashPassword(password, saltBase64)
        return MessageDigest.isEqual(computed.toByteArray(), expectedHash.toByteArray())
    }

    fun hashPassphrase(passphrase: String): String {
        val normalized = passphrase.trim().lowercase().replace(Regex("\\s+"), " ")
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return Base64.getEncoder().encodeToString(digest)
    }

    fun verifyPassphrase(passphrase: String, expectedHash: String): Boolean {
        val computed = hashPassphrase(passphrase)
        return MessageDigest.isEqual(computed.toByteArray(), expectedHash.toByteArray())
    }
}
