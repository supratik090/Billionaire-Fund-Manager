package com.hos.games.fundmanager.data.repository

import android.content.Context
import com.hos.games.fundmanager.data.local.ObjectiveDao
import com.hos.games.fundmanager.data.local.ObjectiveEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class ObjectiveRepository(
    private val context: Context,
    private val objectiveDao: ObjectiveDao
) {
    private val riskRank = mapOf(
        "LOW" to 1,
        "MODERATE" to 2,
        "MODERATELY_HIGH" to 3,
        "HIGH" to 4
    )

    suspend fun getAllObjectives(): List<ObjectiveEntity> = withContext(Dispatchers.IO) {
        if (objectiveDao.count() == 0) {
            objectiveDao.insertAll(loadFromAssets())
        }
        objectiveDao.getAll()
    }

    /**
     * Picks 5 random eligible objectives for the First Board Meeting:
     * - Excludes exit/trim objectives that require existing holdings
     * - Respects the office's risk appetite
     */
    suspend fun pickRandomInitialObjectives(
        riskAppetite: String,
        count: Int = 5
    ): List<ObjectiveEntity> = withContext(Dispatchers.IO) {
        val all = getAllObjectives()
        val officeRank = riskRank[riskAppetite] ?: 1
        val eligible = all.filter { obj ->
            !obj.requiresHolding && (riskRank[obj.minRiskLevel] ?: 1) <= officeRank
        }
        selectCompatibleObjectives(
            pool = eligible,
            existing = emptyList(),
            riskAppetite = riskAppetite,
            totalCount = count
        )
    }

    companion object {
        private val rankMap = mapOf(
            "LOW" to 1,
            "MODERATE" to 2,
            "MODERATELY_HIGH" to 3,
            "HIGH" to 4
        )

        private val allocationRuleTypes = setOf(
            "MIN_COUNTRY_CLASS_PCT",
            "MIN_COUNTRY_CLASS_SHORT_PCT",
            "MIN_INSTRUMENT_LONG_PCT",
            "MIN_INSTRUMENT_SHORT_PCT",
            "MIN_INSTRUMENTS_SUM_PCT",
            "MIN_CLASS_PCT",
            "MIN_CLASS_LONG_PCT",
            "MIN_CLASS_SHORT_PCT",
            "MIN_CLASSES_SUM_PCT",
            "MIN_INCOME_ASSETS_PCT",
            "MIN_COUNTRIES_SUM_PCT",
            "MIN_HOME_COUNTRY_PCT",
            "MIN_SECTOR_PCT"
        )

        private fun requiredCapitalWeight(obj: ObjectiveEntity): Double =
            if (obj.ruleType in allocationRuleTypes) obj.threshold.coerceAtLeast(0.0) else 0.0

        private fun touchesIlliquidMin(obj: ObjectiveEntity): Boolean {
            if (obj.ruleType !in allocationRuleTypes) return false
            val code = obj.targetCode.uppercase()
            return code.contains("PROPERTY") || code.contains("BUSINESS") || code.contains("STARTUPS")
        }

        private fun isShortMin(obj: ObjectiveEntity): Boolean =
            obj.ruleType == "MIN_INSTRUMENT_SHORT_PCT" ||
                obj.ruleType == "MIN_CLASS_SHORT_PCT" ||
                obj.ruleType == "MIN_COUNTRY_CLASS_SHORT_PCT"

        private fun assetClassMentioned(obj: ObjectiveEntity): String? = when (obj.ruleType) {
            "MIN_CLASS_PCT", "MIN_CLASS_LONG_PCT", "MIN_CLASS_SHORT_PCT",
            "MAX_CLASS_PCT", "MAX_CLASS_REL_PCT", "MAX_LOSING_CLASS_REL_PCT",
            "TRIM_WINNING_CLASS_PCT" -> obj.targetCode.uppercase()
            "MIN_COUNTRY_CLASS_PCT", "MIN_COUNTRY_CLASS_SHORT_PCT" ->
                obj.targetCode.split(":").getOrNull(1)?.uppercase()
            else -> null
        }

        private fun isCompatible(
            candidate: ObjectiveEntity,
            chosen: List<ObjectiveEntity>,
            currentAllocatedWeight: Double
        ): Boolean {
            // Max 2 directional (SPECIFIC_TRADE) objectives per quarter
            val directionalCount = chosen.count { it.groupName == "SPECIFIC_TRADE" }
            if (candidate.groupName == "SPECIFIC_TRADE" && directionalCount >= 2) return false

            // Keep at least 40% buffer: specific allocation mandates cannot exceed 60% of capital
            val candWeight = requiredCapitalWeight(candidate)
            if (currentAllocatedWeight + candWeight > 0.6001) return false
            if (candidate.ruleType == "MIN_INVESTED_PCT" && candidate.threshold > 0.6001) return false

            for (existing in chosen) {
                if (existing.id == candidate.id) return false

                // Avoid duplicate rule types on caps/portfolio-wide rules
                if (existing.ruleType == candidate.ruleType && existing.targetCode == candidate.targetCode) return false
                if (existing.ruleType in setOf(
                        "MAX_SINGLE_HOLDING_PCT", "MAX_ILLIQUID_PCT", "MAX_SINGLE_ILLIQUID_PCT",
                        "MAX_TOTAL_SHORT_PCT", "MIN_INVESTED_PCT", "MIN_LIQUID_PCT",
                        "MIN_COUNTRY_COUNT", "MAX_SINGLE_COUNTRY_PCT", "NO_HOLDING_BELOW_PNL"
                    ) && existing.ruleType == candidate.ruleType
                ) return false

                // Contradiction 1: Short-ban vs Short-requirement
                if ((existing.ruleType == "MAX_TOTAL_SHORT_PCT" && existing.threshold <= 0.0 && isShortMin(candidate)) ||
                    (candidate.ruleType == "MAX_TOTAL_SHORT_PCT" && candidate.threshold <= 0.0 && isShortMin(existing))
                ) return false

                // Contradiction 2: Illiquid freeze / 0% cap vs Illiquid minimum requirement
                val eIlliquidBlock = existing.ruleType == "ZERO_NEW_ILLIQUID_BUYS" ||
                    (existing.ruleType == "MAX_ILLIQUID_PCT" && existing.threshold <= 0.0)
                val cIlliquidBlock = candidate.ruleType == "ZERO_NEW_ILLIQUID_BUYS" ||
                    (candidate.ruleType == "MAX_ILLIQUID_PCT" && candidate.threshold <= 0.0)
                if ((eIlliquidBlock && touchesIlliquidMin(candidate)) ||
                    (cIlliquidBlock && touchesIlliquidMin(existing))
                ) return false

                // Contradiction 3: Long vs Short on same instrument or same country+class
                if (existing.targetCode == candidate.targetCode && (
                        (existing.ruleType == "MIN_INSTRUMENT_LONG_PCT" && candidate.ruleType == "MIN_INSTRUMENT_SHORT_PCT") ||
                            (existing.ruleType == "MIN_INSTRUMENT_SHORT_PCT" && candidate.ruleType == "MIN_INSTRUMENT_LONG_PCT") ||
                            (existing.ruleType == "MIN_COUNTRY_CLASS_PCT" && candidate.ruleType == "MIN_COUNTRY_CLASS_SHORT_PCT") ||
                            (existing.ruleType == "MIN_COUNTRY_CLASS_SHORT_PCT" && candidate.ruleType == "MIN_COUNTRY_CLASS_PCT")
                        )
                ) return false

                // Contradiction 4: Min class vs Max class on same asset class
                val eCls = assetClassMentioned(existing)
                val cCls = assetClassMentioned(candidate)
                if (eCls != null && eCls == cCls) {
                    val eIsMax = existing.ruleType.startsWith("MAX_") || existing.ruleType == "TRIM_WINNING_CLASS_PCT"
                    val cIsMax = candidate.ruleType.startsWith("MAX_") || candidate.ruleType == "TRIM_WINNING_CLASS_PCT"
                    val eIsMin = existing.ruleType.startsWith("MIN_")
                    val cIsMin = candidate.ruleType.startsWith("MIN_")
                    if ((eIsMax && cIsMin) || (cIsMax && eIsMin)) return false
                    if (eIsMin && cIsMin) return false
                }

                // Contradiction 5: MAX_NON_US_SHARES_PCT (0%) vs non-US Shares or high country count
                if (existing.ruleType == "MAX_NON_US_SHARES_PCT" || candidate.ruleType == "MAX_NON_US_SHARES_PCT") {
                    val other = if (existing.ruleType == "MAX_NON_US_SHARES_PCT") candidate else existing
                    if (other.ruleType == "MIN_COUNTRY_CLASS_PCT" &&
                        other.targetCode.endsWith(":SHARES", ignoreCase = true) &&
                        !other.targetCode.startsWith("US:", ignoreCase = true)
                    ) return false
                    if (other.ruleType == "MIN_COUNTRIES_SUM_PCT" && !other.targetCode.contains("US")) return false
                }

                // Contradiction 6: Single holding cap < instrument min
                if (existing.ruleType == "MAX_SINGLE_HOLDING_PCT" && candidate.ruleType == "MIN_INSTRUMENT_LONG_PCT" &&
                    candidate.threshold > existing.threshold
                ) return false
                if (candidate.ruleType == "MAX_SINGLE_HOLDING_PCT" && existing.ruleType == "MIN_INSTRUMENT_LONG_PCT" &&
                    existing.threshold > candidate.threshold
                ) return false
            }
            return true
        }

        fun selectCompatibleObjectives(
            pool: List<ObjectiveEntity>,
            existing: List<ObjectiveEntity>,
            riskAppetite: String,
            totalCount: Int = 5,
            marketFilter: ((ObjectiveEntity) -> Boolean)? = null
        ): List<ObjectiveEntity> {
            val officeRank = rankMap[riskAppetite] ?: 1
            val chosen = existing.toMutableList()
            var allocatedWeight = chosen.sumOf { requiredCapitalWeight(it) }

            val candidates = pool
                .filter {
                    (rankMap[it.minRiskLevel] ?: 1) <= officeRank &&
                        (marketFilter == null || marketFilter(it))
                }
                .shuffled()

            for (cand in candidates) {
                if (chosen.size >= totalCount) break
                if (isCompatible(cand, chosen, allocatedWeight)) {
                    chosen.add(cand)
                    allocatedWeight += requiredCapitalWeight(cand)
                }
            }

            // Fallback: fill remaining slots with non-directional PORTFOLIO_MIX objectives if strict filter left < totalCount
            if (chosen.size < totalCount) {
                val fallback = pool
                    .filter { (rankMap[it.minRiskLevel] ?: 1) <= officeRank && it.groupName != "SPECIFIC_TRADE" }
                    .shuffled()
                for (cand in fallback) {
                    if (chosen.size >= totalCount) break
                    if (isCompatible(cand, chosen, allocatedWeight)) {
                        chosen.add(cand)
                        allocatedWeight += requiredCapitalWeight(cand)
                    }
                }
            }
            return chosen
        }
    }

    private fun loadFromAssets(): List<ObjectiveEntity> {
        val raw = context.assets.open("objectives.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val list = mutableListOf<ObjectiveEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ObjectiveEntity(
                    id = o.getString("id"),
                    groupName = o.getString("group"),
                    category = o.getString("category"),
                    title = o.getString("title"),
                    description = o.getString("description"),
                    ruleType = o.getString("ruleType"),
                    targetCode = o.getString("targetCode"),
                    threshold = o.getDouble("threshold"),
                    minRiskLevel = o.getString("minRiskLevel"),
                    phase = o.getInt("phase"),
                    requiresHolding = o.getBoolean("requiresHolding"),
                    confidencePassDelta = o.getInt("confidencePassDelta"),
                    confidenceFailDelta = o.getInt("confidenceFailDelta")
                )
            )
        }
        return list
    }
}
