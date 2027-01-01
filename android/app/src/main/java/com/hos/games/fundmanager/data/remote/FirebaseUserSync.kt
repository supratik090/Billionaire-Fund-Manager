package com.hos.games.fundmanager.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.hos.games.fundmanager.data.local.UserProfileEntity
import kotlinx.coroutines.tasks.await

/**
 * Syncs user credentials (userId, playerName, passphraseHash, passwordHash) to Firebase Firestore.
 * Gracefully skips remote calls if Firebase is not yet configured (e.g. google-services.json not added).
 */
data class LeaderboardEntry(
    val userId: String,
    val playerName: String,
    val careerEarningsUsd: Double,
    val currentGameName: String,
    val currentTurns: Int,
    val fundValueUsd: Double = 0.0
)

class FirebaseUserSync(private val context: Context) {

    private val firestore: FirebaseFirestore?
        get() = runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseFirestore.getInstance()
            } else {
                null
            }
        }.getOrNull()

    suspend fun doesPlayerNameExist(normalizedName: String): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val snap = db.collection("users")
                .whereEqualTo("playerNameNormalized", normalizedName)
                .limit(1)
                .get()
                .await()
            if (!snap.isEmpty) {
                true
            } else {
                val allSnap = db.collection("users").get().await()
                allSnap.documents.any { doc ->
                    doc.getString("playerName")?.trim()?.lowercase() == normalizedName
                }
            }
        }.onFailure { err ->
            Log.w("FirebaseUserSync", "Player name check failed: ${err.message}")
        }.getOrDefault(false)
    }

    suspend fun upsertUserCredentials(profile: UserProfileEntity) {
        if (com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(profile.userId, profile.playerName)) return
        val db = firestore ?: return
        val payload = hashMapOf(
            "userId" to profile.userId,
            "playerName" to profile.playerName,
            "playerNameNormalized" to profile.playerNameNormalized,
            "passphraseHash" to profile.passphraseHash,
            "passwordHash" to profile.passwordHash,
            "passwordSalt" to profile.passwordSalt,
            "createdAtEpochMs" to profile.createdAtEpochMs,
            "updatedAtEpochMs" to profile.updatedAtEpochMs
        )
        runCatching {
            db.collection("users")
                .document(profile.userId)
                .set(payload, SetOptions.merge())
                .await()
        }.onFailure { err ->
            Log.w("FirebaseUserSync", "Firestore sync skipped/failed: ${err.message}")
        }
    }

    suspend fun syncGameProgress(
        userId: String,
        playerName: String,
        gameName: String,
        turnsCompleted: Int,
        salaryEarnedUsd: Double,
        bonusEarnedUsd: Double,
        careerEarningsUsd: Double,
        stars: Int = 0,
        fundValueUsd: Double,
        boardConfidence: Int,
        isActive: Boolean
    ) {
        if (com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(userId, playerName)) return
        val db = firestore ?: return
        val payload = hashMapOf(
            "playerName" to playerName,
            "currentGameName" to gameName,
            "currentTurns" to turnsCompleted,
            "salaryEarnedUsd" to salaryEarnedUsd,
            "bonusEarnedUsd" to bonusEarnedUsd,
            "totalPersonalEarningsUsd" to (salaryEarnedUsd + bonusEarnedUsd),
            "careerEarningsUsd" to careerEarningsUsd,
            "stars" to stars,
            "fundValueUsd" to fundValueUsd,
            "boardConfidence" to boardConfidence,
            "hasActiveGame" to isActive,
            "gameUpdatedAtEpochMs" to System.currentTimeMillis()
        )
        runCatching {
            db.collection("users")
                .document(userId)
                .set(payload, SetOptions.merge())
                .await()
        }.onFailure { err ->
            Log.w("FirebaseUserSync", "Firestore game sync skipped/failed: ${err.message}")
        }
    }

    suspend fun fetchGlobalLeaderboard(limit: Int = 20): List<LeaderboardEntry> {
        val db = firestore ?: return emptyList()
        return runCatching {
            val snap = db.collection("users").get().await()
            snap.documents.mapNotNull { doc ->
                val name = doc.getString("playerName") ?: return@mapNotNull null
                val uid = doc.getString("userId") ?: doc.id
                if (com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(uid, name)) {
                    return@mapNotNull null
                }
                val career = doc.getDouble("careerEarningsUsd")
                    ?: doc.getDouble("totalPersonalEarningsUsd")
                    ?: 0.0
                LeaderboardEntry(
                    userId = uid,
                    playerName = name,
                    careerEarningsUsd = career,
                    currentGameName = doc.getString("currentGameName") ?: "",
                    currentTurns = (doc.getLong("currentTurns") ?: 0L).toInt(),
                    fundValueUsd = doc.getDouble("fundValueUsd") ?: 0.0
                )
            }
                .sortedByDescending { it.careerEarningsUsd }
                .take(limit)
        }.onFailure { err ->
            Log.w("FirebaseUserSync", "Leaderboard fetch failed: ${err.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun submitAppReview(
        userId: String,
        playerName: String,
        rating: Int,
        comment: String
    ) {
        val db = firestore ?: return
        val payload = hashMapOf(
            "userId" to userId,
            "playerName" to playerName,
            "rating" to rating,
            "comment" to comment.trim(),
            "submittedAtEpochMs" to System.currentTimeMillis()
        )
        runCatching {
            db.collection("app_reviews")
                .add(payload)
                .await()
        }.onFailure { err ->
            Log.w("FirebaseUserSync", "Review submit skipped/failed: ${err.message}")
        }
    }
}
