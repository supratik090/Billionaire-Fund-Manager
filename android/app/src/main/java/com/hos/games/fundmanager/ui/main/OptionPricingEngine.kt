package com.hos.games.fundmanager.ui.main

import com.hos.games.fundmanager.data.repository.MarketInstrument
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

enum class OptionType(val label: String) {
    CALL("Call"),
    PUT("Put")
}

object OptionPricingEngine {

    val EXPIRY_OPTIONS_WEEKS = listOf(5, 10, 15, 20)
    val STRIKE_OFFSETS_PCT = listOf(-10, -5, 0, 5, 10)

    fun isEligibleUnderlying(inst: MarketInstrument): Boolean =
        inst.assetClass == AssetClassType.COMMODITIES ||
            inst.assetClass == AssetClassType.BONDS ||
            (inst.assetClass == AssetClassType.SHARES && inst.sector.equals("INDEX", ignoreCase = true))

    fun annualizedVolatility(prices: List<Double>): Double {
        if (prices.size < 4) return 0.25
        val logReturns = mutableListOf<Double>()
        for (i in 1 until prices.size) {
            val prev = prices[i - 1]
            val curr = prices[i]
            if (prev > 0.0 && curr > 0.0) {
                logReturns.add(ln(curr / prev))
            }
        }
        if (logReturns.size < 3) return 0.25
        val mean = logReturns.average()
        val variance = logReturns.sumOf { (it - mean) * (it - mean) } / (logReturns.size - 1).coerceAtLeast(1)
        val weeklyStd = sqrt(variance)
        return (weeklyStd * sqrt(52.0)).coerceIn(0.08, 1.00)
    }

    fun intrinsicValue(spot: Double, strike: Double, isCall: Boolean): Double =
        if (isCall) max(spot - strike, 0.0) else max(strike - spot, 0.0)

    fun blackScholesPrice(
        spot: Double,
        strike: Double,
        timeYears: Double,
        riskFreeRate: Double,
        volatility: Double,
        isCall: Boolean
    ): Double {
        if (spot <= 0.0 || strike <= 0.0) return 0.0
        if (timeYears <= 0.0) {
            return intrinsicValue(spot, strike, isCall)
        }
        val baseSigma = volatility.coerceIn(0.08, 1.50)
        val moneynessDiff = abs(spot - strike) / spot
        val smileAdd = when {
            moneynessDiff >= 0.08 -> 0.06
            moneynessDiff >= 0.03 -> 0.03
            else -> 0.0
        }
        val sigma = (baseSigma + smileAdd).coerceIn(0.08, 1.50)
        val sqrtT = sqrt(timeYears)
        val d1 = (ln(spot / strike) + (riskFreeRate + 0.5 * sigma * sigma) * timeYears) / (sigma * sqrtT)
        val d2 = d1 - sigma * sqrtT
        val raw = if (isCall) {
            spot * normalCdf(d1) - strike * exp(-riskFreeRate * timeYears) * normalCdf(d2)
        } else {
            strike * exp(-riskFreeRate * timeYears) * normalCdf(-d2) - spot * normalCdf(-d1)
        }
        val minTimeFloor = spot * 0.006 * sqrt((timeYears * 52.0 / 20.0).coerceIn(0.05, 1.0))
        return max(raw, max(intrinsicValue(spot, strike, isCall), minTimeFloor))
    }

    private fun normalCdf(x: Double): Double {
        val sign = if (x < 0.0) -1.0 else 1.0
        val z = abs(x) / sqrt(2.0)
        val t = 1.0 / (1.0 + 0.3275911 * z)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-z * z)
        return 0.5 * (1.0 + sign * y)
    }
}
