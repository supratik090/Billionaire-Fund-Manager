package com.hos.games.fundmanager.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "resume_experiences",
    indices = [Index(value = ["userId"])]
)
data class ResumeExperienceEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val offerId: String,
    val officeName: String,
    val city: String,
    val jobStartWeekIndex: Int,
    val lastUpdatedWeekIndex: Int,
    val startMonthYear: String,
    val endMonthYear: String,
    val durationWeeks: Int,
    val status: String,
    val capitalManagedUsd: Double,
    val finalFundValueUsd: Double,
    val targetReturnPct: Double,
    val annualReturnPct: Double,
    val worstFall6mPct: Double,
    val maxFallLimitPct: Double,
    val objectivesMet: Int,
    val objectivesTotal: Int,
    val boardMeetingsSurvived: Int,
    val assetClassesTradedJson: String,
    val updatedAtEpochMs: Long
)
