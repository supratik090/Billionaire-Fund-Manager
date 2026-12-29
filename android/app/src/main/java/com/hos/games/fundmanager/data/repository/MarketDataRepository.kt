package com.hos.games.fundmanager.data.repository

import android.content.Context
import com.hos.games.fundmanager.ui.main.AssetClassType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class MarketInstrument(
    val id: String,
    val ticker: String,
    val name: String,
    val assetClass: AssetClassType,
    val sector: String,
    val country: String,
    val currency: String,
    val unitType: String,
    val annualRentUsd: Double = 0.0
)

data class WeeklyNewsItem(
    val weekDate: String,
    val monthLabel: String,
    val country: String,
    val category: String,
    val headline: String,
    val watch: String,
    val impact: String
)

class MarketDataRepository(private val context: Context) {

    private val loadMutex = Mutex()

    @Volatile
    private var instrumentsCache: List<MarketInstrument>? = null

    @Volatile
    private var weeklyPricesCache: Map<String, List<Pair<String, Double>>>? = null

    @Volatile
    private var weeklyNewsCache: Map<String, List<WeeklyNewsItem>>? = null

    @Volatile
    private var canonicalWeeksCache: List<String>? = null

    fun loadTeamRosterJson(): String =
        context.assets.open("team_roster.json").bufferedReader().use { it.readText() }

    suspend fun loadIfNeeded() = loadMutex.withLock {
        withContext(Dispatchers.IO) {
            if (instrumentsCache != null && weeklyPricesCache != null) return@withContext

        val instruments = mutableListOf<MarketInstrument>()
        BufferedReader(InputStreamReader(context.assets.open("instruments.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = line.split(",")
                if (parts.size >= 8) {
                    val rawClass = parts[3]
                    val mappedClass = when (rawClass) {
                        "SHARES_INDEX", "SHARES" -> AssetClassType.SHARES
                        "BONDS" -> AssetClassType.BONDS
                        "COMMODITIES" -> AssetClassType.COMMODITIES
                        "CRYPTO" -> AssetClassType.CRYPTO
                        "FX" -> AssetClassType.FX
                        "CASH" -> AssetClassType.CASH
                        else -> AssetClassType.SHARES
                    }
                    instruments.add(
                        MarketInstrument(
                            id = parts[0],
                            ticker = parts[1],
                            name = parts[2],
                            assetClass = mappedClass,
                            sector = parts[4],
                            country = parts[5],
                            currency = parts[6],
                            unitType = parts[7]
                        )
                    )
                }
                line = reader.readLine()
            }
        }

        val priceMap = HashMap<String, MutableList<Pair<String, Double>>>(160)
        BufferedReader(InputStreamReader(context.assets.open("weekly_market_data.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = line.split(",")
                if (parts.size >= 4) {
                    val id = parts[0]
                    val date = parts[1]
                    val usdVal = parts[3].toDoubleOrNull()
                    if (usdVal != null) {
                        priceMap.getOrPut(id) { ArrayList(370) }.add(date to usdVal)
                    }
                }
                line = reader.readLine()
            }
        }

        // Load Businesses
        BufferedReader(InputStreamReader(context.assets.open("businesses.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = parseCsvRow(line)
                if (parts.size >= 4) {
                    val id = parts[0]
                    instruments.add(
                        MarketInstrument(
                            id = id,
                            ticker = id,
                            name = parts[1],
                            assetClass = AssetClassType.BUSINESS,
                            sector = parts[3],
                            country = parts[2],
                            currency = "USD",
                            unitType = "% stake"
                        )
                    )
                }
                line = reader.readLine()
            }
        }
        BufferedReader(InputStreamReader(context.assets.open("weekly_business_data.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = line.split(",")
                if (parts.size >= 3) {
                    val id = parts[0]
                    val date = parts[1]
                    val valuationUsd = parts[2].toDoubleOrNull()
                    if (valuationUsd != null) {
                        // 1 unit = 1% stake
                        priceMap.getOrPut(id) { ArrayList(370) }.add(date to (valuationUsd / 100.0))
                    }
                }
                line = reader.readLine()
            }
        }

        // Load Startups
        val startupBaseStakeMap = HashMap<String, Double>()
        BufferedReader(InputStreamReader(context.assets.open("startups.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = parseCsvRow(line)
                if (parts.size >= 5) {
                    val id = parts[0]
                    val fundingUsd = parts[4].toDoubleOrNull() ?: 10_000_000.0
                    startupBaseStakeMap[id] = fundingUsd / 100.0
                    instruments.add(
                        MarketInstrument(
                            id = id,
                            ticker = id,
                            name = parts[1],
                            assetClass = AssetClassType.STARTUPS,
                            sector = parts[3],
                            country = parts[2],
                            currency = "USD",
                            unitType = "% equity"
                        )
                    )
                }
                line = reader.readLine()
            }
        }
        BufferedReader(InputStreamReader(context.assets.open("weekly_startup_data.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = line.split(",")
                if (parts.size >= 3) {
                    val id = parts[0]
                    val date = parts[1]
                    val idx = parts[2].toDoubleOrNull()
                    val baseStake = startupBaseStakeMap[id]
                    if (idx != null && baseStake != null) {
                        priceMap.getOrPut(id) { ArrayList(370) }.add(date to (baseStake * idx))
                    }
                }
                line = reader.readLine()
            }
        }

        // Load Properties (Commercial & Residential, bought outright as 1 unit)
        BufferedReader(InputStreamReader(context.assets.open("properties.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = parseCsvRow(line)
                if (parts.size >= 7) {
                    val id = parts[0]
                    val city = parts[1]
                    val country = parts[2]
                    val propType = when (parts[3]) {
                        "COMMERCIAL" -> "Commercial"
                        "FLAT_3BHK" -> "Residential · 3-BHK"
                        "PENTHOUSE" -> "Residential · Penthouse"
                        else -> parts[3]
                    }
                    val name = parts[4]
                    val annualRent = parts[6].toDoubleOrNull() ?: 0.0
                    instruments.add(
                        MarketInstrument(
                            id = id,
                            ticker = id,
                            name = "$name ($city)",
                            assetClass = AssetClassType.PROPERTY,
                            sector = propType,
                            country = country,
                            currency = "USD",
                            unitType = "property",
                            annualRentUsd = annualRent
                        )
                    )
                }
                line = reader.readLine()
            }
        }
        BufferedReader(InputStreamReader(context.assets.open("weekly_property_data.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = line.split(",")
                if (parts.size >= 3) {
                    val id = parts[0]
                    val date = parts[1]
                    val priceUsd = parts[2].toDoubleOrNull()
                    if (priceUsd != null) {
                        priceMap.getOrPut(id) { ArrayList(370) }.add(date to priceUsd)
                    }
                }
                line = reader.readLine()
            }
        }

        val newsMap = HashMap<String, MutableList<WeeklyNewsItem>>(380)
        BufferedReader(InputStreamReader(context.assets.open("weekly_news.csv"))).use { reader ->
            reader.readLine() // header
            var line = reader.readLine()
            while (line != null) {
                val parts = parseCsvRow(line)
                if (parts.size >= 7) {
                    val item = WeeklyNewsItem(
                        weekDate = parts[0],
                        monthLabel = parts[1],
                        country = parts[2],
                        category = parts[3],
                        headline = parts[4],
                        watch = parts[5],
                        impact = parts[6]
                    )
                    newsMap.getOrPut(item.weekDate) { ArrayList(5) }.add(item)
                }
                line = reader.readLine()
            }
        }

        instrumentsCache = instruments
        weeklyPricesCache = priceMap
        weeklyNewsCache = newsMap
        canonicalWeeksCache = priceMap["US_IDX_SP500"]?.map { it.first } ?: emptyList()
        }
    }

    fun getNewsForWeek(weekIndex: Int): List<WeeklyNewsItem> {
        val weeks = canonicalWeeksCache ?: return emptyList()
        if (weeks.isEmpty()) return emptyList()
        val wdate = weeks[weekIndex.coerceIn(0, weeks.lastIndex)]
        return weeklyNewsCache?.get(wdate) ?: emptyList()
    }

    private fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString())
        return out
    }

    fun getInstruments(): List<MarketInstrument> = instrumentsCache ?: emptyList()

    fun getInstrument(id: String): MarketInstrument? = instrumentsCache?.firstOrNull { it.id == id }

    fun getPriceAtWeek(instrumentId: String, weekIndex: Int): Double {
        val inst = getInstrument(instrumentId)
        val list = weeklyPricesCache?.get(instrumentId) ?: return 100.0
        val idx = weekIndex.coerceIn(0, list.lastIndex)
        val raw = list[idx].second
        return if (inst?.unitType == "YIELD_PCT") {
            val baseYield = list[0].second
            val weeks = idx.toDouble()
            val coupon = (baseYield / 100.0) * (weeks / 52.0)
            val priceMove = -8.2 * ((raw - baseYield) / 100.0)
            (100.0 * (1.0 + coupon + priceMove)).coerceAtLeast(20.0)
        } else {
            raw
        }
    }

    fun getSeriesSlice(instrumentId: String, upToWeekIndex: Int, maxPoints: Int = 26): List<Pair<String, Double>> {
        val list = weeklyPricesCache?.get(instrumentId) ?: return emptyList()
        val end = (upToWeekIndex + 1).coerceIn(1, list.size)
        val start = (end - maxPoints).coerceAtLeast(0)
        return (start until end).map { i ->
            list[i].first to getPriceAtWeek(instrumentId, i)
        }
    }

    fun getFutureReturnPct(instrumentId: String, fromWeekIndex: Int, lookaheadWeeks: Int = 8): Double {
        val list = weeklyPricesCache?.get(instrumentId) ?: return 0.0
        if (list.isEmpty()) return 0.0
        val p0 = getPriceAtWeek(instrumentId, fromWeekIndex)
        val futureIdx = (fromWeekIndex + lookaheadWeeks).coerceAtMost(list.lastIndex)
        val p1 = getPriceAtWeek(instrumentId, futureIdx)
        return if (p0 > 0.0) ((p1 - p0) / p0) * 100.0 else 0.0
    }

    /**
     * Scans the next [lookaheadWeeks] and returns the worst adverse move (%)
     * and the week offset where it occurs.
     * Negative return = adverse move (price fall for longs, price rally for shorts).
     */
    fun getFutureMaxDrawdownPct(
        instrumentId: String,
        fromWeekIndex: Int,
        lookaheadWeeks: Int,
        isShort: Boolean = false
    ): Pair<Double, Int> {
        val list = weeklyPricesCache?.get(instrumentId) ?: return 0.0 to 1
        if (list.isEmpty() || lookaheadWeeks <= 0) return 0.0 to 1
        val p0 = getPriceAtWeek(instrumentId, fromWeekIndex)
        if (p0 <= 0.0) return 0.0 to 1
        var worstMove = 0.0
        var worstWeek = 1
        val maxIdx = (fromWeekIndex + lookaheadWeeks).coerceAtMost(list.lastIndex)
        for (idx in (fromWeekIndex + 1)..maxIdx) {
            val pw = getPriceAtWeek(instrumentId, idx)
            val movePct = if (isShort) {
                ((p0 - pw) / p0) * 100.0
            } else {
                ((pw - p0) / p0) * 100.0
            }
            if (movePct < worstMove) {
                worstMove = movePct
                worstWeek = idx - fromWeekIndex
            }
        }
        return worstMove to worstWeek
    }
}
