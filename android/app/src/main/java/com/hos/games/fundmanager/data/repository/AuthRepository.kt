package com.hos.games.fundmanager.data.repository

import com.hos.games.fundmanager.data.local.UserProfileDao
import com.hos.games.fundmanager.data.local.UserProfileEntity
import com.hos.games.fundmanager.data.remote.FirebaseUserSync
import com.hos.games.fundmanager.data.security.PasswordHasher
import java.util.UUID

sealed class AuthResult {
    data class Success(val profile: UserProfileEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val userDao: UserProfileDao,
    private val firebaseSync: FirebaseUserSync
) {
    private fun normalize(name: String): String = name.trim().lowercase()

    suspend fun findById(userId: String): UserProfileEntity? = userDao.findById(userId)

    suspend fun register(
        playerName: String,
        password: String,
        passphrase: String,
        confirmedSaved: Boolean
    ): AuthResult {
        val trimmedName = playerName.trim()
        if (trimmedName.isEmpty()) return AuthResult.Error("Enter a player name.")
        if (password.length < 8) return AuthResult.Error("Password must be at least 8 characters.")

        val words = passphrase.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size < 4) return AuthResult.Error("Recovery passphrase must be at least 4 words.")
        if (!confirmedSaved) return AuthResult.Error("Please confirm you have saved your passphrase.")

        val normalized = normalize(trimmedName)
        if (normalized == TEST_USER_NAME) {
            return AuthResult.Error("This player name is reserved.")
        }
        if (userDao.findByPlayerName(normalized) != null) {
            return AuthResult.Error("A profile with this player name already exists.")
        }
        if (firebaseSync.doesPlayerNameExist(normalized)) {
            return AuthResult.Error("A profile with this player name already exists.")
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSalt()
        val profile = UserProfileEntity(
            userId = UUID.randomUUID().toString(),
            playerName = trimmedName,
            playerNameNormalized = normalized,
            passwordHash = PasswordHasher.hashPassword(password, salt),
            passwordSalt = salt,
            passphraseHash = PasswordHasher.hashPassphrase(passphrase),
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )

        userDao.insert(profile)
        firebaseSync.upsertUserCredentials(profile)
        return AuthResult.Success(profile)
    }

    suspend fun login(playerName: String, password: String): AuthResult {
        val normalized = normalize(playerName)
        if (normalized.isEmpty()) return AuthResult.Error("Enter your player name.")
        if (password.isEmpty()) return AuthResult.Error("Enter your password.")

        if (normalized == TEST_USER_NAME && password == TEST_USER_PASS) {
            val existing = userDao.findByPlayerName(TEST_USER_NAME) ?: userDao.findById(TEST_USER_ID)
            if (existing != null) {
                return AuthResult.Success(existing)
            }
            val now = System.currentTimeMillis()
            val salt = PasswordHasher.generateSalt()
            val testProfile = UserProfileEntity(
                userId = TEST_USER_ID,
                playerName = TEST_USER_NAME,
                playerNameNormalized = TEST_USER_NAME,
                passwordHash = PasswordHasher.hashPassword(TEST_USER_PASS, salt),
                passwordSalt = salt,
                passphraseHash = PasswordHasher.hashPassphrase("test user default login"),
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            userDao.insert(testProfile)
            return AuthResult.Success(testProfile)
        }

        val profile = userDao.findByPlayerName(normalized)
            ?: return AuthResult.Error("Profile not found.")

        val ok = PasswordHasher.verifyPassword(password, profile.passwordSalt, profile.passwordHash)
        return if (ok) {
            AuthResult.Success(profile)
        } else {
            AuthResult.Error("Incorrect password.")
        }
    }

    suspend fun resetPassword(
        playerName: String,
        passphrase: String,
        newPassword: String
    ): AuthResult {
        val normalized = normalize(playerName)
        if (normalized.isEmpty()) return AuthResult.Error("Enter your player name.")
        if (passphrase.trim().isEmpty()) return AuthResult.Error("Enter your recovery passphrase.")
        if (newPassword.length < 8) return AuthResult.Error("New password must be at least 8 characters.")

        val profile = userDao.findByPlayerName(normalized)
            ?: return AuthResult.Error("Profile not found.")

        if (!PasswordHasher.verifyPassphrase(passphrase, profile.passphraseHash)) {
            return AuthResult.Error("Recovery passphrase does not match.")
        }

        val now = System.currentTimeMillis()
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        userDao.updatePassword(profile.userId, newHash, newSalt, now)

        val updated = profile.copy(
            passwordHash = newHash,
            passwordSalt = newSalt,
            updatedAtEpochMs = now
        )
        firebaseSync.upsertUserCredentials(updated)
        return AuthResult.Success(updated)
    }

    companion object {
        const val TEST_USER_ID = "default_test_user"
        const val TEST_USER_NAME = "testuser"
        const val TEST_USER_PASS = "test1234"

        fun isTestUser(userId: String?, playerName: String? = null): Boolean =
            userId == TEST_USER_ID || playerName?.trim()?.lowercase() == TEST_USER_NAME
    }
}
