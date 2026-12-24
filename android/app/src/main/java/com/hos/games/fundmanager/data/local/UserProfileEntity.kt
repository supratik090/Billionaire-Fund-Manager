package com.hos.games.fundmanager.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_profiles",
    indices = [Index(value = ["playerNameNormalized"], unique = true)]
)
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val playerName: String,
    val playerNameNormalized: String,
    val passwordHash: String,
    val passwordSalt: String,
    val passphraseHash: String,
    val careerEarningsUsd: Double = 0.0,
    val stars: Int = 0,
    val careerWeekIndex: Int = 0,
    val careerHistoryJson: String = "[]",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)
