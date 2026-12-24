package com.hos.games.fundmanager.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hos.games.fundmanager.data.local.GameSaveDao
import com.hos.games.fundmanager.data.local.GameSaveEntity
import com.hos.games.fundmanager.data.local.JobOfferDao
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.data.local.ObjectiveEntity
import com.hos.games.fundmanager.data.local.ResumeDao
import com.hos.games.fundmanager.data.local.ResumeExperienceEntity
import com.hos.games.fundmanager.data.local.ReviewPromptManager
import com.hos.games.fundmanager.data.local.UserProfileDao
import com.hos.games.fundmanager.data.remote.FirebaseUserSync
import com.hos.games.fundmanager.data.remote.LeaderboardEntry
import com.hos.games.fundmanager.data.repository.MarketDataRepository
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.data.repository.ObjectiveRepository
import com.hos.games.fundmanager.data.repository.WeeklyNewsItem
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

enum class AssetClassType(val label: String) {
    SHARES("Shares"),
    BONDS("Bonds"),
    PROPERTY("Property"),
    COMMODITIES("Commodities"),
    CRYPTO("Crypto"),
    FX("FX"),
    BUSINESS("Business"),
    STARTUPS("Startups"),
    CASH("Cash")
}

enum class TradeType { BUY, SELL, SHORT }

enum class RiskFlag(val label: String) {
    GREEN("Green"),
    YELLOW("Yellow"),
    ORANGE("Orange"),
    RED("Red")
}

data class PositionRiskAssessment(
    val holdingId: String,
    val holdingName: String,
    val flag: RiskFlag,
    val reason: String
)

data class ResearchRecommendation(
    val instrument: MarketInstrument,
    val tradeType: TradeType,
    val suggestedUnits: Long,
    val confidencePct: Int,
    val headerTag: String,
    val rationale: String,
    val riskNote: String,
    val theoryTitle: String = "Analyst Forecast",
    val detailedExplanation: String = ""
)

data class PendingOrder(
    val id: String,
    val instrument: MarketInstrument,
    val type: TradeType,
    val units: Long,
    val estimatedPriceUsd: Double,
    val remainingWeeks: Int = 1
)

data class ExecutedOrderSummary(
    val type: TradeType,
    val label: String,
    val amountUsd: Double
)

data class CareerJobEntry(
    val id: String = "",
    val offerId: String = "",
    val officeName: String,
    val city: String,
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
    val boardMeetingsSurvived: Int = 0,
    val assetClassesTraded: List<String>
)

data class IncomeLineItem(
    val label: String,
    val amountUsd: Double
)

data class ObjectiveStatusItem(
    val title: String,
    val isMet: Boolean,
    val hint: String = ""
)

data class GameEndState(
    val isFired: Boolean,
    val reason: String,
    val monthsServed: Int,
    val periodLabel: String,
    val salaryEarnedUsd: Double,
    val bonusEarnedUsd: Double,
    val totalCareerEarningsUsd: Double = salaryEarnedUsd + bonusEarnedUsd,
    val totalTimeServedMonths: Int = monthsServed,
    val jobsCompletedCount: Int = 1,
    val stars: Int = 0,
    val neverFired: Boolean = !isFired
) {
    val totalPersonalEarningsUsd: Double get() = salaryEarnedUsd + bonusEarnedUsd
}

enum class BoardVerdict { HAPPY, NEUTRAL, WARNING, FIRED }

data class BoardMeetingObjectiveItem(
    val title: String,
    val isNew: Boolean
)

data class StarEarnedModalState(
    val starsEarnedTotal: Int,
    val officeName: String,
    val yearsCompleted: Int
)

data class BoardMeetingState(
    val dateLabel: String,
    val chairName: String,
    val verdict: BoardVerdict,
    val message: String,
    val boardConfidence: Int,
    val confidenceDeltaSinceLastMeeting: Int,
    val lastMeetingMonthLabel: String,
    val nextDueDateLabel: String,
    val nextObjectives: List<BoardMeetingObjectiveItem>,
    val isEmergency: Boolean = false,
    val penaltyNotes: List<String> = emptyList()
)

data class ActiveRandomEvent(
    val template: RandomEventTemplate,
    val remainingWeeks: Int
)

data class RandomEventModalState(
    val template: RandomEventTemplate,
    val cashBeforeUsd: Double,
    val cashAfterUsd: Double
)

data class WeekSummary(
    val weekNumber: Int,
    val dateLabel: String,
    val executedOrders: List<ExecutedOrderSummary>,
    val incomeLines: List<IncomeLineItem>,
    val totalIncomeUsd: Double,
    val fundValueUsd: Double,
    val cashUsd: Double,
    val boardConfidence: Int,
    val confidenceDelta: Int,
    val confidenceReasons: List<String>,
    val objectiveStatuses: List<ObjectiveStatusItem>,
    val boardAlertTitle: String? = null,
    val boardAlertDetails: List<String> = emptyList(),
    val portfolioRiskFlag: RiskFlag = RiskFlag.GREEN,
    val riskyWeightPct: Double = 0.0,
    val consecutiveRedRiskWeeks: Int = 0
)

data class TradeRecord(
    val instrumentId: String,
    val type: TradeType,
    val weekIndex: Int,
    val dateLabel: String,
    val units: Long,
    val priceUsd: Double,
    val realizedPnlUsd: Double = 0.0
)

data class HoldingItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val country: String,
    val assetClass: AssetClassType,
    val units: Long,
    val avgCostUsd: Double,
    val currentPriceUsd: Double,
    val realizedPnlUsd: Double,
    val sparkline: List<Float>,
    val isShort: Boolean = false
) {
    val openPnlUsd: Double
        get() = if (isShort) (avgCostUsd - currentPriceUsd) * units else (currentPriceUsd - avgCostUsd) * units
    val currentValueUsd: Double
        get() = if (isShort) ((avgCostUsd * units) + openPnlUsd).coerceAtLeast(0.0) else units * currentPriceUsd
    val totalPnlUsd: Double get() = openPnlUsd + realizedPnlUsd
    val openPnlPct: Double
        get() = if (avgCostUsd > 0.0 && units > 0) (openPnlUsd / (avgCostUsd * units)) * 100.0 else 0.0
}

class GameViewModel(
    private val marketRepository: MarketDataRepository,
    private val objectiveRepository: ObjectiveRepository? = null,
    private val gameSaveDao: GameSaveDao? = null,
    private val jobOfferDao: JobOfferDao? = null,
    private val firebaseUserSync: FirebaseUserSync? = null,
    private val userProfileDao: UserProfileDao? = null,
    private val reviewPromptManager: ReviewPromptManager? = null,
    private val resumeDao: ResumeDao? = null
) : ViewModel() {

    var showReviewModal by mutableStateOf(false)
        private set

    var activeOffer by mutableStateOf<JobOfferEntity?>(null)
        private set

    var objectives by mutableStateOf<List<ObjectiveEntity>>(emptyList())
        private set

    var currentWeekIndex by mutableIntStateOf(0)
        private set

    var boardConfidence by mutableIntStateOf(60)
        private set

    var cashUsd by mutableStateOf(0.0)
        private set

    var startCapitalUsd by mutableStateOf(0.0)
        private set

    var holdings by mutableStateOf<List<HoldingItem>>(emptyList())
        private set

    var trades by mutableStateOf<List<TradeRecord>>(emptyList())
        private set

    var pendingOrders by mutableStateOf<List<PendingOrder>>(emptyList())
        private set

    var latestWeekSummary by mutableStateOf<WeekSummary?>(null)
        private set

    var salaryEarnedUsd by mutableStateOf(0.0)
        private set

    var bonusEarnedUsd by mutableStateOf(0.0)
        private set

    var currentCalendarYear by mutableIntStateOf(2020)
        private set

    var yearStartFundValueUsd by mutableStateOf(0.0)
        private set

    var gameEndState by mutableStateOf<GameEndState?>(null)
        private set

    var boardMeetingState by mutableStateOf<BoardMeetingState?>(null)
        private set

    var activeRandomEvents by mutableStateOf<List<ActiveRandomEvent>>(emptyList())
        private set

    var pendingRandomEventModal by mutableStateOf<RandomEventModalState?>(null)
        private set

    var starEarnedModal by mutableStateOf<StarEarnedModalState?>(null)
        private set

    var activeUserId by mutableStateOf<String?>(null)
        private set

    var activePlayerName by mutableStateOf("Player")
        private set

    var careerBaseEarningsUsd by mutableStateOf(0.0)
        private set

    var playerStars by mutableIntStateOf(0)
        private set

    var savedGamePreview by mutableStateOf<GameSaveEntity?>(null)
        private set

    var globalLeaderboard by mutableStateOf<List<LeaderboardEntry>>(emptyList())
        private set

    var researchLevel by mutableIntStateOf(1)
        private set

    var consecutiveRedRiskWeeks by mutableIntStateOf(0)
        private set

    var researchRecommendations by mutableStateOf<List<ResearchRecommendation>>(emptyList())
        private set

    var positionRisks by mutableStateOf<List<PositionRiskAssessment>>(emptyList())
        private set

    var researchMessage by mutableStateOf<String?>(null)
        private set

    private var peakFundValue6mUsd by mutableStateOf(0.0)
    private var maxDrawdown6mPct by mutableStateOf(0.0)
    private var hadRiskBreachThisMonth = false
    private var wasInDrawdownBreach = false
    private var wasInEmergencyLoss = false
    private var lastMeetingConfidence = 60
    private var lastMeetingMonthLabel = "January"
    private var lastRandomEventWeekIndex = -4
    private var starsAwardedInCurrentJob = 0
    private var jobStartWeekIndex = 0
    private var boardMeetingsSurvivedInCurrentJob = 0
    private var cumulativeObjectivesMetInJob = 0
    private var cumulativeObjectivesTotalInJob = 0
    var careerWeekIndex by mutableIntStateOf(0)
        private set
    var careerHistory by mutableStateOf<List<CareerJobEntry>>(emptyList())
        private set

    fun totalBoardMeetingsSurvived(): Int = careerHistory.sumOf { it.boardMeetingsSurvived }

    fun careerDateLabel(): String = startDate.plusWeeks(careerWeekIndex.toLong()).format(fullDateFormatter)
    fun careerMonthYearLabel(): String = startDate.plusWeeks(careerWeekIndex.toLong()).format(monthFormatter)
    fun careerFullMonthYearLabel(): String = startDate.plusWeeks(careerWeekIndex.toLong())
        .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
    private var cachedAllObjectives: List<ObjectiveEntity> = emptyList()
    private val assetEntropyMultipliers = mutableMapOf<String, Double>()
    private var lastTradeEntropyPct: Double = 0.0

    var instruments by mutableStateOf<List<MarketInstrument>>(emptyList())
        private set

    var isMarketReady by mutableStateOf(false)
        private set

    private val startDate = LocalDate.of(2020, 1, 1)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    init {
        viewModelScope.launch {
            marketRepository.loadIfNeeded()
            instruments = marketRepository.getInstruments()
                .filter { it.assetClass != AssetClassType.CASH }
            isMarketReady = true
        }
    }

    fun startCareer(offer: JobOfferEntity, initialObjectives: List<ObjectiveEntity>) {
        activeOffer = offer
        objectives = initialObjectives
        currentWeekIndex = careerWeekIndex
        jobStartWeekIndex = careerWeekIndex
        val startD = startDate.plusWeeks(currentWeekIndex.toLong())
        boardConfidence = 60
        startCapitalUsd = offer.fundSizeUsd.toDouble()
        cashUsd = offer.fundSizeUsd.toDouble()
        yearStartFundValueUsd = offer.fundSizeUsd.toDouble()
        currentCalendarYear = startD.year
        salaryEarnedUsd = 0.0
        bonusEarnedUsd = 0.0
        peakFundValue6mUsd = offer.fundSizeUsd.toDouble()
        maxDrawdown6mPct = 0.0
        hadRiskBreachThisMonth = false
        wasInDrawdownBreach = false
        wasInEmergencyLoss = false
        lastMeetingConfidence = 60
        lastMeetingMonthLabel = startD.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
        lastRandomEventWeekIndex = currentWeekIndex - 4
        starsAwardedInCurrentJob = 0
        boardMeetingsSurvivedInCurrentJob = 0
        cumulativeObjectivesMetInJob = 0
        cumulativeObjectivesTotalInJob = 0
        consecutiveRedRiskWeeks = 0
        assetEntropyMultipliers.clear()
        lastTradeEntropyPct = 0.0
        boardMeetingState = null
        activeRandomEvents = emptyList()
        pendingRandomEventModal = null
        starEarnedModal = null
        holdings = emptyList()
        trades = emptyList()
        pendingOrders = emptyList()
        latestWeekSummary = null
        gameEndState = null
        researchLevel = 1
        researchMessage = null
        refreshRiskAndResearch()
        if (objectiveRepository != null && cachedAllObjectives.isEmpty()) {
            viewModelScope.launch {
                cachedAllObjectives = objectiveRepository.getAllObjectives()
            }
        }
        persistCurrentGame()
    }

    fun totalCareerEarningsUsd(): Double = careerBaseEarningsUsd + salaryEarnedUsd + bonusEarnedUsd

    fun setCurrentUser(userId: String?, playerName: String = "Player") {
        activeUserId = userId
        activePlayerName = playerName
        if (userId != null) {
            loadSavedGameForUser(userId)
        } else {
            savedGamePreview = null
            careerBaseEarningsUsd = 0.0
            playerStars = 0
            careerWeekIndex = 0
            careerHistory = emptyList()
        }
    }

    fun loadSavedGameForUser(userId: String) {
        viewModelScope.launch {
            val profile = userProfileDao?.findById(userId)
            val dbResume = resumeDao?.getForUser(userId) ?: emptyList()
            if (profile != null) {
                careerBaseEarningsUsd = profile.careerEarningsUsd
                playerStars = profile.stars
                careerWeekIndex = profile.careerWeekIndex
                activePlayerName = profile.playerName
            }
            careerHistory = if (dbResume.isNotEmpty()) {
                dbResume.map { it.toCareerJobEntry() }
            } else if (profile != null) {
                parseCareerHistory(profile.careerHistoryJson)
            } else {
                emptyList()
            }
            val save = gameSaveDao?.getForUser(userId)
            savedGamePreview = save
            if (save != null && save.currentWeekIndex > careerWeekIndex) {
                careerWeekIndex = save.currentWeekIndex
            }

            val careerTotal = careerBaseEarningsUsd + (save?.let { it.salaryEarnedUsd + it.bonusEarnedUsd } ?: 0.0)
            firebaseUserSync?.syncGameProgress(
                userId = userId,
                playerName = activePlayerName,
                gameName = save?.gameName ?: "",
                turnsCompleted = save?.currentWeekIndex ?: 0,
                salaryEarnedUsd = save?.salaryEarnedUsd ?: 0.0,
                bonusEarnedUsd = save?.bonusEarnedUsd ?: 0.0,
                careerEarningsUsd = careerTotal,
                stars = playerStars,
                fundValueUsd = save?.fundValueUsd ?: 0.0,
                boardConfidence = save?.boardConfidence ?: 60,
                isActive = save != null
            )
            refreshGlobalLeaderboard()
        }
    }

    fun refreshGlobalLeaderboard() {
        val sync = firebaseUserSync ?: return
        viewModelScope.launch {
            val remote = sync.fetchGlobalLeaderboard(limit = 20)
            val uid = activeUserId
            val localTotal = careerBaseEarningsUsd + (
                savedGamePreview?.let { it.salaryEarnedUsd + it.bonusEarnedUsd }
                    ?: (salaryEarnedUsd + bonusEarnedUsd)
                )
            val merged = if (uid != null && remote.none { it.userId == uid }) {
                (remote + LeaderboardEntry(
                    userId = uid,
                    playerName = activePlayerName,
                    careerEarningsUsd = localTotal,
                    currentGameName = savedGamePreview?.gameName ?: activeOffer?.officeName ?: "",
                    currentTurns = savedGamePreview?.currentWeekIndex ?: currentWeekIndex
                )).sortedByDescending { it.careerEarningsUsd }
            } else {
                remote.map {
                    if (uid != null && it.userId == uid && localTotal > it.careerEarningsUsd) {
                        it.copy(careerEarningsUsd = localTotal)
                    } else {
                        it
                    }
                }.sortedByDescending { it.careerEarningsUsd }
            }
            globalLeaderboard = merged
        }
    }

    fun resignActiveGame() {
        clearSavedGame("Resigned")
    }

    fun clearSavedGame(completionStatus: String = "Resigned") {
        val userId = activeUserId ?: return
        val save = savedGamePreview
        val lastOfferName = activeOffer?.officeName ?: save?.gameName ?: ""
        val turns = if (activeOffer != null) currentWeekIndex else (save?.currentWeekIndex ?: 0)
        val sal = if (activeOffer != null) salaryEarnedUsd else (save?.salaryEarnedUsd ?: 0.0)
        val bon = if (activeOffer != null) bonusEarnedUsd else (save?.bonusEarnedUsd ?: 0.0)
        val valUsd = if (activeOffer != null) totalFundValueUsd() else (save?.fundValueUsd ?: 0.0)
        val conf = if (activeOffer != null) boardConfidence else (save?.boardConfidence ?: 60)

        // Build CareerJobEntry for Resume if a game was active
        val newEntry = if (activeOffer != null) {
            buildCurrentCareerEntry(completionStatus)
        } else if (save != null) {
            val root = runCatching { JSONObject(save.stateJson) }.getOrNull()
            val jStart = root?.optInt("jobStartWeekIndex", 0) ?: 0
            val startCap = root?.optDouble("startCapitalUsd", save.fundValueUsd) ?: save.fundValueUsd
            val weeksInJob = (save.currentWeekIndex - jStart).coerceAtLeast(1)
            val yearsInJob = (weeksInJob / 52.0).coerceAtLeast(1.0 / 52.0)
            val annualRetPct = if (startCap > 0.0) (((save.fundValueUsd - startCap) / startCap) / yearsInJob) * 100.0 else 0.0
            val cityPart = save.gameName.substringBefore(" Family Office").ifBlank { "Global" }
            val metCount = root?.optInt("cumulativeObjectivesMetInJob", 0) ?: 0
            val totCount = root?.optInt("cumulativeObjectivesTotalInJob", 5) ?: 5
            val survived = root?.optInt("boardMeetingsSurvivedInCurrentJob", 0) ?: 0
            CareerJobEntry(
                id = "${userId}_${save.offerId}_$jStart",
                offerId = save.offerId,
                officeName = save.gameName,
                city = cityPart,
                startMonthYear = startDate.plusWeeks(jStart.toLong()).format(monthFormatter),
                endMonthYear = startDate.plusWeeks(save.currentWeekIndex.toLong()).format(monthFormatter),
                durationWeeks = weeksInJob,
                status = completionStatus,
                capitalManagedUsd = startCap,
                finalFundValueUsd = save.fundValueUsd,
                targetReturnPct = 10.0,
                annualReturnPct = annualRetPct,
                worstFall6mPct = root?.optDouble("maxDrawdown6mPct", 0.0) ?: 0.0,
                maxFallLimitPct = 12.0,
                objectivesMet = metCount,
                objectivesTotal = totCount.coerceAtLeast(1),
                boardMeetingsSurvived = survived,
                assetClassesTraded = emptyList()
            )
        } else {
            null
        }
        val updatedHistory = if (newEntry != null) {
            listOf(newEntry) + careerHistory.filterNot { it.id == newEntry.id }
        } else {
            careerHistory
        }
        careerHistory = updatedHistory
        val historyJson = serializeCareerHistory(updatedHistory)

        // Retain personal earnings and career timeline across games
        val retainedTotal = careerBaseEarningsUsd + sal + bon
        val retainedWeek = if (activeOffer != null) currentWeekIndex else (save?.currentWeekIndex ?: careerWeekIndex)
        careerBaseEarningsUsd = retainedTotal
        careerWeekIndex = retainedWeek
        savedGamePreview = null

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            userProfileDao?.updateCareerEarnings(userId, retainedTotal, now)
            userProfileDao?.updateCareerWeekIndex(userId, retainedWeek, now)
            userProfileDao?.updateCareerHistory(userId, historyJson, now)
            if (newEntry != null) {
                resumeDao?.upsert(newEntry.toEntity(userId, jobStartWeekIndex, currentWeekIndex, now))
            }
            gameSaveDao?.deleteForUser(userId)
            firebaseUserSync?.syncGameProgress(
                userId = userId,
                playerName = activePlayerName,
                gameName = lastOfferName,
                turnsCompleted = turns,
                salaryEarnedUsd = sal,
                bonusEarnedUsd = bon,
                careerEarningsUsd = retainedTotal,
                stars = playerStars,
                fundValueUsd = valUsd,
                boardConfidence = conf,
                isActive = false
            )
            refreshGlobalLeaderboard()
        }
    }

    private fun persistCurrentGame() {
        val userId = activeUserId ?: return
        val offer = activeOffer ?: return
        val dao = gameSaveDao ?: return
        val root = JSONObject().apply {
            put("offerId", offer.id)
            put("objectiveIds", JSONArray(objectives.map { it.id }))
            put("currentWeekIndex", currentWeekIndex)
            put("boardConfidence", boardConfidence)
            put("startCapitalUsd", startCapitalUsd)
            put("cashUsd", cashUsd)
            put("yearStartFundValueUsd", yearStartFundValueUsd)
            put("currentCalendarYear", currentCalendarYear)
            put("salaryEarnedUsd", salaryEarnedUsd)
            put("bonusEarnedUsd", bonusEarnedUsd)
            put("peakFundValue6mUsd", peakFundValue6mUsd)
            put("maxDrawdown6mPct", maxDrawdown6mPct)
            put("hadRiskBreachThisMonth", hadRiskBreachThisMonth)
            put("wasInDrawdownBreach", wasInDrawdownBreach)
            put("wasInEmergencyLoss", wasInEmergencyLoss)
            put("lastMeetingConfidence", lastMeetingConfidence)
            put("lastMeetingMonthLabel", lastMeetingMonthLabel)
            put("lastRandomEventWeekIndex", lastRandomEventWeekIndex)
            put("starsAwardedInCurrentJob", starsAwardedInCurrentJob)
            put("jobStartWeekIndex", jobStartWeekIndex)
            put("boardMeetingsSurvivedInCurrentJob", boardMeetingsSurvivedInCurrentJob)
            put("cumulativeObjectivesMetInJob", cumulativeObjectivesMetInJob)
            put("cumulativeObjectivesTotalInJob", cumulativeObjectivesTotalInJob)
            put("consecutiveRedRiskWeeks", consecutiveRedRiskWeeks)
            put("researchLevel", researchLevel)
            put("holdings", JSONArray().apply {
                holdings.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("units", h.units)
                        put("avgCostUsd", h.avgCostUsd)
                        put("isShort", h.isShort)
                        put("realizedPnlUsd", h.realizedPnlUsd)
                    })
                }
            })
            put("pendingOrders", JSONArray().apply {
                pendingOrders.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("instrumentId", o.instrument.id)
                        put("type", o.type.name)
                        put("units", o.units)
                        put("estimatedPriceUsd", o.estimatedPriceUsd)
                        put("remainingWeeks", o.remainingWeeks)
                    })
                }
            })
            put("trades", JSONArray().apply {
                trades.forEach { t ->
                    put(JSONObject().apply {
                        put("instrumentId", t.instrumentId)
                        put("type", t.type.name)
                        put("weekIndex", t.weekIndex)
                        put("dateLabel", t.dateLabel)
                        put("units", t.units)
                        put("priceUsd", t.priceUsd)
                        put("realizedPnlUsd", t.realizedPnlUsd)
                    })
                }
            })
            put("activeRandomEvents", JSONArray().apply {
                activeRandomEvents.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.template.id)
                        put("remainingWeeks", e.remainingWeeks)
                    })
                }
            })
            put("entropyMultipliers", JSONObject().apply {
                assetEntropyMultipliers.forEach { (id, mult) -> put(id, mult) }
            })
        }
        val fundVal = totalFundValueUsd()
        val save = GameSaveEntity(
            userId = userId,
            offerId = offer.id,
            gameName = offer.officeName,
            currentWeekIndex = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            boardConfidence = boardConfidence,
            fundValueUsd = fundVal,
            salaryEarnedUsd = salaryEarnedUsd,
            bonusEarnedUsd = bonusEarnedUsd,
            stateJson = root.toString(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        savedGamePreview = save
        val careerTotal = careerBaseEarningsUsd + salaryEarnedUsd + bonusEarnedUsd
        viewModelScope.launch {
            dao.upsert(save)
            userProfileDao?.updateCareerEarnings(userId, careerTotal, System.currentTimeMillis())
            firebaseUserSync?.syncGameProgress(
                userId = userId,
                playerName = activePlayerName,
                gameName = offer.officeName,
                turnsCompleted = currentWeekIndex,
                salaryEarnedUsd = salaryEarnedUsd,
                bonusEarnedUsd = bonusEarnedUsd,
                careerEarningsUsd = careerTotal,
                stars = playerStars,
                fundValueUsd = fundVal,
                boardConfidence = boardConfidence,
                isActive = true
            )
        }
    }

    fun resumeSavedGame(onReady: () -> Unit) {
        val save = savedGamePreview ?: return
        val oDao = jobOfferDao ?: return
        val objRepo = objectiveRepository ?: return
        viewModelScope.launch {
            marketRepository.loadIfNeeded()
            if (instruments.isEmpty()) {
                instruments = marketRepository.getInstruments()
                    .filter { it.assetClass != AssetClassType.CASH }
                isMarketReady = true
            }
            val offer = oDao.getAll().firstOrNull { it.id == save.offerId } ?: return@launch
            val allObjs = objRepo.getAllObjectives()
            cachedAllObjectives = allObjs
            val objMap = allObjs.associateBy { it.id }

            val root = JSONObject(save.stateJson)
            val objArr = root.optJSONArray("objectiveIds") ?: JSONArray()
            val restoredObjs = (0 until objArr.length()).mapNotNull { objMap[objArr.getString(it)] }

            activeOffer = offer
            objectives = restoredObjs
            currentWeekIndex = root.optInt("currentWeekIndex", 0)
            boardConfidence = root.optInt("boardConfidence", 60)
            startCapitalUsd = root.optDouble("startCapitalUsd", offer.fundSizeUsd.toDouble())
            cashUsd = root.optDouble("cashUsd", offer.fundSizeUsd.toDouble())
            yearStartFundValueUsd = root.optDouble("yearStartFundValueUsd", offer.fundSizeUsd.toDouble())
            currentCalendarYear = root.optInt("currentCalendarYear", 2020)
            salaryEarnedUsd = root.optDouble("salaryEarnedUsd", 0.0)
            bonusEarnedUsd = root.optDouble("bonusEarnedUsd", 0.0)
            peakFundValue6mUsd = root.optDouble("peakFundValue6mUsd", offer.fundSizeUsd.toDouble())
            maxDrawdown6mPct = root.optDouble("maxDrawdown6mPct", 0.0)
            hadRiskBreachThisMonth = root.optBoolean("hadRiskBreachThisMonth", false)
            wasInDrawdownBreach = root.optBoolean("wasInDrawdownBreach", false)
            wasInEmergencyLoss = root.optBoolean("wasInEmergencyLoss", false)
            lastMeetingConfidence = root.optInt("lastMeetingConfidence", 60)
            lastMeetingMonthLabel = root.optString("lastMeetingMonthLabel", "January")
            lastRandomEventWeekIndex = root.optInt("lastRandomEventWeekIndex", -4)
            jobStartWeekIndex = root.optInt("jobStartWeekIndex", 0)
            boardMeetingsSurvivedInCurrentJob = root.optInt("boardMeetingsSurvivedInCurrentJob", 0)
            cumulativeObjectivesMetInJob = root.optInt("cumulativeObjectivesMetInJob", 0)
            cumulativeObjectivesTotalInJob = root.optInt("cumulativeObjectivesTotalInJob", 0)
            starsAwardedInCurrentJob = root.optInt("starsAwardedInCurrentJob", (currentWeekIndex - jobStartWeekIndex).coerceAtLeast(0) / 104)
            consecutiveRedRiskWeeks = root.optInt("consecutiveRedRiskWeeks", 0)
            researchLevel = root.optInt("researchLevel", 1)

            val hArr = root.optJSONArray("holdings") ?: JSONArray()
            holdings = (0 until hArr.length()).mapNotNull { i ->
                val o = hArr.getJSONObject(i)
                val id = o.getString("id")
                val inst = marketRepository.getInstrument(id) ?: return@mapNotNull null
                val units = o.getLong("units")
                val avg = o.getDouble("avgCostUsd")
                val isShort = o.optBoolean("isShort", false)
                val real = o.optDouble("realizedPnlUsd", 0.0)
                val nowPrice = currentPriceFor(id)
                val valUsd = if (isShort) {
                    (avg * units + (avg - nowPrice) * units).coerceAtLeast(0.0)
                } else {
                    units * nowPrice
                }
                HoldingItem(
                    id = id,
                    name = inst.name,
                    subtitle = inst.country,
                    country = inst.country,
                    assetClass = inst.assetClass,
                    units = units,
                    avgCostUsd = avg,
                    currentPriceUsd = nowPrice,
                    realizedPnlUsd = real,
                    sparkline = emptyList(),
                    isShort = isShort
                )
            }

            val pArr = root.optJSONArray("pendingOrders") ?: JSONArray()
            pendingOrders = (0 until pArr.length()).mapNotNull { i ->
                val o = pArr.getJSONObject(i)
                val inst = marketRepository.getInstrument(o.getString("instrumentId")) ?: return@mapNotNull null
                PendingOrder(
                    id = o.getString("id"),
                    instrument = inst,
                    type = TradeType.valueOf(o.getString("type")),
                    units = o.getLong("units"),
                    estimatedPriceUsd = o.getDouble("estimatedPriceUsd"),
                    remainingWeeks = o.optInt("remainingWeeks", 1)
                )
            }

            val tArr = root.optJSONArray("trades") ?: JSONArray()
            trades = (0 until tArr.length()).map { i ->
                val o = tArr.getJSONObject(i)
                TradeRecord(
                    instrumentId = o.getString("instrumentId"),
                    type = TradeType.valueOf(o.getString("type")),
                    weekIndex = o.getInt("weekIndex"),
                    dateLabel = o.getString("dateLabel"),
                    units = o.getLong("units"),
                    priceUsd = o.getDouble("priceUsd"),
                    realizedPnlUsd = o.optDouble("realizedPnlUsd", 0.0)
                )
            }

            val eArr = root.optJSONArray("activeRandomEvents") ?: JSONArray()
            val tmplMap = RandomEventCatalog.all.associateBy { it.id }
            activeRandomEvents = (0 until eArr.length()).mapNotNull { i ->
                val o = eArr.getJSONObject(i)
                val tmpl = tmplMap[o.getString("id")] ?: return@mapNotNull null
                ActiveRandomEvent(tmpl, o.getInt("remainingWeeks"))
            }

            assetEntropyMultipliers.clear()
            val entObj = root.optJSONObject("entropyMultipliers")
            if (entObj != null) {
                entObj.keys().forEach { key ->
                    assetEntropyMultipliers[key] = entObj.getDouble(key)
                }
            }

            latestWeekSummary = null
            gameEndState = null
            boardMeetingState = null
            pendingRandomEventModal = null
            researchMessage = null
            refreshHoldingsMarkToMarket()
            refreshRiskAndResearch()
            onReady()
        }
    }

    fun researchUpgradeCostUsd(): Double = totalFundValueUsd() * 0.001

    fun upgradeResearch(): String? {
        if (researchLevel >= 5) return "Research team is already at max Level 5."
        val cost = researchUpgradeCostUsd()
        if (cost > availableMarginCashUsd()) return "Insufficient cash for upgrade (${formatCurrency(cost)} needed)."
        cashUsd -= cost
        researchLevel += 1
        researchMessage = "Upgraded Research Team to Level $researchLevel (${formatCurrency(cost)})."
        refreshRiskAndResearch()
        persistCurrentGame()
        return null
    }

    fun clearResearchMessage() {
        researchMessage = null
    }

    fun currentDrawdown6mPct(): Double = maxDrawdown6mPct

    fun largestHoldingWeightPct(): Double {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        return holdings.maxOfOrNull { (it.currentValueUsd / total) * 100.0 } ?: 0.0
    }

    fun safeAssetsWeightPct(): Double {
        val alloc = allocationByClass()
        return (alloc[AssetClassType.CASH] ?: 0.0) + (alloc[AssetClassType.BONDS] ?: 0.0)
    }

    fun cryptoWeightPct(): Double {
        val alloc = allocationByClass()
        return alloc[AssetClassType.CRYPTO] ?: 0.0
    }

    fun lookaheadWeeksForLevel(level: Int = researchLevel): Int = when (level) {
        1 -> 1
        2 -> 3
        3 -> 5
        4 -> 10
        else -> 15
    }

    fun riskFlagFor(holdingId: String): RiskFlag {
        return positionRisks.firstOrNull { it.holdingId == holdingId }?.flag ?: RiskFlag.GREEN
    }

    fun riskyAssetsWeightPct(): Double {
        val total = totalFundValueUsd()
        if (total <= 0.0) return 0.0
        val riskyUsd = holdings
            .filter { it.assetClass != AssetClassType.BONDS && it.assetClass != AssetClassType.CASH }
            .sumOf { it.currentValueUsd }
        return (riskyUsd / total) * 100.0
    }

    fun overallPortfolioRiskFlag(): RiskFlag {
        val riskyPct = riskyAssetsWeightPct()
        return when {
            riskyPct >= 70.0 -> RiskFlag.RED
            riskyPct >= 50.0 -> RiskFlag.ORANGE
            riskyPct >= 30.0 -> RiskFlag.YELLOW
            else -> RiskFlag.GREEN
        }
    }

    private fun refreshRiskAndResearch() {
        positionRisks = assessPositionRisks()
        researchRecommendations = generateResearchRecommendations()
    }

    private fun assessPositionRisks(): List<PositionRiskAssessment> {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val offer = activeOffer
        val singleCap = (offer?.maxSingleHoldingPct ?: 15.0)
        val cryptoCap = (offer?.maxCryptoPct ?: 2.0)
        val lookaheadWeeks = lookaheadWeeksForLevel(researchLevel)

        return holdings.map { h ->
            val weightPct = (h.currentValueUsd / total) * 100.0
            val pnlPct = h.openPnlPct
            val isCrypto = h.assetClass == AssetClassType.CRYPTO
            val (worstFuturePct, worstWeek) = marketRepository.getFutureMaxDrawdownPct(
                instrumentId = h.id,
                fromWeekIndex = currentWeekIndex,
                lookaheadWeeks = lookaheadWeeks,
                isShort = h.isShort
            )
            // Level 4+ factors in the asset's entropy multiplier when projecting downside
            val entropyMult = assetEntropyMultipliers[h.id] ?: 1.0
            val entropyPenaltyPct = if (researchLevel >= 4) {
                val adverseBias = if (h.isShort) (1.0 - entropyMult) * 100.0 else (entropyMult - 1.0) * 100.0
                adverseBias.coerceAtMost(0.0)
            } else {
                0.0
            }
            val projectedDropPct = worstFuturePct + entropyPenaltyPct
            val entropyNote = if (researchLevel >= 4 && entropyPenaltyPct < -0.1) " (incl. entropy)" else ""

            val (flag, reason) = when {
                weightPct > singleCap ->
                    RiskFlag.RED to String.format(Locale.US, "Over single-holding cap (%.1f%% > %.0f%%)", weightPct, singleCap)
                isCrypto && weightPct > cryptoCap ->
                    RiskFlag.RED to String.format(Locale.US, "Over crypto cap (%.1f%% > %.0f%%)", weightPct, cryptoCap)
                projectedDropPct <= -10.0 ->
                    RiskFlag.RED to String.format(Locale.US, "Projected %.1f%% fall in %dw%s — exit recommended", projectedDropPct, worstWeek, entropyNote)
                researchLevel >= 4 && projectedDropPct <= -5.0 ->
                    RiskFlag.RED to String.format(Locale.US, "Lv %d Alert: %.1f%% fall within %dw%s", researchLevel, projectedDropPct, worstWeek, entropyNote)
                projectedDropPct <= -5.0 ->
                    RiskFlag.ORANGE to String.format(Locale.US, "Projected %.1f%% fall within %dw — consider exit", projectedDropPct, worstWeek)
                pnlPct <= -20.0 ->
                    RiskFlag.RED to String.format(Locale.US, "Deep loss (%.1f%%) — board exit risk", pnlPct)
                pnlPct <= -10.0 ->
                    RiskFlag.ORANGE to String.format(Locale.US, "Drawdown %.1f%% — monitor closely", pnlPct)
                weightPct >= singleCap * 0.85 ->
                    RiskFlag.ORANGE to String.format(Locale.US, "Near concentration cap (%.1f%% / %.0f%%)", weightPct, singleCap)
                pnlPct <= -5.0 || h.isShort ->
                    RiskFlag.YELLOW to if (h.isShort) "Active short position — margin tracked" else String.format(Locale.US, "Mild dip (%.1f%%)", pnlPct)
                else ->
                    RiskFlag.GREEN to String.format(Locale.US, "Healthy (%.1f%% weight, %+.1f%%)", weightPct, pnlPct)
            }
            PositionRiskAssessment(
                holdingId = h.id,
                holdingName = h.name,
                flag = flag,
                reason = reason
            )
        }
    }

    private fun generateResearchRecommendations(): List<ResearchRecommendation> {
        if (instruments.isEmpty()) return emptyList()
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val capUsd = total * ((activeOffer?.maxSingleHoldingPct ?: 15.0) / 100.0) * 0.85
        val recs = mutableListOf<ResearchRecommendation>()

        // AI lookahead: Level 1->1w, 2->3w, 3->5w, 4->10w, 5->15w
        val lookaheadWeeks = lookaheadWeeksForLevel(researchLevel)
        val baseConfidence = when (researchLevel) {
            1 -> 55
            2 -> 64
            3 -> 73
            4 -> 84
            else -> 92
        }

        // 1. Existing holdings: Book Profit or Exit / Cover Short signals
        holdings.forEach { h ->
            if (recs.size >= 3) return@forEach
            val inst = instruments.firstOrNull { it.id == h.id } ?: return@forEach
            val futureRet = marketRepository.getFutureReturnPct(h.id, currentWeekIndex, lookaheadWeeks)
            val (worstDrop, worstWeek) = marketRepository.getFutureMaxDrawdownPct(
                instrumentId = h.id,
                fromWeekIndex = currentWeekIndex,
                lookaheadWeeks = lookaheadWeeks,
                isShort = h.isShort
            )
            val entropyMult = assetEntropyMultipliers[h.id] ?: 1.0
            val entropyAdj = if (researchLevel >= 4) {
                (if (h.isShort) (1.0 - entropyMult) else (entropyMult - 1.0)) * 100.0
            } else {
                0.0
            }
            val effectiveWorst = worstDrop + entropyAdj.coerceAtMost(0.0)

            val shouldExitForDrop = effectiveWorst <= -5.0 || (!h.isShort && futureRet <= -2.5) || (h.isShort && futureRet >= 2.5)
            val shouldBookProfit = h.openPnlPct >= 8.0 && ((!h.isShort && futureRet < 1.5) || (h.isShort && futureRet > -1.5))

            if (shouldExitForDrop) {
                val actionTitle = if (h.isShort) "Cover Short" else "Exit Alert"
                val reason = if (h.isShort) {
                    String.format(Locale.US, "Price projected to rebound (%+.1f%% over %dw). Close short to protect gains.", futureRet, lookaheadWeeks)
                } else {
                    String.format(Locale.US, "Projected %.1f%% drop in %dw — exit %s before drawdown.", effectiveWorst, worstWeek, inst.name)
                }
                val theory = if (h.isShort) {
                    "Short-Cover Forecast: Analyst models indicate buying pressure building over the next ${lookaheadWeeks} weeks, threatening your short margin. Closing now locks in protection before an upward reversal."
                } else {
                    String.format(
                        Locale.US,
                        "Downside Protection Forecast: Our %dw forecast signals a %.1f%% drawdown risk on %s (current P&L %+.1f%%). Exiting ahead of the projected dip preserves fund value and board confidence.",
                        lookaheadWeeks,
                        effectiveWorst,
                        inst.name,
                        h.openPnlPct
                    )
                }
                recs.add(
                    ResearchRecommendation(
                        instrument = inst,
                        tradeType = TradeType.SELL,
                        suggestedUnits = h.units,
                        confidencePct = (baseConfidence + 6).coerceAtMost(96),
                        headerTag = "Level $researchLevel • $actionTitle",
                        rationale = reason,
                        riskNote = String.format(Locale.US, "Current P&L: %+.1f%% • Exit protects capital.", h.openPnlPct),
                        theoryTitle = if (h.isShort) "Rebound Risk Forecast" else "Drawdown Exit Forecast",
                        detailedExplanation = theory
                    )
                )
            } else if (shouldBookProfit) {
                val actionTitle = if (h.isShort) "Book Short Profit" else "Book Profit"
                val theory = String.format(
                    Locale.US,
                    "Profit-Lock Forecast: %s is up %+.1f%% and our %dw momentum model shows upside slowing. Trimming or exiting now locks in realized gains and frees liquidity for higher-conviction forecasts.",
                    inst.name,
                    h.openPnlPct,
                    lookaheadWeeks
                )
                recs.add(
                    ResearchRecommendation(
                        instrument = inst,
                        tradeType = TradeType.SELL,
                        suggestedUnits = if (inst.assetClass == AssetClassType.PROPERTY) 1L else (h.units / 2L).coerceAtLeast(1L),
                        confidencePct = (baseConfidence + 4).coerceAtMost(95),
                        headerTag = "Level $researchLevel • $actionTitle",
                        rationale = String.format(Locale.US, "Up %+.1f%% and momentum slowing over %dw — lock in profit on %s.", h.openPnlPct, lookaheadWeeks, inst.name),
                        riskNote = "Risk: Realizes gains and frees cash for new opportunities.",
                        theoryTitle = "Momentum Peak & Profit-Lock Forecast",
                        detailedExplanation = theory
                    )
                )
            }
        }

        // 2. Multi-asset-class Buy & Short opportunities (diversified across asset classes)
        val nonShortableClasses = setOf(AssetClassType.PROPERTY, AssetClassType.BUSINESS, AssetClassType.STARTUPS)
        val targetClasses = listOf(
            AssetClassType.SHARES,
            AssetClassType.COMMODITIES,
            AssetClassType.BONDS,
            AssetClassType.CRYPTO,
            AssetClassType.FX,
            AssetClassType.BUSINESS,
            AssetClassType.PROPERTY
        )

        val candidatesPerClass = targetClasses.mapNotNull { cls ->
            val classInsts = instruments.filter { it.assetClass == cls && holdingFor(it.id) == null }
            if (classInsts.isEmpty()) return@mapNotNull null
            val scored = classInsts.map { inst ->
                val ret = marketRepository.getFutureReturnPct(inst.id, currentWeekIndex, lookaheadWeeks)
                val canShort = cls !in nonShortableClasses
                val score = if (canShort) kotlin.math.abs(ret) else ret
                Triple(inst, ret, score)
            }.sortedByDescending { it.third }
            scored.firstOrNull()
        }.sortedByDescending { it.third }

        candidatesPerClass.forEach { (inst, futureRet, _) ->
            if (recs.size >= 7) return@forEach
            val price = currentPriceFor(inst.id).coerceAtLeast(1.0)
            val canShort = inst.assetClass !in nonShortableClasses
            val shortThreshold = if (researchLevel == 1) -2.0 else -1.5
            val tradeType = if (canShort && futureRet <= shortThreshold) TradeType.SHORT else TradeType.BUY
            if (tradeType == TradeType.BUY && futureRet < -1.0 && canShort) return@forEach

            val units = if (inst.assetClass == AssetClassType.PROPERTY) {
                1L
            } else {
                (capUsd * 0.45 / price).toLong().coerceAtLeast(1L)
            }
            val headerTag = "Level $researchLevel • ${lookaheadWeeks}W • ${inst.assetClass.label}"
            val rationale = if (tradeType == TradeType.SHORT) {
                String.format(Locale.US, "Short opportunity: projected %.1f%% downside over %dw.", futureRet, lookaheadWeeks)
            } else {
                String.format(Locale.US, "Buy opportunity: projected %+.1f%% upside over %dw.", futureRet, lookaheadWeeks)
            }
            val (theoryTitle, detailedExplanation) = buildForecastTheory(
                inst = inst,
                tradeType = tradeType,
                futureRetPct = futureRet,
                lookaheadWeeks = lookaheadWeeks
            )
            recs.add(
                ResearchRecommendation(
                    instrument = inst,
                    tradeType = tradeType,
                    suggestedUnits = units,
                    confidencePct = baseConfidence,
                    headerTag = headerTag,
                    rationale = rationale,
                    riskNote = String.format(Locale.US, "Risk: Sized within %.0f%% single-holding limit.", activeOffer?.maxSingleHoldingPct ?: 15.0),
                    theoryTitle = theoryTitle,
                    detailedExplanation = detailedExplanation
                )
            )
        }
        return recs
    }

    private fun buildForecastTheory(
        inst: MarketInstrument,
        tradeType: TradeType,
        futureRetPct: Double,
        lookaheadWeeks: Int
    ): Pair<String, String> {
        val region = inst.country.lowercase().replaceFirstChar { it.uppercase() }
        if (tradeType == TradeType.SHORT) {
            val title = "Bearish Contrarian Forecast (${lookaheadWeeks}W)"
            val body = when (inst.assetClass) {
                AssetClassType.SHARES -> String.format(
                    Locale.US,
                    "Valuation Stretch Thesis: Our %dw analyst forecast projects a %.1f%% pullback in %s (%s) as earnings expectations cool and sector multiples mean-revert. Shorting captures downside while hedging long equity exposure.",
                    lookaheadWeeks, futureRetPct, inst.name, region
                )
                AssetClassType.COMMODITIES -> String.format(
                    Locale.US,
                    "Supply-Demand Softening Forecast: Over the next %dw, analysts expect inventory builds and softer industrial demand to pressure %s by %.1f%%. A tactical short profits from the forecasted price retreat.",
                    lookaheadWeeks, inst.name, futureRetPct
                )
                AssetClassType.CRYPTO -> String.format(
                    Locale.US,
                    "Liquidity Pullback Forecast: Digital asset sentiment models project a %.1f%% correction in %s over %dw following speculative overextension. Shorting targets downside momentum within your crypto cap.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
                else -> String.format(
                    Locale.US,
                    "Macro Rate & FX Reversal Forecast: Analysts project a %.1f%% decline in %s over %dw driven by shifting central-bank policy and cross-border capital flows.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
            }
            return title to body
        } else {
            val title = "Bullish Macro & Sector Forecast (${lookaheadWeeks}W)"
            val body = when (inst.assetClass) {
                AssetClassType.SHARES -> String.format(
                    Locale.US,
                    "Earnings & Momentum Forecast: Analysts project %+.1f%% upside for %s (%s) over the next %dw, backed by resilient revenue growth and favorable sector rotation.",
                    futureRetPct, inst.name, region, lookaheadWeeks
                )
                AssetClassType.BONDS -> String.format(
                    Locale.US,
                    "Yield & Duration Forecast: Fixed-income strategists forecast %+.1f%% total return on %s over %dw as rate expectations stabilize, combining sovereign coupon income with price appreciation.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
                AssetClassType.COMMODITIES -> String.format(
                    Locale.US,
                    "Tight Supply Forecast: Commodity desks forecast %+.1f%% upside on %s over %dw on tightening physical supply and steady global restocking demand.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
                AssetClassType.CRYPTO -> String.format(
                    Locale.US,
                    "Risk-On Adoption Forecast: Digital-asset models forecast %+.1f%% upside in %s over %dw as institutional inflows and network activity accelerate.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
                AssetClassType.FX -> String.format(
                    Locale.US,
                    "Currency Carry & Flow Forecast: FX strategists forecast a %+.1f%% move in %s over %dw supported by interest-rate differentials and trade balance trends.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
                AssetClassType.BUSINESS -> String.format(
                    Locale.US,
                    "Cashflow Compounding Forecast: Private-equity analysts forecast %+.1f%% valuation growth in %s (%s) over %dw alongside recurring quarterly operating cashflow distributions.",
                    futureRetPct, inst.name, region, lookaheadWeeks
                )
                AssetClassType.PROPERTY -> String.format(
                    Locale.US,
                    "Real-Asset Yield & Appreciation Forecast: Real-estate analysts forecast %+.1f%% value appreciation in %s (%s) over %dw plus steady monthly rental income.",
                    futureRetPct, inst.name, region, lookaheadWeeks
                )
                else -> String.format(
                    Locale.US,
                    "Growth Forecast: Analysts project %+.1f%% upside for %s over %dw based on sector fundamentals.",
                    futureRetPct, inst.name, lookaheadWeeks
                )
            }
            return title to body
        }
    }

    fun dismissWeekSummary() {
        latestWeekSummary = null
        maybeTriggerReviewModal()
    }

    fun dismissGameEndModal() {
        gameEndState = null
    }

    fun dismissBoardMeeting() {
        val meeting = boardMeetingState
        boardMeetingState = null
        if (meeting != null && !meeting.isEmergency && meeting.verdict != BoardVerdict.FIRED) {
            boardMeetingsSurvivedInCurrentJob += 1
            val objStatuses = evaluateObjectives()
            cumulativeObjectivesMetInJob += objStatuses.count { it.isMet }
            cumulativeObjectivesTotalInJob += objStatuses.size
            upsertCurrentJobToResume("In progress")
            persistCurrentGame()
        }
        maybeTriggerReviewModal()
    }

    fun dismissRandomEventModal() {
        pendingRandomEventModal = null
        maybeTriggerReviewModal()
    }

    fun dismissStarEarnedModal() {
        starEarnedModal = null
        maybeTriggerReviewModal()
    }

    private fun maybeTriggerReviewModal() {
        if (latestWeekSummary != null ||
            boardMeetingState != null ||
            gameEndState != null ||
            starEarnedModal != null ||
            pendingRandomEventModal != null
        ) {
            return
        }
        val mgr = reviewPromptManager ?: return
        if (mgr.shouldShowNow()) {
            mgr.markPromptShown()
            showReviewModal = true
        }
    }

    fun submitReview(rating: Int, comment: String) {
        reviewPromptManager?.markSubmitted()
        showReviewModal = false
        val uid = activeUserId ?: ""
        val name = activePlayerName
        viewModelScope.launch {
            firebaseUserSync?.submitAppReview(
                userId = uid,
                playerName = name,
                rating = rating,
                comment = comment
            )
        }
    }

    fun dismissReviewModal() {
        showReviewModal = false
    }

    fun isTradingSystemDown(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.TECH_FAILURE }

    fun isAssetClassFrozen(cls: AssetClassType): Boolean =
        activeRandomEvents.any {
            it.template.kind == RandomEventKind.TRADING_FREEZE && it.template.frozenAssetClass == cls
        }

    fun advanceOneWeek() {
        if (currentWeekIndex >= 364 || gameEndState != null || boardMeetingState != null || pendingRandomEventModal != null || starEarnedModal != null) return
        val prevWeekTotalUsd = totalFundValueUsd()
        currentWeekIndex += 1
        careerWeekIndex = currentWeekIndex
        reviewPromptManager?.onTurnCompleted()
        val newDate = startDate.plusWeeks(currentWeekIndex.toLong())

        // 1. Execute queued pending orders at the new week's market price (unless systems down / class frozen / multi-week settlement)
        val systemsDown = isTradingSystemDown()
        val toRun = mutableListOf<PendingOrder>()
        val nextPending = mutableListOf<PendingOrder>()
        if (systemsDown) {
            nextPending.addAll(pendingOrders)
        } else {
            pendingOrders.forEach { order ->
                when {
                    isAssetClassFrozen(order.instrument.assetClass) -> nextPending.add(order)
                    order.remainingWeeks > 1 -> nextPending.add(order.copy(remainingWeeks = order.remainingWeeks - 1))
                    else -> toRun.add(order)
                }
            }
        }
        pendingOrders = nextPending
        val executedSummaries = mutableListOf<ExecutedOrderSummary>()
        toRun.forEach { order ->
            val err = when (order.type) {
                TradeType.BUY -> buyAsset(order.instrument, order.units)
                TradeType.SELL -> sellAsset(order.instrument.id, order.units)
                TradeType.SHORT -> shortAsset(order.instrument, order.units)
            }
            if (err == null) {
                val execPrice = currentPriceFor(order.instrument.id)
                val verb = when (order.type) {
                    TradeType.BUY -> "Bought"
                    TradeType.SELL -> "Sold"
                    TradeType.SHORT -> "Shorted"
                }
                val grossAmt = order.units * execPrice
                val exitLoadPct = if (order.type == TradeType.SELL) exitLoadPctFor(order.instrument.assetClass) else 0.0
                val netAmt = grossAmt * (1.0 - exitLoadPct / 100.0)
                val suffix = if (order.type == TradeType.SELL && exitLoadPct > 0.0) {
                    String.format(Locale.US, " (-%.1f%% exit load)", exitLoadPct)
                } else {
                    ""
                }
                executedSummaries.add(
                    ExecutedOrderSummary(
                        type = order.type,
                        label = "$verb ${String.format(Locale.US, "%,d", order.units)} • ${order.instrument.name}$suffix",
                        amountUsd = netAmt
                    )
                )
            }
        }

        // 2. Mark-to-market holdings & update Risk/Research
        refreshHoldingsMarkToMarket()
        refreshRiskAndResearch()

        // 3. Accrue weekly cash T-Bill interest, scheduled asset income & weekly personal salary
        val tbillYieldPct = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0)
        val cashInterestUsd = cashUsd * (tbillYieldPct / 100.0) / 52.0
        cashUsd += cashInterestUsd
        val offer = activeOffer
        if (offer != null) {
            salaryEarnedUsd += offer.salaryAnnualUsd.toDouble() / 52.0
        }

        val incomeLines = mutableListOf<IncomeLineItem>()
        var totalWeeklyIncomeUsd = 0.0
        if (cashInterestUsd >= 1.0) {
            totalWeeklyIncomeUsd += cashInterestUsd
            incomeLines.add(
                IncomeLineItem(
                    label = String.format(Locale.US, "USD T-Bill interest (%.2f%%)", tbillYieldPct),
                    amountUsd = cashInterestUsd
                )
            )
        }

        // Scheduled asset income (long positions only)
        if (currentWeekIndex % 26 == 0) {
            val bondVal = holdings.filter { !it.isShort && it.assetClass == AssetClassType.BONDS }.sumOf { it.currentValueUsd }
            val couponUsd = bondVal * 0.02 // 2.0% semi-annual coupon
            if (couponUsd >= 1.0) {
                cashUsd += couponUsd
                totalWeeklyIncomeUsd += couponUsd
                incomeLines.add(IncomeLineItem("Bond coupons (semi-annual)", couponUsd))
            }
        }
        if (currentWeekIndex % 13 == 0) {
            val sharesVal = holdings.filter { !it.isShort && it.assetClass == AssetClassType.SHARES }.sumOf { it.currentValueUsd }
            val divUsd = sharesVal * 0.005 // 0.5% quarterly dividend
            if (divUsd >= 1.0) {
                cashUsd += divUsd
                totalWeeklyIncomeUsd += divUsd
                incomeLines.add(IncomeLineItem("Share dividends (quarterly)", divUsd))
            }
            val bizVal = holdings.filter { !it.isShort && it.assetClass == AssetClassType.BUSINESS }.sumOf { it.currentValueUsd }
            val bizProfitUsd = bizVal * 0.025 // 2.5% quarterly cashflow profit
            if (bizProfitUsd >= 1.0) {
                cashUsd += bizProfitUsd
                totalWeeklyIncomeUsd += bizProfitUsd
                incomeLines.add(IncomeLineItem("Business cashflow profit (quarterly)", bizProfitUsd))
            }
        }
        if (currentWeekIndex % 4 == 0) {
            val heldProps = holdings.filter { !it.isShort && it.assetClass == AssetClassType.PROPERTY }
            val rentUsd = heldProps.sumOf { h ->
                val inst = marketRepository.getInstrument(h.id)
                if (inst != null && inst.annualRentUsd > 0.0) {
                    (inst.annualRentUsd / 12.0) * h.units
                } else {
                    h.currentValueUsd * 0.004
                }
            }
            if (rentUsd >= 1.0) {
                cashUsd += rentUsd
                totalWeeklyIncomeUsd += rentUsd
                incomeLines.add(IncomeLineItem("Property rent (monthly)", rentUsd))
            }
        }

        // 4. Jan 1 year rollover: settle annual bonus and reset annual target baseline
        val currentTotal = totalFundValueUsd()
        if (newDate.year > currentCalendarYear) {
            val yearTarget = yearStartFundValueUsd * (1.0 + (offer?.targetAnnualReturnPct ?: 10.0) / 100.0)
            if (currentTotal > yearTarget && offer != null) {
                val excessProfit = currentTotal - yearTarget
                bonusEarnedUsd += excessProfit * (offer.bonusRatePct / 100.0)
            }
            currentCalendarYear = newDate.year
            yearStartFundValueUsd = currentTotal
        }

        // 5. Update 6-month drawdown tracking based ONLY on deployed capital value (not cash withdrawals/ransoms)
        if (currentTotal > peakFundValue6mUsd) {
            peakFundValue6mUsd = currentTotal
        }
        val deployedCostBasisUsd = holdings.sumOf { it.avgCostUsd * it.units }
        val deployedValueUsd = holdings.sumOf { it.currentValueUsd }
        val currentDdPct = if (deployedCostBasisUsd > 0.0) {
            (((deployedCostBasisUsd - deployedValueUsd) / deployedCostBasisUsd) * 100.0).coerceAtLeast(0.0)
        } else {
            0.0
        }
        if (currentDdPct > maxDrawdown6mPct) {
            maxDrawdown6mPct = currentDdPct
        }

        val objStatuses = evaluateObjectives()
        val metCount = objStatuses.count { it.isMet }
        val missedCount = objStatuses.size - metCount
        val prevConfidence = boardConfidence

        val confidenceReasons = mutableListOf<String>()
        var weeklyDelta = 0
        val maxFallLimit = offer?.maxFall6mPct ?: 8.0

        // 1. Drawdown check & Recovery bonus
        val inCurrentDrawdownBreach = currentDdPct > maxFallLimit
        if (wasInDrawdownBreach && !inCurrentDrawdownBreach) {
            weeklyDelta += 3
            wasInDrawdownBreach = false
            confidenceReasons.add("+3 Recovered within ${maxFallLimit.toInt()}% drawdown limit")
        } else if (inCurrentDrawdownBreach) {
            wasInDrawdownBreach = true
            weeklyDelta -= 3
            confidenceReasons.add("-3 Drawdown ${String.format(Locale.US, "%.1f", currentDdPct)}% > ${maxFallLimit.toInt()}% limit")
        }

        // 2. Pace vs Annual Target (pro-rated weekly)
        val weeksInYear = ((currentWeekIndex - 1) % 52) + 1
        val targetPct = offer?.targetAnnualReturnPct ?: 10.0
        val pacePct = targetPct * (weeksInYear / 52.0)
        val actualYtdPct = if (yearStartFundValueUsd > 0.0) {
            ((currentTotal - yearStartFundValueUsd) / yearStartFundValueUsd) * 100.0
        } else {
            0.0
        }
        when {
            currentTotal >= currentYearTargetValueUsd() -> {
                weeklyDelta += 2
                confidenceReasons.add("+2 Annual return target met")
            }
            actualYtdPct >= pacePct -> {
                weeklyDelta += 1
                confidenceReasons.add("+1 Ahead of target pace")
            }
            actualYtdPct < pacePct - 3.0 -> {
                weeklyDelta -= 1
                confidenceReasons.add("-1 Behind target pace (>3%)")
            }
        }

        // 3. Big Weekly Move Reactions
        val weeklyReturnPct = if (prevWeekTotalUsd > 0.0) {
            ((currentTotal - prevWeekTotalUsd) / prevWeekTotalUsd) * 100.0
        } else {
            0.0
        }
        if (weeklyReturnPct >= 2.5) {
            weeklyDelta += 1
            confidenceReasons.add("+1 Strong week (+${String.format(Locale.US, "%.1f", weeklyReturnPct)}%)")
        } else if (weeklyReturnPct <= -3.0) {
            weeklyDelta -= 2
            confidenceReasons.add("-2 Sharp weekly drop (${String.format(Locale.US, "%.1f", weeklyReturnPct)}%)")
        }

        // Track monthly risk-discipline breaches
        val safeAssetsUsd = cashUsd + holdings
            .filter { it.assetClass == AssetClassType.BONDS }
            .sumOf { it.currentValueUsd }
        val safePct = if (currentTotal > 0.0) (safeAssetsUsd / currentTotal) * 100.0 else 100.0
        val minSafePct = offer?.minSafeAssetsPct ?: 0.0
        val portRiskFlag = overallPortfolioRiskFlag()
        if (inCurrentDrawdownBreach || portRiskFlag == RiskFlag.RED || safePct < minSafePct) {
            hadRiskBreachThisMonth = true
        }
        if (portRiskFlag == RiskFlag.RED) {
            consecutiveRedRiskWeeks += 1
            if (consecutiveRedRiskWeeks > 0 && consecutiveRedRiskWeeks % 6 == 0) {
                weeklyDelta -= 2
                confidenceReasons.add("-2 Portfolio stayed RED risk for 6 weeks")
            }
        } else {
            consecutiveRedRiskWeeks = 0
        }

        // 4. Monthly Check (every 4 weeks): Objectives + Risk-Discipline Streak
        if (currentWeekIndex % 4 == 0) {
            val objDelta = when {
                metCount > missedCount -> (metCount - missedCount).coerceAtMost(2)
                missedCount > metCount -> -(missedCount - metCount).coerceAtMost(2)
                else -> 0
            }
            if (objDelta > 0) {
                weeklyDelta += objDelta
                confidenceReasons.add("+$objDelta Monthly objectives ($metCount/${objStatuses.size} met)")
            } else if (objDelta < 0) {
                weeklyDelta += objDelta
                confidenceReasons.add("$objDelta Monthly objectives ($metCount/${objStatuses.size} met)")
            }

            if (!hadRiskBreachThisMonth) {
                weeklyDelta += 2
                confidenceReasons.add("+2 Clean risk discipline all month")
            }
            hadRiskBreachThisMonth = false
        }

        var boardAlertTitle: String? = null
        val boardAlertDetails = mutableListOf<String>()

        fun withdrawCapitalPct(pct: Double, reasonLabel: String) {
            val requested = currentTotal * pct
            val withdrawn = requested.coerceAtMost(cashUsd).coerceAtLeast(0.0)
            if (withdrawn > 0.0) {
                cashUsd -= withdrawn
                startCapitalUsd = (startCapitalUsd - withdrawn).coerceAtLeast(1.0)
                yearStartFundValueUsd = (yearStartFundValueUsd - withdrawn).coerceAtLeast(1.0)
                peakFundValue6mUsd = (peakFundValue6mUsd - withdrawn).coerceAtLeast(1.0)
                boardAlertDetails.add("$reasonLabel: ${formatMillions(withdrawn)} withdrawn from cash")
            } else {
                boardAlertDetails.add("$reasonLabel: no liquid cash available to withdraw")
            }
        }

        // 5. 6-Month Board Review Swing (every 26 weeks)
        if (currentWeekIndex % 26 == 0) {
            val checks = listOf(
                actualYtdPct >= pacePct,
                maxDrawdown6mPct <= maxFallLimit,
                overallPortfolioRiskFlag() != RiskFlag.RED,
                metCount >= 3
            )
            val passedCount = checks.count { it }
            val failedCount = checks.size - passedCount
            when {
                failedCount == 0 -> {
                    weeklyDelta += 5
                    confidenceReasons.add("+5 6M Board Review: all 4 checks passed")
                    val added = (currentTotal * 0.05).coerceAtLeast(0.0)
                    cashUsd += added
                    startCapitalUsd += added
                    yearStartFundValueUsd += added
                    peakFundValue6mUsd += added
                    boardAlertTitle = "6-Month Board Review: Passed"
                    boardAlertDetails.add("All 4 board checks passed (+5 confidence)")
                    boardAlertDetails.add("Board injected +5% new capital (${formatMillions(added)})")
                }
                failedCount == 1 -> {
                    weeklyDelta -= 4
                    confidenceReasons.add("-4 6M Board Review: 1 check failed (warning)")
                    boardAlertTitle = "6-Month Board Review: Warning"
                    boardAlertDetails.add("1 of 4 board checks failed (-4 confidence)")
                }
                failedCount == 2 -> {
                    weeklyDelta -= 10
                    confidenceReasons.add("-10 6M Board Review: 2 checks failed")
                    boardAlertTitle = "6-Month Board Review: Penalty"
                    boardAlertDetails.add("2 of 4 board checks failed (-10 confidence)")
                    withdrawCapitalPct(0.10, "10% capital withdrawal")
                }
                else -> {
                    weeklyDelta -= 18
                    confidenceReasons.add("-18 6M Board Review: $failedCount checks failed")
                    boardAlertTitle = "6-Month Board Review: Severe Penalty"
                    boardAlertDetails.add("$failedCount of 4 board checks failed (-18 confidence)")
                    withdrawCapitalPct(0.15, "15% capital withdrawal")
                    if (pendingOrders.isNotEmpty()) {
                        pendingOrders = emptyList()
                        boardAlertDetails.add("Queued orders frozen by board")
                    }
                }
            }
            peakFundValue6mUsd = totalFundValueUsd()
            maxDrawdown6mPct = 0.0
            wasInDrawdownBreach = false
        }

        // 6. Emergency Board Meeting if fund loses >= 20% from start capital or 6M peak
        val lossFromStartPct = if (startCapitalUsd > 0.0) {
            ((startCapitalUsd - currentTotal) / startCapitalUsd) * 100.0
        } else {
            0.0
        }
        val inEmergencyLoss = lossFromStartPct >= 20.0 || currentDdPct >= 20.0
        if (inEmergencyLoss && !wasInEmergencyLoss) {
            wasInEmergencyLoss = true
            weeklyDelta -= 15
            confidenceReasons.add("-15 Emergency Board Meeting: >= 20% fund loss")
            boardAlertTitle = "Emergency Board Meeting (-20% Loss)"
            boardAlertDetails.add("Fund loss hit 20%+ (-15 confidence)")
            withdrawCapitalPct(0.10, "Emergency 10% capital pull")
            if (pendingOrders.isNotEmpty()) {
                pendingOrders = emptyList()
                boardAlertDetails.add("All pending orders cancelled by board")
            }
        } else if (inEmergencyLoss) {
            weeklyDelta -= 4
            confidenceReasons.add("-4 Ongoing >= 20% fund loss")
        } else {
            wasInEmergencyLoss = false
        }

        // 7. Process active random events (countdowns & 10-pt penalty if cash requirement missed)
        val stillActive = mutableListOf<ActiveRandomEvent>()
        activeRandomEvents.forEach { activeEvt ->
            val nextRemaining = activeEvt.remainingWeeks - 1
            if (nextRemaining <= 0) {
                val tmpl = activeEvt.template
                if (tmpl.requiredCashUsd > 0.0) {
                    if (cashUsd >= tmpl.requiredCashUsd) {
                        cashUsd -= tmpl.requiredCashUsd
                        // Capital reduction from events (hack, dividend/funding call, fine) does not count as P&L loss or hurt confidence
                        startCapitalUsd = (startCapitalUsd - tmpl.requiredCashUsd).coerceAtLeast(1.0)
                        yearStartFundValueUsd = (yearStartFundValueUsd - tmpl.requiredCashUsd).coerceAtLeast(1.0)
                        peakFundValue6mUsd = (peakFundValue6mUsd - tmpl.requiredCashUsd).coerceAtLeast(1.0)
                        confidenceReasons.add("Settled ${tmpl.title} (${formatMillions(tmpl.requiredCashUsd)})")
                    } else {
                        weeklyDelta -= 10
                        confidenceReasons.add("-10 Failed ${tmpl.title} (shortfall)")
                    }
                }
            } else {
                stillActive.add(activeEvt.copy(remainingWeeks = nextRemaining))
            }
        }
        activeRandomEvents = stillActive

        // Trigger a new random event (max 1 per month / 4 weeks, ~25% chance when eligible)
        if (currentWeekIndex >= 2 &&
            currentWeekIndex % 26 != 0 &&
            (currentWeekIndex - lastRandomEventWeekIndex) >= 4 &&
            activeRandomEvents.size < 2
        ) {
            if (kotlin.random.Random.nextDouble() < 0.25) {
                val activeIds = activeRandomEvents.map { it.template.id }.toSet()
                val frozenClasses = activeRandomEvents.mapNotNull { it.template.frozenAssetClass }.toSet()
                val candidate = RandomEventCatalog.all
                    .filter { it.id !in activeIds && (it.frozenAssetClass == null || it.frozenAssetClass !in frozenClasses) }
                    .randomOrNull()
                if (candidate != null) {
                    lastRandomEventWeekIndex = currentWeekIndex
                    if (candidate.kind == RandomEventKind.GOOD_NEWS_CASH) {
                        val before = cashUsd
                        cashUsd += candidate.cashDeltaUsd
                        startCapitalUsd += candidate.cashDeltaUsd
                        yearStartFundValueUsd += candidate.cashDeltaUsd
                        peakFundValue6mUsd += candidate.cashDeltaUsd
                        pendingRandomEventModal = RandomEventModalState(candidate, before, cashUsd)
                    } else {
                        activeRandomEvents = activeRandomEvents + ActiveRandomEvent(candidate, candidate.durationWeeks)
                        pendingRandomEventModal = RandomEventModalState(candidate, cashUsd, cashUsd)
                    }
                }
            }
        }

        // 8. Award 1 star for every 2 years (104 weeks) completed in this job
        if ((currentWeekIndex - jobStartWeekIndex) >= (starsAwardedInCurrentJob + 1) * 104) {
            starsAwardedInCurrentJob += 1
            playerStars += 1
            confidenceReasons.add("+1 Star earned! (2 years completed)")
            starEarnedModal = StarEarnedModalState(
                starsEarnedTotal = playerStars,
                officeName = offer?.officeName ?: "Family Office",
                yearsCompleted = starsAwardedInCurrentJob * 2
            )
            val uid = activeUserId
            if (uid != null) {
                viewModelScope.launch {
                    userProfileDao?.updateStars(uid, playerStars, System.currentTimeMillis())
                }
            }
        }

        val updatedTotal = totalFundValueUsd()
        boardConfidence = (boardConfidence + weeklyDelta).coerceIn(0, 100)

        val monthsServed = ((currentWeekIndex * 12) / 52).coerceAtLeast(1)
        val periodStr = "Jan 2020 – ${newDate.format(monthFormatter)}"
        val meetingDateStr = newDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))
        val chairName = offer?.chairName ?: "Board Chair"

        if (boardConfidence < 35) {
            clearSavedGame("Contract ended")
            boardMeetingState = BoardMeetingState(
                dateLabel = meetingDateStr,
                chairName = chairName,
                verdict = BoardVerdict.FIRED,
                message = "The board has lost confidence in you. Your contract ends today.",
                boardConfidence = boardConfidence,
                confidenceDeltaSinceLastMeeting = boardConfidence - lastMeetingConfidence,
                lastMeetingMonthLabel = lastMeetingMonthLabel,
                nextDueDateLabel = "",
                nextObjectives = emptyList(),
                isEmergency = boardAlertTitle?.contains("Emergency") == true,
                penaltyNotes = boardAlertDetails.toList()
            )
            return
        }

        if (currentWeekIndex >= 364 || (newDate.year >= 2026 && newDate.monthValue == 12 && newDate.dayOfMonth >= 24)) {
            clearSavedGame("Completed")
            val totalCareer = careerBaseEarningsUsd
            val totalMonths = ((careerWeekIndex * 12) / 52).coerceAtLeast(monthsServed)
            gameEndState = GameEndState(
                isFired = false,
                reason = "You have now been promoted to Chairman of the fund.",
                monthsServed = monthsServed,
                periodLabel = periodStr,
                salaryEarnedUsd = salaryEarnedUsd,
                bonusEarnedUsd = bonusEarnedUsd,
                totalCareerEarningsUsd = totalCareer,
                totalTimeServedMonths = totalMonths,
                jobsCompletedCount = careerHistory.size.coerceAtLeast(1),
                stars = playerStars,
                neverFired = careerHistory.none { it.status == "Contract ended" }
            )
            return
        }

        val isHalfYearMeeting = currentWeekIndex % 26 == 0
        val isEmergencyMeeting = boardAlertTitle?.contains("Emergency") == true
        if (isHalfYearMeeting || isEmergencyMeeting) {
            val nextDueStr = startDate.plusWeeks(((currentWeekIndex / 26 + 1) * 26).toLong())
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.US))

            val nextObjItems: List<BoardMeetingObjectiveItem> = if (isHalfYearMeeting && objectives.isNotEmpty()) {
                val retained = objectives.take(3)
                val retainedIds = retained.map { it.id }.toSet()
                val updated = ObjectiveRepository.selectCompatibleObjectives(
                    pool = cachedAllObjectives.filter { !it.requiresHolding },
                    existing = retained,
                    riskAppetite = offer?.riskAppetite ?: "LOW",
                    totalCount = 5
                )
                val newOnes = updated.filter { it.id !in retainedIds }
                objectives = updated
                retained.map { BoardMeetingObjectiveItem(it.title, isNew = false) } +
                    newOnes.map { BoardMeetingObjectiveItem(it.title, isNew = true) }
            } else {
                objectives.map { BoardMeetingObjectiveItem(it.title, isNew = false) }
            }

            val verdict = when {
                isEmergencyMeeting -> BoardVerdict.WARNING
                boardAlertTitle?.contains("Passed") == true -> BoardVerdict.HAPPY
                boardAlertTitle?.contains("Penalty") == true || boardConfidence < 50 -> BoardVerdict.WARNING
                else -> BoardVerdict.NEUTRAL
            }
            val chairMsg = when (verdict) {
                BoardVerdict.HAPPY -> "Excellent half year. You beat our target and respected every limit. We are very pleased."
                BoardVerdict.NEUTRAL -> "A steady half year. You stayed within limits, but we expect more progress from here."
                BoardVerdict.WARNING -> if (isEmergencyMeeting) {
                    "Emergency review triggered by a 20%+ fund loss. We have tightened controls and pulled capital."
                } else {
                    "We are concerned. You missed the half-year target. Improve by next review or your role is at risk."
                }
                BoardVerdict.FIRED -> "The board has lost confidence in you. Your contract ends today."
            }

            boardMeetingState = BoardMeetingState(
                dateLabel = meetingDateStr,
                chairName = chairName,
                verdict = verdict,
                message = chairMsg,
                boardConfidence = boardConfidence,
                confidenceDeltaSinceLastMeeting = boardConfidence - lastMeetingConfidence,
                lastMeetingMonthLabel = lastMeetingMonthLabel,
                nextDueDateLabel = nextDueStr,
                nextObjectives = nextObjItems,
                isEmergency = isEmergencyMeeting,
                penaltyNotes = boardAlertDetails.toList()
            )
            lastMeetingConfidence = boardConfidence
            lastMeetingMonthLabel = newDate.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
            persistCurrentGame()
            return
        }

        persistCurrentGame()
        latestWeekSummary = WeekSummary(
            weekNumber = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            executedOrders = executedSummaries,
            incomeLines = incomeLines,
            totalIncomeUsd = totalWeeklyIncomeUsd,
            fundValueUsd = updatedTotal,
            cashUsd = cashUsd,
            boardConfidence = boardConfidence,
            confidenceDelta = boardConfidence - prevConfidence,
            confidenceReasons = confidenceReasons,
            objectiveStatuses = objStatuses,
            boardAlertTitle = boardAlertTitle,
            boardAlertDetails = boardAlertDetails,
            portfolioRiskFlag = portRiskFlag,
            riskyWeightPct = riskyAssetsWeightPct(),
            consecutiveRedRiskWeeks = consecutiveRedRiskWeeks
        )
    }

    fun evaluateObjectives(): List<ObjectiveStatusItem> {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val offer = activeOffer
        val alloc = allocationByClass()

        fun countryWeight(country: String): Double {
            val sum = holdings.filter {
                marketRepository.getInstrument(it.id)?.country.equals(country, ignoreCase = true)
            }.sumOf { it.currentValueUsd }
            return sum / total
        }

        fun countryClassWeight(country: String, cls: AssetClassType): Double {
            val sum = holdings.filter {
                it.assetClass == cls &&
                    marketRepository.getInstrument(it.id)?.country.equals(country, ignoreCase = true)
            }.sumOf { it.currentValueUsd }
            return sum / total
        }

        fun countryClassShortWeight(country: String, cls: AssetClassType): Double {
            val sum = holdings.filter {
                it.isShort && it.assetClass == cls &&
                    marketRepository.getInstrument(it.id)?.country.equals(country, ignoreCase = true)
            }.sumOf { it.currentValueUsd }
            return sum / total
        }

        fun classListWeight(csv: String): Double {
            val classes = csv.split(",").mapNotNull { name ->
                AssetClassType.entries.firstOrNull { it.name == name.trim() }
            }.toSet()
            return holdings.filter { it.assetClass in classes }.sumOf { it.currentValueUsd } / total
        }

        fun illiquidWeight(): Double = holdings.filter { isIlliquidAssetClass(it.assetClass) }
            .sumOf { it.currentValueUsd } / total

        return objectives.map { obj ->
            val met = when (obj.ruleType) {
                "MIN_COUNTRY_CLASS_PCT" -> {
                    val parts = obj.targetCode.split(":")
                    val country = parts.getOrNull(0) ?: ""
                    val cls = AssetClassType.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: AssetClassType.SHARES
                    countryClassWeight(country, cls) >= obj.threshold
                }
                "MIN_COUNTRY_CLASS_SHORT_PCT" -> {
                    val parts = obj.targetCode.split(":")
                    val country = parts.getOrNull(0) ?: ""
                    val cls = AssetClassType.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: AssetClassType.SHARES
                    countryClassShortWeight(country, cls) >= obj.threshold
                }
                "MIN_INSTRUMENT_LONG_PCT" -> {
                    val h = holdingFor(obj.targetCode)
                    (if (h != null && !h.isShort) h.currentValueUsd else 0.0) / total >= obj.threshold
                }
                "MIN_INSTRUMENT_SHORT_PCT" -> {
                    val h = holdingFor(obj.targetCode)
                    (if (h != null && h.isShort) h.currentValueUsd else 0.0) / total >= obj.threshold
                }
                "MIN_INSTRUMENTS_SUM_PCT" -> {
                    val ids = obj.targetCode.split(",")
                    val sum = ids.sumOf { holdingFor(it)?.currentValueUsd ?: 0.0 }
                    (sum / total) >= obj.threshold
                }
                "MIN_CLASS_PCT", "MIN_CLASS_LONG_PCT" -> {
                    val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode }
                    val sum = if (obj.ruleType == "MIN_CLASS_LONG_PCT") {
                        holdings.filter { it.assetClass == cls && !it.isShort }.sumOf { it.currentValueUsd } / total
                    } else {
                        (alloc[cls] ?: 0.0) / 100.0
                    }
                    sum >= obj.threshold
                }
                "MIN_CLASS_SHORT_PCT" -> {
                    val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode }
                    val sum = holdings.filter { it.assetClass == cls && it.isShort }.sumOf { it.currentValueUsd } / total
                    sum >= obj.threshold
                }
                "MAX_CLASS_PCT", "MAX_CLASS_REL_PCT", "MAX_LOSING_CLASS_REL_PCT" -> {
                    val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode }
                    ((alloc[cls] ?: 0.0) / 100.0) <= obj.threshold
                }
                "MIN_CLASSES_SUM_PCT", "MIN_INCOME_ASSETS_PCT" -> classListWeight(obj.targetCode) >= obj.threshold
                "MAX_CLASSES_SUM_PCT" -> classListWeight(obj.targetCode) <= obj.threshold
                "MAX_ILLIQUID_PCT" -> illiquidWeight() <= obj.threshold
                "MAX_SINGLE_ILLIQUID_PCT" -> {
                    holdings.filter { isIlliquidAssetClass(it.assetClass) }
                        .all { (it.currentValueUsd / total) <= obj.threshold }
                }
                "ZERO_NEW_ILLIQUID_BUYS" -> {
                    trades.none { t ->
                        t.type == TradeType.BUY &&
                            marketRepository.getInstrument(t.instrumentId)?.let { isIlliquidAssetClass(it.assetClass) } == true
                    }
                }
                "MAX_TOTAL_SHORT_PCT" -> {
                    val shortSum = holdings.filter { it.isShort }.sumOf { it.currentValueUsd } / total
                    shortSum <= obj.threshold
                }
                "MAX_NON_US_SHARES_PCT" -> {
                    val nonUsShares = holdings.filter {
                        it.assetClass == AssetClassType.SHARES &&
                            !marketRepository.getInstrument(it.id)?.country.equals("US", ignoreCase = true)
                    }.sumOf { it.currentValueUsd } / total
                    nonUsShares <= obj.threshold
                }
                "MIN_COUNTRIES_SUM_PCT" -> {
                    val countries = obj.targetCode.split(",").map { it.trim().uppercase() }.toSet()
                    val sum = holdings.filter {
                        marketRepository.getInstrument(it.id)?.country?.uppercase() in countries
                    }.sumOf { it.currentValueUsd } / total
                    sum >= obj.threshold
                }
                "MIN_CURRENCY_PCT" -> {
                    val usdSum = cashUsd + holdings.filter {
                        marketRepository.getInstrument(it.id)?.country.equals("US", ignoreCase = true) ||
                            it.assetClass == AssetClassType.CRYPTO ||
                            it.assetClass == AssetClassType.COMMODITIES
                    }.sumOf { it.currentValueUsd }
                    (usdSum / total) >= obj.threshold
                }
                "MIN_SECTOR_PCT" -> {
                    val sum = holdings.filter {
                        it.id.contains("_${obj.targetCode}_", ignoreCase = true) ||
                            it.name.contains(obj.targetCode, ignoreCase = true)
                    }.sumOf { it.currentValueUsd } / total
                    sum >= obj.threshold
                }
                "BALANCED_60_40" -> {
                    val sharesPct = (alloc[AssetClassType.SHARES] ?: 0.0) / 100.0
                    val safePct = ((alloc[AssetClassType.BONDS] ?: 0.0) + (alloc[AssetClassType.CASH] ?: 0.0)) / 100.0
                    sharesPct <= 0.65 && safePct >= 0.30 && (sharesPct + safePct) >= obj.threshold
                }
                "BEAT_TBILL_6M" -> {
                    val tbillHalfPct = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0) * 0.5
                    totalReturnPct() >= tbillHalfPct
                }
                "NO_HOLDING_BELOW_PNL" -> {
                    holdings.all {
                        val cost = it.avgCostUsd * it.units
                        if (cost > 0.0) (it.openPnlUsd / cost) >= obj.threshold else true
                    }
                }
                "NO_CLASS_HOLDING_BELOW_PNL" -> {
                    val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode }
                    holdings.filter { it.assetClass == cls }.all {
                        val cost = it.avgCostUsd * it.units
                        if (cost > 0.0) (it.openPnlUsd / cost) >= obj.threshold else true
                    }
                }
                "NO_SHORT_BELOW_PNL" -> {
                    holdings.filter { it.isShort }.all {
                        val cost = it.avgCostUsd * it.units
                        if (cost > 0.0) (it.openPnlUsd / cost) >= obj.threshold else true
                    }
                }
                "TRIM_WINNING_CLASS_PCT" -> {
                    val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode }
                    ((alloc[cls] ?: 0.0) / 100.0) <= obj.threshold
                }
                "EXIT_WINNER_STARTUP" -> {
                    holdings.none { it.assetClass == AssetClassType.STARTUPS && it.avgCostUsd > 0 && (it.currentPriceUsd / it.avgCostUsd) >= obj.threshold }
                }
                "MAX_FEES_6M_PCT" -> true
                "MIN_SAFE_ASSETS_MANDATE" -> {
                    val safePct = (alloc[AssetClassType.CASH] ?: 0.0) + (alloc[AssetClassType.BONDS] ?: 0.0)
                    safePct >= (offer?.minSafeAssetsPct ?: 30.0)
                }
                "MAX_DRAWDOWN_6M_MANDATE" -> {
                    maxDrawdown6mPct <= (offer?.maxFall6mPct ?: 8.0)
                }
                "MIN_RETURN_6M_TARGET" -> {
                    val halfTargetPct = ((1.0 + (offer?.targetAnnualReturnPct ?: 10.0) / 100.0).pow(0.5) - 1.0) * 100.0
                    totalReturnPct() >= halfTargetPct
                }
                "MIN_RETURN_6M_PCT" -> totalReturnPct() > obj.threshold
                "MIN_INVESTED_PCT" -> ((total - cashUsd) / total) >= obj.threshold
                "MIN_HOME_COUNTRY_PCT" -> countryWeight(offer?.country ?: "INDIA") >= obj.threshold
                "MIN_COUNTRY_COUNT" -> {
                    holdings.mapNotNull { marketRepository.getInstrument(it.id)?.country }.distinct().size >= obj.threshold.toInt()
                }
                "MAX_SINGLE_COUNTRY_PCT" -> {
                    val countries = holdings.mapNotNull { marketRepository.getInstrument(it.id)?.country }.distinct()
                    countries.all { countryWeight(it) <= obj.threshold }
                }
                "MAX_SINGLE_HOLDING_PCT" -> {
                    val cap = if (obj.targetCode == "MANDATE") (offer?.maxSingleHoldingPct ?: 15.0) / 100.0 else obj.threshold
                    holdings.all { (it.currentValueUsd / total) <= cap }
                }
                "MIN_LIQUID_PCT" -> {
                    val liquidPct = (alloc[AssetClassType.CASH] ?: 0.0) +
                        (alloc[AssetClassType.BONDS] ?: 0.0) +
                        (alloc[AssetClassType.SHARES] ?: 0.0) +
                        (alloc[AssetClassType.COMMODITIES] ?: 0.0) +
                        (alloc[AssetClassType.CRYPTO] ?: 0.0)
                    (liquidPct / 100.0) >= obj.threshold
                }
                else -> false
            }
            ObjectiveStatusItem(
                title = obj.title,
                isMet = met,
                hint = buildObjectiveHint(obj, offer)
            )
        }
    }

    fun nextBoardMeetingShortDateLabel(): String {
        val nextReviewWeek = ((currentWeekIndex / 26) + 1) * 26
        return startDate.plusWeeks(nextReviewWeek.toLong())
            .format(DateTimeFormatter.ofPattern("d MMMM", Locale.US))
    }

    private fun friendlyCountryName(raw: String): String = when (raw.trim().uppercase()) {
        "US", "USA" -> "United States"
        "UK" -> "United Kingdom"
        "INDIA" -> "India"
        "CHINA" -> "China"
        "GERMANY" -> "Germany"
        "AUSTRALIA" -> "Australia"
        "SINGAPORE" -> "Singapore"
        "CANADA" -> "Canada"
        else -> raw.trim().lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun friendlyCountryAdj(raw: String): String = when (raw.trim().uppercase()) {
        "US", "USA" -> "US"
        "UK" -> "UK"
        "INDIA" -> "Indian"
        "CHINA" -> "Chinese"
        "GERMANY" -> "German"
        "AUSTRALIA" -> "Australian"
        "SINGAPORE" -> "Singapore"
        "CANADA" -> "Canadian"
        else -> raw.trim().lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun friendlyClassName(raw: String): String = when (raw.trim().uppercase()) {
        "SHARES", "SHARES_INDEX" -> "shares"
        "BONDS" -> "government bonds"
        "COMMODITIES" -> "commodities"
        "CRYPTO" -> "crypto"
        "FX" -> "currencies"
        "PROPERTY" -> "property"
        "BUSINESS" -> "businesses"
        "STARTUPS" -> "startups"
        "CASH" -> "cash"
        else -> raw.trim().lowercase().replace("_", " ")
    }

    private fun friendlyInstrumentName(code: String): String {
        val trimmed = code.trim()
        marketRepository.getInstrument(trimmed)?.name?.let { return it }
        return when (trimmed.uppercase()) {
            "FX_USD_JPY", "USD_JPY" -> "US Dollar / Japanese Yen"
            "FX_EUR_USD", "EUR_USD" -> "Euro / US Dollar"
            "FX_GBP_USD", "GBP_USD" -> "British Pound / US Dollar"
            "FX_USD_INR", "USD_INR" -> "US Dollar / Indian Rupee"
            "FX_USD_CNY", "USD_CNY" -> "US Dollar / Chinese Yuan"
            "FX_AUD_USD", "AUD_USD" -> "Australian Dollar / US Dollar"
            "FX_USD_SGD", "USD_SGD" -> "US Dollar / Singapore Dollar"
            "US_TBILL_3M" -> "3-month US Treasury Bills"
            else -> trimmed.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
        }
    }

    private fun buildObjectiveHint(obj: ObjectiveEntity, offer: JobOfferEntity?): String {
        val pct = (obj.threshold * 100.0).toInt()
        val instName = friendlyInstrumentName(obj.targetCode)
        return when (obj.ruleType) {
            "MIN_COUNTRY_CLASS_PCT" -> {
                val parts = obj.targetCode.split(":")
                val cAdj = friendlyCountryAdj(parts.getOrNull(0) ?: "")
                val cls = friendlyClassName(parts.getOrNull(1) ?: "SHARES")
                "At least $pct% of the fund must be in $cAdj $cls."
            }
            "MIN_COUNTRY_CLASS_SHORT_PCT" -> {
                val parts = obj.targetCode.split(":")
                val cAdj = friendlyCountryAdj(parts.getOrNull(0) ?: "")
                val cls = friendlyClassName(parts.getOrNull(1) ?: "SHARES")
                "Hold at least $pct% of the fund in short positions on $cAdj $cls."
            }
            "MIN_INSTRUMENT_LONG_PCT" -> "At least $pct% of the fund must be invested in $instName."
            "MIN_INSTRUMENT_SHORT_PCT" -> "Open a short position of at least $pct% of the fund in $instName."
            "MIN_INSTRUMENTS_SUM_PCT" -> {
                val names = obj.targetCode.split(",").joinToString(" and ") { friendlyInstrumentName(it) }
                "At least $pct% of the fund combined must be in $names."
            }
            "MIN_CLASS_PCT" -> "At least $pct% of the fund must be in ${friendlyClassName(obj.targetCode)}."
            "MIN_CLASS_LONG_PCT" -> "At least $pct% of the fund must be in ${friendlyClassName(obj.targetCode)} (bought, not shorted)."
            "MIN_CLASS_SHORT_PCT" -> "Hold at least $pct% of the fund in short ${friendlyClassName(obj.targetCode)} positions."
            "MAX_CLASS_PCT", "MAX_CLASS_REL_PCT", "MAX_LOSING_CLASS_REL_PCT" ->
                "Keep ${friendlyClassName(obj.targetCode)} at $pct% or less of the fund."
            "MIN_CLASSES_SUM_PCT", "MIN_INCOME_ASSETS_PCT" -> {
                val names = obj.targetCode.split(",").joinToString(" and ") { friendlyClassName(it) }
                "At least $pct% of the fund combined must be in $names."
            }
            "MAX_CLASSES_SUM_PCT" -> {
                val names = obj.targetCode.split(",").joinToString(" and ") { friendlyClassName(it) }
                "Keep combined $names at $pct% or less of the fund."
            }
            "MAX_ILLIQUID_PCT" ->
                "Keep property, businesses, and startups combined at $pct% or less of the fund."
            "MAX_SINGLE_ILLIQUID_PCT" ->
                "No single property, business, or startup holding may exceed $pct% of the fund."
            "ZERO_NEW_ILLIQUID_BUYS" ->
                "Do not buy any new property, business, or startup holdings during this period."
            "MAX_TOTAL_SHORT_PCT" ->
                "Keep all short positions combined at $pct% or less of the fund."
            "MAX_NON_US_SHARES_PCT" ->
                "Keep shares from outside the United States at $pct% or less of the fund."
            "MIN_COUNTRIES_SUM_PCT" -> {
                val countries = obj.targetCode.split(",").joinToString(", ") { friendlyCountryName(it) }
                "Invest at least $pct% of the fund across $countries."
            }
            "MIN_CURRENCY_PCT" ->
                "Keep at least $pct% of the fund in US dollar assets (cash, US assets, crypto, or commodities)."
            "MIN_SECTOR_PCT" ->
                "Invest at least $pct% of the fund in ${obj.targetCode.lowercase()} companies."
            "BALANCED_60_40" ->
                "Keep shares at 65% or less, and keep bonds plus cash at 30% or more."
            "BEAT_TBILL_6M" ->
                "Grow the fund faster than half the current US Treasury bill rate."
            "NO_HOLDING_BELOW_PNL" ->
                "Sell or trim any holding that is down more than ${kotlin.math.abs(pct)}%."
            "NO_CLASS_HOLDING_BELOW_PNL" ->
                "No ${friendlyClassName(obj.targetCode)} holding may be down more than ${kotlin.math.abs(pct)}%."
            "NO_SHORT_BELOW_PNL" ->
                "No short position may be down more than ${kotlin.math.abs(pct)}%."
            "TRIM_WINNING_CLASS_PCT" ->
                "Reduce ${friendlyClassName(obj.targetCode)} to $pct% or less of the fund."
            "EXIT_WINNER_STARTUP" ->
                "Sell any startup holding that has grown to ${obj.threshold.toInt()} times its purchase price."
            "MAX_FEES_6M_PCT" ->
                "Avoid unnecessary selling so trading exit costs stay low."
            "MIN_SAFE_ASSETS_MANDATE" ->
                "At least ${offer?.minSafeAssetsPct?.toInt() ?: 30}% of the fund must be in cash and government bonds."
            "MAX_DRAWDOWN_6M_MANDATE" ->
                "The fund must not drop more than ${offer?.maxFall6mPct?.toInt() ?: 8}% from its high point in the 6 months."
            "MIN_RETURN_6M_TARGET" ->
                "Grow the fund on pace for ${offer?.targetAnnualReturnPct?.toInt() ?: 10}% a year."
            "MIN_RETURN_6M_PCT" ->
                "Keep total fund return above $pct%."
            "MIN_INVESTED_PCT" ->
                "Invest at least $pct% of the fund so no more than ${100 - pct}% sits in cash."
            "MIN_HOME_COUNTRY_PCT" ->
                "Invest at least $pct% of the fund in ${friendlyCountryName(offer?.country ?: "India")}."
            "MIN_COUNTRY_COUNT" ->
                "Spread investments across at least ${obj.threshold.toInt()} different countries."
            "MAX_SINGLE_COUNTRY_PCT" ->
                "Keep any single country at $pct% or less of the fund."
            "MAX_SINGLE_HOLDING_PCT" -> {
                val capPct = if (obj.targetCode == "MANDATE") (offer?.maxSingleHoldingPct?.toInt() ?: 15) else pct
                "No single holding may be more than $capPct% of the fund."
            }
            "MIN_LIQUID_PCT" ->
                "Keep at least $pct% of the fund in liquid assets (cash, bonds, shares, commodities, or crypto)."
            else -> obj.description.ifBlank { obj.title }
        }
    }

    fun queueOrder(instrument: MarketInstrument, type: TradeType, units: Long): String? {
        if (isTradingSystemDown()) return "Trading systems are currently down."
        if (isAssetClassFrozen(instrument.assetClass)) return "${instrument.assetClass.label} trading is currently frozen."
        if (instrument.assetClass == AssetClassType.PROPERTY) {
            if (type == TradeType.SHORT) return "Properties cannot be shorted."
            if (units != 1L) return "Properties are bought or sold outright (1 whole property)."
            if (type == TradeType.BUY) {
                val alreadyOwned = (holdingFor(instrument.id)?.units ?: 0L) > 0L
                val alreadyPending = pendingOrders.any { it.type == TradeType.BUY && it.instrument.id == instrument.id }
                if (alreadyOwned || alreadyPending) return "You already own or have a pending purchase for this property."
            }
        }
        if (units <= 0L) return "Enter a quantity greater than 0."
        val price = currentPriceFor(instrument.id)
        if (type == TradeType.BUY || type == TradeType.SHORT) {
            val estCost = units * price
            val reservedCash = pendingOrders
                .filter { it.type == TradeType.BUY || it.type == TradeType.SHORT }
                .sumOf { it.units * it.estimatedPriceUsd }
            if (estCost > (cashUsd - reservedCash)) {
                return if (type == TradeType.SHORT) "Insufficient cash for margin." else "Insufficient available cash."
            }
        } else {
            val held = holdingFor(instrument.id)?.units ?: 0L
            val reservedSell = pendingOrders
                .filter { it.type == TradeType.SELL && it.instrument.id == instrument.id }
                .sumOf { it.units }
            if (units > (held - reservedSell)) {
                return "Exceeds available units to close/sell."
            }
        }
        val settleWeeks = if (type == TradeType.SELL && isIlliquidAssetClass(instrument.assetClass)) {
            kotlin.random.Random.nextInt(6, 13)
        } else {
            1
        }
        val order = PendingOrder(
            id = "${instrument.id}_${System.currentTimeMillis()}",
            instrument = instrument,
            type = type,
            units = units,
            estimatedPriceUsd = price,
            remainingWeeks = settleWeeks
        )
        pendingOrders = pendingOrders + order
        researchRecommendations = researchRecommendations.filterNot {
            it.instrument.id == instrument.id && it.tradeType == type
        }
        persistCurrentGame()
        return null
    }

    fun updatePendingOrder(orderId: String, newUnits: Long): String? {
        if (newUnits <= 0L) return "Enter a quantity greater than 0."
        val target = pendingOrders.firstOrNull { it.id == orderId } ?: return "Order not found."
        val price = currentPriceFor(target.instrument.id)
        if (target.type == TradeType.BUY || target.type == TradeType.SHORT) {
            val otherReserved = pendingOrders
                .filter { (it.type == TradeType.BUY || it.type == TradeType.SHORT) && it.id != orderId }
                .sumOf { it.units * it.estimatedPriceUsd }
            if (newUnits * price > (cashUsd - otherReserved)) {
                return "Insufficient available cash."
            }
        } else {
            val held = holdingFor(target.instrument.id)?.units ?: 0L
            val otherReserved = pendingOrders
                .filter { it.type == TradeType.SELL && it.instrument.id == target.instrument.id && it.id != orderId }
                .sumOf { it.units }
            if (newUnits > (held - otherReserved)) {
                return "Exceeds available units to sell."
            }
        }
        pendingOrders = pendingOrders.map {
            if (it.id == orderId) it.copy(units = newUnits, estimatedPriceUsd = price) else it
        }
        persistCurrentGame()
        return null
    }

    fun cancelPendingOrder(orderId: String) {
        pendingOrders = pendingOrders.filterNot { it.id == orderId }
        persistCurrentGame()
    }

    fun availableMarginCashUsd(): Double {
        val reserved = pendingOrders
            .filter { it.type == TradeType.BUY || it.type == TradeType.SHORT }
            .sumOf { it.units * it.estimatedPriceUsd }
        return (cashUsd - reserved).coerceAtLeast(0.0)
    }

    fun preTradeCheck(instrument: MarketInstrument, type: TradeType, units: Long): Pair<Boolean, String> {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val price = currentPriceFor(instrument.id)
        val orderValue = units * price
        val limitPct = activeOffer?.maxSingleHoldingPct ?: 15.0
        val existingVal = holdingFor(instrument.id)?.currentValueUsd ?: 0.0
        val projectedVal = when (type) {
            TradeType.BUY -> existingVal + orderValue
            TradeType.SHORT -> existingVal + orderValue
            TradeType.SELL -> (existingVal - orderValue).coerceAtLeast(0.0)
        }
        val pct = (projectedVal / total) * 100.0
        val sideLabel = when (type) {
            TradeType.BUY -> "position"
            TradeType.SHORT -> "short position"
            TradeType.SELL -> "remaining position"
        }
        val passed = pct <= limitPct
        val msg = if (passed) {
            String.format(Locale.US, "Passed: %s %s would be %.1f%% of the fund (limit %.0f%%).", instrument.name, sideLabel, pct, limitPct)
        } else {
            String.format(Locale.US, "Warning: %s %s would be %.1f%% of the fund (limit %.0f%%).", instrument.name, sideLabel, pct, limitPct)
        }
        return passed to msg
    }

    fun shortAsset(instrument: MarketInstrument, units: Long): String? {
        if (units <= 0L) return "Enter a quantity greater than 0."
        val entropyPct = kotlin.random.Random.nextDouble(-5.0, 5.0)
        val nextMult = (assetEntropyMultipliers[instrument.id] ?: 1.0) * (1.0 + entropyPct / 100.0)
        val price = marketRepository.getPriceAtWeek(instrument.id, currentWeekIndex) * nextMult
        val marginCost = units * price
        if (marginCost > cashUsd) return "Insufficient cash for margin."

        assetEntropyMultipliers[instrument.id] = nextMult
        lastTradeEntropyPct = entropyPct
        cashUsd -= marginCost
        val existing = holdingFor(instrument.id)
        val slice = priceSeriesFor(instrument.id).map { it.second.toFloat() }

        holdings = if (existing == null || !existing.isShort) {
            holdings + HoldingItem(
                id = instrument.id,
                name = "${instrument.name} (Short)",
                subtitle = instrument.country.lowercase().replaceFirstChar { it.uppercase() },
                country = instrument.country,
                assetClass = instrument.assetClass,
                units = units,
                avgCostUsd = price,
                currentPriceUsd = price,
                realizedPnlUsd = 0.0,
                sparkline = if (slice.size >= 2) slice else listOf(price.toFloat(), price.toFloat()),
                isShort = true
            )
        } else {
            val newUnits = existing.units + units
            val newAvg = ((existing.units * existing.avgCostUsd) + marginCost) / newUnits
            holdings.map {
                if (it.id == instrument.id) {
                    it.copy(
                        units = newUnits,
                        avgCostUsd = newAvg,
                        currentPriceUsd = price,
                        sparkline = if (slice.size >= 2) slice else it.sparkline
                    )
                } else it
            }
        }

        trades = trades + TradeRecord(
            instrumentId = instrument.id,
            type = TradeType.SHORT,
            weekIndex = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            units = units,
            priceUsd = price
        )
        return null
    }

    private fun refreshHoldingsMarkToMarket() {
        holdings = holdings.map { h ->
            val newPrice = currentPriceFor(h.id)
            val mult = assetEntropyMultipliers[h.id] ?: 1.0
            val slice = marketRepository.getSeriesSlice(h.id, currentWeekIndex, 12)
                .map { (it.second * mult).toFloat() }
            h.copy(
                currentPriceUsd = newPrice,
                sparkline = if (slice.size >= 2) slice else listOf(newPrice.toFloat(), newPrice.toFloat())
            )
        }
    }

    fun currentPriceFor(instrumentId: String): Double {
        val mult = assetEntropyMultipliers[instrumentId] ?: 1.0
        return marketRepository.getPriceAtWeek(instrumentId, currentWeekIndex) * mult
    }

    fun currentWeekNews(): List<WeeklyNewsItem> {
        return marketRepository.getNewsForWeek(currentWeekIndex)
    }

    fun priceSeriesFor(instrumentId: String): List<Pair<String, Double>> {
        val mult = assetEntropyMultipliers[instrumentId] ?: 1.0
        return marketRepository.getSeriesSlice(instrumentId, currentWeekIndex, 12)
            .map { (label, p) -> label to (p * mult) }
    }

    fun tradesFor(instrumentId: String): List<TradeRecord> {
        return trades.filter { it.instrumentId == instrumentId }
    }

    fun holdingFor(instrumentId: String): HoldingItem? {
        return holdings.firstOrNull { it.id == instrumentId }
    }

    fun buyAsset(instrument: MarketInstrument, units: Long): String? {
        if (units <= 0L) return "Enter a quantity greater than 0."
        val entropyPct = kotlin.random.Random.nextDouble(-5.0, 5.0)
        val nextMult = (assetEntropyMultipliers[instrument.id] ?: 1.0) * (1.0 + entropyPct / 100.0)
        val price = marketRepository.getPriceAtWeek(instrument.id, currentWeekIndex) * nextMult
        val cost = units * price
        if (cost > cashUsd) return "Insufficient cash (${formatMillions(cashUsd)} available)."

        assetEntropyMultipliers[instrument.id] = nextMult
        lastTradeEntropyPct = entropyPct
        cashUsd -= cost
        val existing = holdingFor(instrument.id)
        val slice = priceSeriesFor(instrument.id).map { it.second.toFloat() }

        holdings = if (existing == null) {
            holdings + HoldingItem(
                id = instrument.id,
                name = instrument.name,
                subtitle = instrument.country.lowercase().replaceFirstChar { it.uppercase() },
                country = instrument.country,
                assetClass = instrument.assetClass,
                units = units,
                avgCostUsd = price,
                currentPriceUsd = price,
                realizedPnlUsd = 0.0,
                sparkline = if (slice.size >= 2) slice else listOf(price.toFloat(), price.toFloat())
            )
        } else {
            val newUnits = existing.units + units
            val newAvg = ((existing.units * existing.avgCostUsd) + cost) / newUnits
            holdings.map {
                if (it.id == instrument.id) {
                    it.copy(
                        units = newUnits,
                        avgCostUsd = newAvg,
                        currentPriceUsd = price,
                        sparkline = if (slice.size >= 2) slice else it.sparkline
                    )
                } else it
            }
        }

        trades = trades + TradeRecord(
            instrumentId = instrument.id,
            type = TradeType.BUY,
            weekIndex = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            units = units,
            priceUsd = price
        )
        return null
    }

    fun isIlliquidAssetClass(cls: AssetClassType): Boolean =
        cls == AssetClassType.PROPERTY || cls == AssetClassType.BUSINESS || cls == AssetClassType.STARTUPS

    fun exitLoadPctFor(cls: AssetClassType): Double = when (cls) {
        AssetClassType.BONDS -> 0.1
        AssetClassType.CRYPTO -> 0.1
        AssetClassType.SHARES -> 0.2
        AssetClassType.FX -> 0.2
        AssetClassType.COMMODITIES -> 0.3
        AssetClassType.PROPERTY -> 2.0
        AssetClassType.BUSINESS -> 2.5
        AssetClassType.STARTUPS -> 3.0
        AssetClassType.CASH -> 0.0
    }

    fun sellAsset(instrumentId: String, units: Long): String? {
        val existing = holdingFor(instrumentId) ?: return "No active position to sell."
        if (units <= 0L) return "Enter a quantity greater than 0."
        if (units > existing.units) return "You only hold ${existing.units} units."

        val price = currentPriceFor(instrumentId)
        val rawRealized = if (existing.isShort) (existing.avgCostUsd - price) * units else (price - existing.avgCostUsd) * units
        val grossProceeds = if (existing.isShort) ((existing.avgCostUsd * units) + rawRealized).coerceAtLeast(0.0) else units * price
        val exitLoadUsd = grossProceeds * (exitLoadPctFor(existing.assetClass) / 100.0)
        val proceeds = (grossProceeds - exitLoadUsd).coerceAtLeast(0.0)
        val realized = rawRealized - exitLoadUsd
        cashUsd += proceeds

        val remaining = existing.units - units
        holdings = if (remaining == 0L) {
            holdings.filterNot { it.id == instrumentId }
        } else {
            holdings.map {
                if (it.id == instrumentId) {
                    it.copy(
                        units = remaining,
                        currentPriceUsd = price,
                        realizedPnlUsd = it.realizedPnlUsd + realized
                    )
                } else it
            }
        }

        trades = trades + TradeRecord(
            instrumentId = instrumentId,
            type = TradeType.SELL,
            weekIndex = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            units = units,
            priceUsd = price,
            realizedPnlUsd = realized
        )
        return null
    }

    fun currentDateLabel(): String = startDate.plusWeeks(currentWeekIndex.toLong()).format(monthFormatter)

    fun currentFullDateLabel(): String = startDate.plusWeeks(currentWeekIndex.toLong()).format(fullDateFormatter)

    fun shortWeekLabel(weekIndex: Int): String {
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        return startDate.plusWeeks(weekIndex.toLong()).format(fmt)
    }

    fun currentYearTargetLabel(): String {
        val offer = activeOffer ?: return "Target: $0.00M"
        val targetVal = currentYearTargetValueUsd()
        return "Target $currentCalendarYear: ${formatMillions(targetVal)}"
    }

    fun currentYearTargetValueUsd(): Double {
        val offer = activeOffer ?: return 0.0
        return yearStartFundValueUsd * (1.0 + offer.targetAnnualReturnPct / 100.0)
    }

    fun totalFundValueUsd(): Double = cashUsd + holdings.sumOf { it.currentValueUsd }

    fun totalReturnUsd(): Double = totalFundValueUsd() - yearStartFundValueUsd

    fun totalReturnPct(): Double {
        if (yearStartFundValueUsd <= 0.0) return 0.0
        return (totalReturnUsd() / yearStartFundValueUsd) * 100.0
    }

    fun projectedYearBonusUsd(): Double {
        val offer = activeOffer ?: return 0.0
        val excess = (totalFundValueUsd() - currentYearTargetValueUsd()).coerceAtLeast(0.0)
        return excess * (offer.bonusRatePct / 100.0)
    }

    fun totalPersonalEarningsUsd(): Double = salaryEarnedUsd + bonusEarnedUsd

    fun allocationByClass(): Map<AssetClassType, Double> {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val map = mutableMapOf<AssetClassType, Double>()
        AssetClassType.entries.forEach { cls ->
            val sum = if (cls == AssetClassType.CASH) {
                cashUsd
            } else {
                holdings.filter { it.assetClass == cls }.sumOf { it.currentValueUsd }
            }
            map[cls] = (sum / total) * 100.0
        }
        return map
    }

    private fun buildCurrentCareerEntry(status: String): CareerJobEntry? {
        val userId = activeUserId ?: return null
        val o = activeOffer ?: return null
        val valUsd = totalFundValueUsd()
        val weeksInJob = (currentWeekIndex - jobStartWeekIndex).coerceAtLeast(1)
        val yearsInJob = (weeksInJob / 52.0).coerceAtLeast(1.0 / 52.0)
        val totalRetRatio = if (startCapitalUsd > 0.0) (valUsd - startCapitalUsd) / startCapitalUsd else 0.0
        val annualRetPct = (totalRetRatio / yearsInJob) * 100.0
        val objStatuses = evaluateObjectives()
        val metCount = if (cumulativeObjectivesTotalInJob > 0) cumulativeObjectivesMetInJob else objStatuses.count { it.isMet }
        val totCount = if (cumulativeObjectivesTotalInJob > 0) cumulativeObjectivesTotalInJob else objStatuses.size.coerceAtLeast(1)
        val tradedClasses = trades.mapNotNull { t ->
            marketRepository.getInstrument(t.instrumentId)?.assetClass?.label
        }.distinct()
        return CareerJobEntry(
            id = "${userId}_${o.id}_$jobStartWeekIndex",
            offerId = o.id,
            officeName = o.officeName,
            city = o.city,
            startMonthYear = startDate.plusWeeks(jobStartWeekIndex.toLong()).format(monthFormatter),
            endMonthYear = startDate.plusWeeks(currentWeekIndex.toLong()).format(monthFormatter),
            durationWeeks = weeksInJob,
            status = status,
            capitalManagedUsd = startCapitalUsd,
            finalFundValueUsd = valUsd,
            targetReturnPct = o.targetAnnualReturnPct,
            annualReturnPct = annualRetPct,
            worstFall6mPct = maxDrawdown6mPct,
            maxFallLimitPct = o.maxFall6mPct,
            objectivesMet = metCount,
            objectivesTotal = totCount,
            boardMeetingsSurvived = boardMeetingsSurvivedInCurrentJob,
            assetClassesTraded = tradedClasses
        )
    }

    private fun upsertCurrentJobToResume(status: String) {
        val userId = activeUserId ?: return
        val entry = buildCurrentCareerEntry(status) ?: return
        val updated = listOf(entry) + careerHistory.filterNot { it.id == entry.id }
        careerHistory = updated
        val historyJson = serializeCareerHistory(updated)
        val jStart = jobStartWeekIndex
        val currW = currentWeekIndex
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            resumeDao?.upsert(entry.toEntity(userId, jStart, currW, now))
            userProfileDao?.updateCareerHistory(userId, historyJson, now)
        }
    }

    private fun CareerJobEntry.toEntity(
        userId: String,
        jStart: Int,
        currW: Int,
        now: Long
    ): ResumeExperienceEntity = ResumeExperienceEntity(
        id = id.ifBlank { "${userId}_${offerId}_$jStart" },
        userId = userId,
        offerId = offerId,
        officeName = officeName,
        city = city,
        jobStartWeekIndex = jStart,
        lastUpdatedWeekIndex = currW,
        startMonthYear = startMonthYear,
        endMonthYear = endMonthYear,
        durationWeeks = durationWeeks,
        status = status,
        capitalManagedUsd = capitalManagedUsd,
        finalFundValueUsd = finalFundValueUsd,
        targetReturnPct = targetReturnPct,
        annualReturnPct = annualReturnPct,
        worstFall6mPct = worstFall6mPct,
        maxFallLimitPct = maxFallLimitPct,
        objectivesMet = objectivesMet,
        objectivesTotal = objectivesTotal,
        boardMeetingsSurvived = boardMeetingsSurvived,
        assetClassesTradedJson = JSONArray(assetClassesTraded).toString(),
        updatedAtEpochMs = now
    )

    private fun ResumeExperienceEntity.toCareerJobEntry(): CareerJobEntry {
        val arr = runCatching { JSONArray(assetClassesTradedJson) }.getOrNull() ?: JSONArray()
        val skills = (0 until arr.length()).map { arr.getString(it) }
        return CareerJobEntry(
            id = id,
            offerId = offerId,
            officeName = officeName,
            city = city,
            startMonthYear = startMonthYear,
            endMonthYear = endMonthYear,
            durationWeeks = durationWeeks,
            status = status,
            capitalManagedUsd = capitalManagedUsd,
            finalFundValueUsd = finalFundValueUsd,
            targetReturnPct = targetReturnPct,
            annualReturnPct = annualReturnPct,
            worstFall6mPct = worstFall6mPct,
            maxFallLimitPct = maxFallLimitPct,
            objectivesMet = objectivesMet,
            objectivesTotal = objectivesTotal,
            boardMeetingsSurvived = boardMeetingsSurvived,
            assetClassesTraded = skills
        )
    }

    fun getCareerSkills(): List<String> {
        val fromHistory = careerHistory.flatMap { it.assetClassesTraded }
        val fromActive = trades.mapNotNull { t -> marketRepository.getInstrument(t.instrumentId)?.assetClass?.label }
        val base = (fromHistory + fromActive).distinct().toMutableList()
        if (careerHistory.isNotEmpty() || base.isNotEmpty()) {
            base.add("Risk control")
        }
        return base.distinct()
    }

    private fun serializeCareerHistory(list: List<CareerJobEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("offerId", e.offerId)
                put("officeName", e.officeName)
                put("city", e.city)
                put("startMonthYear", e.startMonthYear)
                put("endMonthYear", e.endMonthYear)
                put("durationWeeks", e.durationWeeks)
                put("status", e.status)
                put("capitalManagedUsd", e.capitalManagedUsd)
                put("finalFundValueUsd", e.finalFundValueUsd)
                put("targetReturnPct", e.targetReturnPct)
                put("annualReturnPct", e.annualReturnPct)
                put("worstFall6mPct", e.worstFall6mPct)
                put("maxFallLimitPct", e.maxFallLimitPct)
                put("objectivesMet", e.objectivesMet)
                put("objectivesTotal", e.objectivesTotal)
                put("boardMeetingsSurvived", e.boardMeetingsSurvived)
                put("assetClassesTraded", JSONArray(e.assetClassesTraded))
            })
        }
        return arr.toString()
    }

    private fun parseCareerHistory(json: String): List<CareerJobEntry> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val skillsArr = o.optJSONArray("assetClassesTraded") ?: JSONArray()
                val skills = (0 until skillsArr.length()).map { j -> skillsArr.getString(j) }
                CareerJobEntry(
                    id = o.optString("id", ""),
                    offerId = o.optString("offerId", ""),
                    officeName = o.optString("officeName", "Family Office"),
                    city = o.optString("city", ""),
                    startMonthYear = o.optString("startMonthYear", "Jan 2020"),
                    endMonthYear = o.optString("endMonthYear", "Jan 2020"),
                    durationWeeks = o.optInt("durationWeeks", 1),
                    status = o.optString("status", "Completed"),
                    capitalManagedUsd = o.optDouble("capitalManagedUsd", 0.0),
                    finalFundValueUsd = o.optDouble("finalFundValueUsd", 0.0),
                    targetReturnPct = o.optDouble("targetReturnPct", 10.0),
                    annualReturnPct = o.optDouble("annualReturnPct", 0.0),
                    worstFall6mPct = o.optDouble("worstFall6mPct", 0.0),
                    maxFallLimitPct = o.optDouble("maxFallLimitPct", 12.0),
                    objectivesMet = o.optInt("objectivesMet", 0),
                    objectivesTotal = o.optInt("objectivesTotal", 5),
                    boardMeetingsSurvived = o.optInt("boardMeetingsSurvived", 0),
                    assetClassesTraded = skills
                )
            }
        }.getOrDefault(emptyList())
    }

    class Factory(
        private val marketRepository: MarketDataRepository,
        private val objectiveRepository: ObjectiveRepository? = null,
        private val gameSaveDao: GameSaveDao? = null,
        private val jobOfferDao: JobOfferDao? = null,
        private val firebaseUserSync: FirebaseUserSync? = null,
        private val userProfileDao: UserProfileDao? = null,
        private val reviewPromptManager: ReviewPromptManager? = null,
        private val resumeDao: ResumeDao? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(
                marketRepository = marketRepository,
                objectiveRepository = objectiveRepository,
                gameSaveDao = gameSaveDao,
                jobOfferDao = jobOfferDao,
                firebaseUserSync = firebaseUserSync,
                userProfileDao = userProfileDao,
                reviewPromptManager = reviewPromptManager,
                resumeDao = resumeDao
            ) as T
        }
    }

    companion object {
        fun formatMillions(usd: Double): String {
            val m = usd / 1_000_000.0
            return String.format(Locale.US, "$%.2fM", m)
        }

        fun formatCurrency(usd: Double): String {
            val absVal = kotlin.math.abs(usd)
            return when {
                absVal >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", usd / 1_000_000.0)
                else -> String.format(Locale.US, "$%,.0f", usd)
            }
        }

        fun countryFlag(country: String): String = when (country.uppercase()) {
            "US" -> "🇺🇸"
            "UK" -> "🇬🇧"
            "INDIA" -> "🇮🇳"
            "CHINA" -> "🇨🇳"
            "GERMANY" -> "🇩🇪"
            "AUSTRALIA" -> "🇦🇺"
            "SINGAPORE" -> "🇸🇬"
            else -> "🌐"
        }
    }
}
