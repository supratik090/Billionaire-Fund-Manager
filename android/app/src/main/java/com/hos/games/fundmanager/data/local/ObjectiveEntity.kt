package com.hos.games.fundmanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "objectives")
data class ObjectiveEntity(
    @PrimaryKey val id: String,
    val groupName: String,
    val category: String,
    val title: String,
    val description: String,
    val ruleType: String,
    val targetCode: String,
    val threshold: Double,
    val minRiskLevel: String,
    val phase: Int,
    val requiresHolding: Boolean,
    val confidencePassDelta: Int,
    val confidenceFailDelta: Int
)
