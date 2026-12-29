package com.hos.games.fundmanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "job_offers")
data class JobOfferEntity(
    @PrimaryKey val id: String,
    val officeName: String,
    val shortName: String,
    val city: String,
    val country: String,
    val chairName: String,
    val chairInitials: String,
    val fundSizeUsd: Long,
    val targetAnnualReturnPct: Double,
    val termYears: Int,
    val riskAppetite: String,
    val difficulty: String = "EASY",
    val salaryAnnualUsd: Long,
    val bonusRatePct: Double,
    val unlockStarsRequired: Int,
    val maxFall6mPct: Double,
    val maxSingleHoldingPct: Double,
    val maxCryptoPct: Double,
    val maxStartupsPct: Double,
    val minSafeAssetsPct: Double,
    val inviteNote: String,
    val firstMeetingWelcome: String
)
