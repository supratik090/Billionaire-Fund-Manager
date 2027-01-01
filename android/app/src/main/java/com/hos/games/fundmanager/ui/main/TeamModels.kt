package com.hos.games.fundmanager.ui.main

enum class TeamDepartment(val label: String) {
    RISK("Risk"),
    RESEARCH("Research"),
    IT("IT")
}

data class RosterCandidateTemplate(
    val id: String,
    val name: String,
    val gender: String,
    val team: TeamDepartment,
    val tier: String,
    val baseSkill: Int,
    val salaryUsd: Long
)

data class HiredEmployee(
    val id: String,
    val name: String,
    val gender: String,
    val team: TeamDepartment,
    val tier: String,
    val skillProgress: Double,
    val annualSalaryUsd: Long,
    val noticeWeeksRemaining: Int? = null,
    val noticeReason: String? = null,
    val joiningWeeksRemaining: Int? = null,
    val raiseAskPct: Int = 0,
    val yearSkillGained: Double = 0.0,
    val severanceOnExit: Boolean = false,
    val weeksWorked: Int = 0,
    val advisedTradesCount: Int = 0,
    val itFailuresCount: Int = 0,
    val warningsCount: Int = 0
) {
    val skill: Int get() = skillProgress.toInt().coerceIn(1, 100)
}

data class TeamApplicant(
    val id: String,
    val name: String,
    val gender: String,
    val team: TeamDepartment,
    val tier: String,
    val skill: Int,
    val annualSalaryUsd: Long,
    val weeksRemaining: Int
)

data class TeamNotification(
    val id: String,
    val message: String,
    val employeeId: String? = null,
    val isPoachOffer: Boolean = false,
    val raisePct: Int = 0
)

data class EmployeeBonusModalState(
    val completedYear: Int,
    val fundGrowthUsd: Double,
    val totalPoolUsd: Double,
    val employees: List<HiredEmployee>
)

data class ItTradeFailureModalState(
    val title: String,
    val message: String,
    val itLevel: Int,
    val failedCount: Int,
    val delayedCount: Int
)

data class EmployeeResignationModalState(
    val employeeId: String,
    val name: String,
    val teamLabel: String,
    val skill: Int,
    val currentSalaryUsd: Long,
    val raisePct: Int,
    val noticeWeeks: Int
)

data class TopApplicantModalState(
    val applicantId: String,
    val name: String,
    val gender: String,
    val team: TeamDepartment,
    val tier: String,
    val skill: Int,
    val annualSalaryUsd: Long,
    val weeksRemaining: Int
)

data class SkillAllocationModalState(
    val totalSkillPoints: Int,
    val employees: List<HiredEmployee>
)

data class BoardLayoffModalState(
    val requiredCount: Int,
    val reason: String,
    val employees: List<HiredEmployee>
)

data class AutoCloseNoticeItem(
    val instrumentName: String,
    val isShort: Boolean,
    val units: Long,
    val estimatedValueUsd: Double
)

data class AutoCloseNoticeModalState(
    val weekIndex: Int,
    val items: List<AutoCloseNoticeItem>
)

data class RcaModalState(
    val instrumentName: String,
    val isShort: Boolean,
    val units: Long,
    val entryPriceUsd: Double,
    val exitPriceUsd: Double,
    val realizedLossUsd: Double,
    val fundLossPct: Double,
    val researchEmployee: HiredEmployee?,
    val riskEmployee: HiredEmployee?,
    val activeCandidates: List<HiredEmployee>
)

fun trainingPointCostPerSkill(currentSkill: Int): Int = when {
    currentSkill < 70 -> 1
    currentSkill < 80 -> 2
    currentSkill < 85 -> 3
    currentSkill < 90 -> 4
    else -> 5
}

fun applyTrainingPointsToSkill(currentSkillProgress: Double, trainingPoints: Int): Double {
    var progress = currentSkillProgress
    repeat(trainingPoints.coerceAtLeast(0)) {
        val curSkill = progress.toInt().coerceIn(1, 100)
        if (curSkill >= 100) return 100.0
        val cost = trainingPointCostPerSkill(curSkill)
        progress = (progress + (1.0 / cost)).coerceAtMost(100.0)
    }
    return progress
}
