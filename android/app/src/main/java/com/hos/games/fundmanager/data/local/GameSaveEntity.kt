package com.hos.games.fundmanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_saves")
data class GameSaveEntity(
    @PrimaryKey val userId: String,
    val offerId: String,
    val gameName: String,
    val currentWeekIndex: Int,
    val dateLabel: String,
    val boardConfidence: Int,
    val fundValueUsd: Double,
    val salaryEarnedUsd: Double,
    val bonusEarnedUsd: Double,
    val stateJson: String,
    val updatedAtEpochMs: Long
)
