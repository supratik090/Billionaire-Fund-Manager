package com.hos.games.fundmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE playerNameNormalized = :normalizedName LIMIT 1")
    suspend fun findByPlayerName(normalizedName: String): UserProfileEntity?

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun findById(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: UserProfileEntity)

    @Query(
        """
        UPDATE user_profiles
        SET passwordHash = :passwordHash,
            passwordSalt = :passwordSalt,
            updatedAtEpochMs = :updatedAtEpochMs
        WHERE userId = :userId
        """
    )
    suspend fun updatePassword(
        userId: String,
        passwordHash: String,
        passwordSalt: String,
        updatedAtEpochMs: Long
    )

    @Query("UPDATE user_profiles SET careerEarningsUsd = :careerEarningsUsd, updatedAtEpochMs = :updatedAtEpochMs WHERE userId = :userId")
    suspend fun updateCareerEarnings(userId: String, careerEarningsUsd: Double, updatedAtEpochMs: Long)

    @Query("UPDATE user_profiles SET stars = :stars, updatedAtEpochMs = :updatedAtEpochMs WHERE userId = :userId")
    suspend fun updateStars(userId: String, stars: Int, updatedAtEpochMs: Long)

    @Query("UPDATE user_profiles SET careerWeekIndex = :careerWeekIndex, updatedAtEpochMs = :updatedAtEpochMs WHERE userId = :userId")
    suspend fun updateCareerWeekIndex(userId: String, careerWeekIndex: Int, updatedAtEpochMs: Long)

    @Query("UPDATE user_profiles SET careerHistoryJson = :careerHistoryJson, updatedAtEpochMs = :updatedAtEpochMs WHERE userId = :userId")
    suspend fun updateCareerHistory(userId: String, careerHistoryJson: String, updatedAtEpochMs: Long)
}
