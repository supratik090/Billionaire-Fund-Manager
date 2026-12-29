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
    OPTIONS("Options"),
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
    val reason: String,
    val advisorEmployeeId: String? = null,
    val advisorInitials: String? = null
)

data class HomeTurnSnapshot(
    val weekIndex: Int,
    val fundValueUsd: Double,
    val startFundValueUsd: Double = 0.0,
    val fundDeltaUsd: Double = 0.0,
    val fundDeltaPct: Double = 0.0,
    val cashUsd: Double,
    val returnUsd: Double,
    val toGoUsd: Double,
    val allocations: Map<AssetClassType, Double>,
    val classTotalsUsd: Map<AssetClassType, Double>,
    val careerEarningsUsd: Double,
    val salaryEarnedUsd: Double,
    val bonusEarnedUsd: Double,
    val projectedBonusUsd: Double
)

data class AssetPriceForecastItem(
    val weeksAhead: Int,
    val isUnlocked: Boolean,
    val requiredLevel: Int,
    val projectedPriceUsd: Double?,
    val projectedChangePct: Double?,
    val accuracyPct: Int
)

data class YearEndBonusState(
    val completedYear: Int,
    val officeName: String,
    val startFundValueUsd: Double,
    val endFundValueUsd: Double,
    val targetFundValueUsd: Double,
    val targetReturnPct: Double,
    val actualReturnPct: Double,
    val excessProfitUsd: Double,
    val bonusRatePct: Double,
    val bonusEarnedUsd: Double,
    val totalSalaryToDateUsd: Double,
    val totalCareerEarningsUsd: Double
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
    val detailedExplanation: String = "",
    val advisorEmployeeId: String? = null,
    val advisorInitials: String? = null
)

data class PendingOrder(
    val id: String,
    val instrument: MarketInstrument,
    val type: TradeType,
    val units: Long,
    val estimatedPriceUsd: Double,
    val remainingWeeks: Int = 1,
    val exitTimelineWeeks: Int? = null,
    val advisorEmployeeId: String? = null
)

data class ExecutedOrderSummary(
    val type: TradeType,
    val label: String,
    val amountUsd: Double,
    val isFailed: Boolean = false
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

data class QuarterlyPerformerItem(
    val name: String,
    val pnlUsd: Double,
    val pnlPct: Double
)

data class QuarterlyEventItem(
    val title: String,
    val subtitle: String,
    val amountUsd: Double
)

enum class GameDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

data class QuarterlyReportState(
    val quarterLabel: String,
    val officeAndPeriod: String,
    val startValueUsd: Double,
    val investmentPnlUsd: Double,
    val investmentPnlPct: Double,
    val moneyAddedAndWithdrawnUsd: Double,
    val endValueUsd: Double,
    val weeklyValues: List<Float>,
    val maxDrawdownPct: Double,
    val maxDrawdownLimitPct: Double,
    val targetDuePct: Double,
    val metQuarterTarget: Boolean,
    val highlights: List<String>,
    val topPerformer: QuarterlyPerformerItem?,
    val worstPerformer: QuarterlyPerformerItem?,
    val pnlBySource: List<Pair<String, Double>>,
    val eventsThisQuarter: List<QuarterlyEventItem>,
    val marketEnvironmentLabel: String = "Easy"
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

data class AssetMovementItem(
    val instrumentId: String,
    val name: String,
    val country: String,
    val changePct: Double,
    val currentPriceUsd: Double,
    val isShort: Boolean = false
)

data class WeekSummary(
    val weekNumber: Int,
    val titleOverride: String? = null,
    val dateLabel: String,
    val executedOrders: List<ExecutedOrderSummary>,
    val incomeLines: List<IncomeLineItem>,
    val totalIncomeUsd: Double,
    val expenseLines: List<IncomeLineItem> = emptyList(),
    val totalExpensesUsd: Double = 0.0,
    val fundValueUsd: Double,
    val startFundValueUsd: Double = 0.0,
    val fundDeltaUsd: Double = 0.0,
    val fundDeltaPct: Double = 0.0,
    val cashUsd: Double,
    val boardConfidence: Int,
    val confidenceDelta: Int,
    val confidenceReasons: List<String>,
    val objectiveStatuses: List<ObjectiveStatusItem>,
    val boardAlertTitle: String? = null,
    val boardAlertDetails: List<String> = emptyList(),
    val portfolioRiskFlag: RiskFlag = RiskFlag.GREEN,
    val riskyWeightPct: Double = 0.0,
    val consecutiveRedRiskWeeks: Int = 0,
    val topMovers: List<AssetMovementItem> = emptyList(),
    val teamUpdates: List<String> = emptyList()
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
    val isShort: Boolean = false,
    val isRiskCovered: Boolean = true,
    val exitTargetWeekIndex: Int? = null,
    val optionType: OptionType? = null,
    val underlyingId: String? = null,
    val strikePriceUsd: Double = 0.0,
    val expiryWeekIndex: Int? = null,
    val impliedVol: Double = 0.25,
    val advisorEmployeeId: String? = null,
    val advisorLossCounted: Boolean = false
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

    var lastWeekSummary by mutableStateOf<WeekSummary?>(null)
        private set

    var lastQuarterlyReport by mutableStateOf<QuarterlyReportState?>(null)
        private set

    var lastBoardMeeting by mutableStateOf<BoardMeetingState?>(null)
        private set

    var yearEndBonusState by mutableStateOf<YearEndBonusState?>(null)
        private set

    private var isReopeningLastReport = false

    var salaryEarnedUsd by mutableStateOf(0.0)
        private set

    var targetEscalationPct by mutableStateOf(0.0)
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

    var quarterlyReportState by mutableStateOf<QuarterlyReportState?>(null)
        private set

    private var pendingBoardMeetingAfterQuarter: BoardMeetingState? = null
    private var quarterStartFundValueUsd = 0.0
    private var quarterCashFlowNetUsd = 0.0
    private var quarterIncomeUsd = 0.0
    private val quarterWeeklyValues = mutableListOf<Float>()
    private val quarterEventsLog = mutableListOf<QuarterlyEventItem>()
    private val quarterStartOpenPnlByInstrument = mutableMapOf<String, Double>()

    var activeRandomEvents by mutableStateOf<List<ActiveRandomEvent>>(emptyList())
        private set

    var pendingRandomEventModal by mutableStateOf<RandomEventModalState?>(null)
        private set

    private val queuedRandomEvents = ArrayDeque<RandomEventModalState>()

    var deferredGoodNewsCashDeltaUsd by mutableStateOf(0.0)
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

    var itLevel by mutableIntStateOf(1)
        private set

    var hiredTeam by mutableStateOf<List<HiredEmployee>>(emptyList())
        private set

    var teamApplicants by mutableStateOf<List<TeamApplicant>>(emptyList())
        private set

    var teamNotifications by mutableStateOf<List<TeamNotification>>(emptyList())
        private set

    var teamExpenseYtdUsd by mutableStateOf(0.0)
        private set

    var employeeBonusModal by mutableStateOf<EmployeeBonusModalState?>(null)
        private set

    var itTradeFailureModal by mutableStateOf<ItTradeFailureModalState?>(null)
        private set
    var employeeResignationModal by mutableStateOf<EmployeeResignationModalState?>(null)
        private set
    var topApplicantModal by mutableStateOf<TopApplicantModalState?>(null)
        private set
    var skillAllocationModal by mutableStateOf<SkillAllocationModalState?>(null)
        private set
    var boardLayoffModal by mutableStateOf<BoardLayoffModalState?>(null)
        private set

    private var cachedTeamRoster: List<RosterCandidateTemplate> = emptyList()
    private var itOutagesThisQuarter = 0
    private var attritionEventsThisYear = 0

    var consecutiveRedRiskWeeks by mutableIntStateOf(0)
        private set

    var researchRecommendations by mutableStateOf<List<ResearchRecommendation>>(emptyList())
        private set

    var positionRisks by mutableStateOf<List<PositionRiskAssessment>>(emptyList())
        private set

    var researchMessage by mutableStateOf<String?>(null)
        private set

    var riskLevel by mutableIntStateOf(1)
        private set

    var riskUpgradeMessage by mutableStateOf<String?>(null)
        private set

    var selectedRiskHorizonWeeks by mutableIntStateOf(2)
        private set

    var selectedResearchHorizonWeeks by mutableIntStateOf(2)
        private set

    var prevHomeSnapshot by mutableStateOf<HomeTurnSnapshot?>(null)
        private set

    var homeAnimResetEpoch by mutableIntStateOf(0)
        private set

    private val seenHomeAnimKeys = mutableSetOf<String>()

    fun homeAnimGameId(): String = "${activeUserId ?: "anon"}_${activeOffer?.id ?: "none"}"

    fun isHomeSectionSeen(key: String): Boolean = key in seenHomeAnimKeys

    fun markHomeSectionSeen(key: String) {
        seenHomeAnimKeys.add(key)
    }

    private fun captureHomeTurnSnapshot() {
        val fundVal = totalFundValueUsd()
        val toGo = (currentYearTargetValueUsd() - fundVal).coerceAtLeast(0.0)
        val classTotals = holdings.groupBy { it.assetClass }
            .mapValues { (_, list) -> list.sumOf { it.currentValueUsd } }
        prevHomeSnapshot = HomeTurnSnapshot(
            weekIndex = currentWeekIndex,
            fundValueUsd = fundVal,
            cashUsd = cashUsd,
            returnUsd = careerReturnUsd(),
            toGoUsd = toGo,
            allocations = allocationByClass(),
            classTotalsUsd = classTotals,
            careerEarningsUsd = totalCareerEarningsUsd(),
            salaryEarnedUsd = salaryEarnedUsd,
            bonusEarnedUsd = bonusEarnedUsd,
            projectedBonusUsd = projectedYearBonusUsd()
        )
    }

    private var peakFundValue6mUsd by mutableStateOf(0.0)
    private var maxDrawdown6mPct by mutableStateOf(0.0)
    private var hadRiskBreachThisMonth = false
    private var wasInDrawdownBreach = false
    private var wasInEmergencyLoss = false
    private var lastMeetingConfidence = 60
    private var lastMeetingMonthLabel = "January"
    private var lastRandomEventWeekIndex = -4
    private var lastRiskResearchOutageWeekIndex = 0
    private var quarterRandomEventCount = 0
    private var monthStartFundValueUsd = 100_000_000.0
    private var monthlyChecksSinceBoardMeeting = 0
    private val recentWeeklyFundValues = mutableListOf<Double>()
    private val pendingTeamTurnUpdates = mutableListOf<String>()
    private var annualTargetHitInYear = false
    private var wasAboveAnnualTargetLastWeek = false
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

    fun oneMonthAgoFundValueUsd(): Double? =
        if (recentWeeklyFundValues.size >= 5) recentWeeklyFundValues[recentWeeklyFundValues.size - 5] else null

    fun currentMonthGrowthUsd(): Double? =
        oneMonthAgoFundValueUsd()?.let { totalFundValueUsd() - it }

    fun currentMonthGrowthPct(): Double? =
        oneMonthAgoFundValueUsd()?.takeIf { it > 0.0 }?.let { ((totalFundValueUsd() - it) / it) * 100.0 }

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
            loadTeamRosterIfNeeded()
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
        targetEscalationPct = 0.0
        teamExpenseYtdUsd = 0.0
        itOutagesThisQuarter = 0
        attritionEventsThisYear = 0
        employeeBonusModal = null
        itTradeFailureModal = null
        employeeResignationModal = null
        topApplicantModal = null
        skillAllocationModal = null
        boardLayoffModal = null
        initializeStartingTeamAndApplicants()
        peakFundValue6mUsd = offer.fundSizeUsd.toDouble()
        maxDrawdown6mPct = 0.0
        hadRiskBreachThisMonth = false
        wasInDrawdownBreach = false
        wasInEmergencyLoss = false
        lastMeetingConfidence = 60
        lastMeetingMonthLabel = startD.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))
        lastRandomEventWeekIndex = currentWeekIndex - 4
        lastRiskResearchOutageWeekIndex = currentWeekIndex
        quarterRandomEventCount = 0
        monthStartFundValueUsd = offer.fundSizeUsd.toDouble()
        monthlyChecksSinceBoardMeeting = 0
        annualTargetHitInYear = false
        wasAboveAnnualTargetLastWeek = false
        starsAwardedInCurrentJob = 0
        boardMeetingsSurvivedInCurrentJob = 0
        cumulativeObjectivesMetInJob = 0
        cumulativeObjectivesTotalInJob = 0
        consecutiveRedRiskWeeks = 0
        assetEntropyMultipliers.clear()
        lastTradeEntropyPct = 0.0
        boardMeetingState = null
        quarterlyReportState = null
        pendingBoardMeetingAfterQuarter = null
        quarterStartFundValueUsd = offer.fundSizeUsd.toDouble()
        quarterCashFlowNetUsd = 0.0
        quarterIncomeUsd = 0.0
        quarterWeeklyValues.clear()
        quarterWeeklyValues.add(offer.fundSizeUsd.toFloat())
        recentWeeklyFundValues.clear()
        recentWeeklyFundValues.add(offer.fundSizeUsd.toDouble())
        quarterEventsLog.clear()
        quarterStartOpenPnlByInstrument.clear()
        activeRandomEvents = emptyList()
        pendingRandomEventModal = null
        queuedRandomEvents.clear()
        deferredGoodNewsCashDeltaUsd = 0.0
        starEarnedModal = null
        holdings = emptyList()
        trades = emptyList()
        pendingOrders = emptyList()
        latestWeekSummary = null
        lastWeekSummary = null
        lastQuarterlyReport = null
        lastBoardMeeting = null
        yearEndBonusState = null
        isReopeningLastReport = false
        gameEndState = null
        researchLevel = 1
        researchMessage = null
        riskLevel = 1
        riskUpgradeMessage = null
        selectedRiskHorizonWeeks = 2
        selectedResearchHorizonWeeks = 2
        seenHomeAnimKeys.clear()
        homeAnimResetEpoch += 1
        val startCap = offer.fundSizeUsd.toDouble()
        prevHomeSnapshot = HomeTurnSnapshot(
            weekIndex = currentWeekIndex,
            fundValueUsd = startCap,
            cashUsd = startCap,
            returnUsd = 0.0,
            toGoUsd = (currentYearTargetValueUsd() - startCap).coerceAtLeast(0.0),
            allocations = emptyMap(),
            classTotalsUsd = emptyMap(),
            careerEarningsUsd = careerBaseEarningsUsd,
            salaryEarnedUsd = 0.0,
            bonusEarnedUsd = 0.0,
            projectedBonusUsd = 0.0
        )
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
            val hasPriorJobs = careerHistory.any { it.status != "In progress" }
            if (!hasPriorJobs && careerBaseEarningsUsd > 0.0) {
                careerBaseEarningsUsd = 0.0
                userProfileDao?.updateCareerEarnings(userId, 0.0, System.currentTimeMillis())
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
                .filterNot { com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(it.userId, it.playerName) }
            val uid = activeUserId
            val isTest = com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(uid, activePlayerName)
            val localTotal = careerBaseEarningsUsd + (
                savedGamePreview?.let { it.salaryEarnedUsd + it.bonusEarnedUsd }
                    ?: (salaryEarnedUsd + bonusEarnedUsd)
                )
            val merged = if (uid != null && !isTest && remote.none { it.userId == uid }) {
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
            put("lastRiskResearchOutageWeekIndex", lastRiskResearchOutageWeekIndex)
            put("quarterRandomEventCount", quarterRandomEventCount)
            put("monthStartFundValueUsd", monthStartFundValueUsd)
            put("monthlyChecksSinceBoardMeeting", monthlyChecksSinceBoardMeeting)
            put("recentWeeklyFundValues", JSONArray().apply { recentWeeklyFundValues.forEach { put(it) } })
            put("annualTargetHitInYear", annualTargetHitInYear)
            put("wasAboveAnnualTargetLastWeek", wasAboveAnnualTargetLastWeek)
            put("starsAwardedInCurrentJob", starsAwardedInCurrentJob)
            put("jobStartWeekIndex", jobStartWeekIndex)
            put("boardMeetingsSurvivedInCurrentJob", boardMeetingsSurvivedInCurrentJob)
            put("cumulativeObjectivesMetInJob", cumulativeObjectivesMetInJob)
            put("cumulativeObjectivesTotalInJob", cumulativeObjectivesTotalInJob)
            put("consecutiveRedRiskWeeks", consecutiveRedRiskWeeks)
            put("quarterStartFundValueUsd", quarterStartFundValueUsd)
            put("quarterCashFlowNetUsd", quarterCashFlowNetUsd)
            put("quarterIncomeUsd", quarterIncomeUsd)
            put("researchLevel", researchLevel)
            put("riskLevel", riskLevel)
            put("itLevel", itLevel)
            put("teamExpenseYtdUsd", teamExpenseYtdUsd)
            put("itOutagesThisQuarter", itOutagesThisQuarter)
            put("attritionEventsThisYear", attritionEventsThisYear)
            put("targetEscalationPct", targetEscalationPct)
            put("hiredTeam", JSONArray().apply {
                hiredTeam.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("name", e.name)
                        put("gender", e.gender)
                        put("team", e.team.name)
                        put("tier", e.tier)
                        put("skillProgress", e.skillProgress)
                        put("annualSalaryUsd", e.annualSalaryUsd)
                        if (e.noticeWeeksRemaining != null) put("noticeWeeksRemaining", e.noticeWeeksRemaining)
                        if (e.noticeReason != null) put("noticeReason", e.noticeReason)
                        if (e.joiningWeeksRemaining != null) put("joiningWeeksRemaining", e.joiningWeeksRemaining)
                        put("raiseAskPct", e.raiseAskPct)
                        put("yearSkillGained", e.yearSkillGained)
                        put("severanceOnExit", e.severanceOnExit)
                        put("weeksWorked", e.weeksWorked)
                        put("advisedTradesCount", e.advisedTradesCount)
                        put("itFailuresCount", e.itFailuresCount)
                    })
                }
            })
            put("teamApplicants", JSONArray().apply {
                teamApplicants.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("gender", a.gender)
                        put("team", a.team.name)
                        put("tier", a.tier)
                        put("skill", a.skill)
                        put("annualSalaryUsd", a.annualSalaryUsd)
                        put("weeksRemaining", a.weeksRemaining)
                    })
                }
            })
            put("teamNotifications", JSONArray().apply {
                teamNotifications.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("message", n.message)
                        if (n.employeeId != null) put("employeeId", n.employeeId)
                        put("isPoachOffer", n.isPoachOffer)
                        put("raisePct", n.raisePct)
                    })
                }
            })
            put("holdings", JSONArray().apply {
                holdings.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("units", h.units)
                        put("avgCostUsd", h.avgCostUsd)
                        put("isShort", h.isShort)
                        put("isRiskCovered", h.isRiskCovered)
                        put("realizedPnlUsd", h.realizedPnlUsd)
                        if (h.exitTargetWeekIndex != null) {
                            put("exitTargetWeekIndex", h.exitTargetWeekIndex)
                        }
                        if (h.advisorEmployeeId != null) {
                            put("advisorEmployeeId", h.advisorEmployeeId)
                        }
                        put("advisorLossCounted", h.advisorLossCounted)
                        if (h.optionType != null && h.underlyingId != null && h.expiryWeekIndex != null) {
                            put("optionType", h.optionType.name)
                            put("underlyingId", h.underlyingId)
                            put("strikePriceUsd", h.strikePriceUsd)
                            put("expiryWeekIndex", h.expiryWeekIndex)
                            put("impliedVol", h.impliedVol)
                        }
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
                        if (o.exitTimelineWeeks != null) {
                            put("exitTimelineWeeks", o.exitTimelineWeeks)
                        }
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
            put("quarterStartOpenPnl", JSONObject().apply {
                quarterStartOpenPnlByInstrument.forEach { (id, pnl) -> put(id, pnl) }
            })
            lastQuarterlyReport?.let { put("lastQuarterlyReport", quarterlyReportToJson(it)) }
            lastBoardMeeting?.let { put("lastBoardMeeting", boardMeetingToJson(it)) }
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
            lastRiskResearchOutageWeekIndex = root.optInt("lastRiskResearchOutageWeekIndex", currentWeekIndex)
            quarterRandomEventCount = root.optInt("quarterRandomEventCount", 0)
            monthStartFundValueUsd = root.optDouble("monthStartFundValueUsd", offer.fundSizeUsd.toDouble())
            monthlyChecksSinceBoardMeeting = root.optInt("monthlyChecksSinceBoardMeeting", 0)
            recentWeeklyFundValues.clear()
            val rwArr = root.optJSONArray("recentWeeklyFundValues")
            if (rwArr != null) {
                for (i in 0 until rwArr.length()) {
                    recentWeeklyFundValues.add(rwArr.getDouble(i))
                }
            } else if (quarterWeeklyValues.size >= 5) {
                recentWeeklyFundValues.addAll(quarterWeeklyValues.takeLast(5).map { it.toDouble() })
            }
            if (recentWeeklyFundValues.isEmpty()) {
                recentWeeklyFundValues.add(totalFundValueUsd())
            }
            annualTargetHitInYear = root.optBoolean("annualTargetHitInYear", false)
            wasAboveAnnualTargetLastWeek = root.optBoolean("wasAboveAnnualTargetLastWeek", false)
            jobStartWeekIndex = root.optInt("jobStartWeekIndex", 0)
            boardMeetingsSurvivedInCurrentJob = root.optInt("boardMeetingsSurvivedInCurrentJob", 0)
            cumulativeObjectivesMetInJob = root.optInt("cumulativeObjectivesMetInJob", 0)
            cumulativeObjectivesTotalInJob = root.optInt("cumulativeObjectivesTotalInJob", 0)
            starsAwardedInCurrentJob = root.optInt("starsAwardedInCurrentJob", (currentWeekIndex - jobStartWeekIndex).coerceAtLeast(0) / 104)
            consecutiveRedRiskWeeks = root.optInt("consecutiveRedRiskWeeks", 0)
            researchLevel = root.optInt("researchLevel", 1)
            riskLevel = root.optInt("riskLevel", 1)
            itLevel = root.optInt("itLevel", 1)
            teamExpenseYtdUsd = root.optDouble("teamExpenseYtdUsd", 0.0)
            itOutagesThisQuarter = root.optInt("itOutagesThisQuarter", 0)
            attritionEventsThisYear = root.optInt("attritionEventsThisYear", 0)
            targetEscalationPct = root.optDouble("targetEscalationPct", 0.0)
            val htArr = root.optJSONArray("hiredTeam")
            if (htArr != null && htArr.length() > 0) {
                hiredTeam = (0 until htArr.length()).mapNotNull { i ->
                    val o = htArr.getJSONObject(i)
                    val dept = TeamDepartment.entries.firstOrNull { it.name == o.optString("team") } ?: return@mapNotNull null
                    HiredEmployee(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        gender = o.optString("gender", "M"),
                        team = dept,
                        tier = o.optString("tier", "Mid"),
                        skillProgress = o.optDouble("skillProgress", 55.0),
                        annualSalaryUsd = o.optLong("annualSalaryUsd", 75_000L),
                        noticeWeeksRemaining = if (o.has("noticeWeeksRemaining")) o.optInt("noticeWeeksRemaining") else null,
                        noticeReason = if (o.has("noticeReason")) o.optString("noticeReason") else null,
                        joiningWeeksRemaining = if (o.has("joiningWeeksRemaining")) o.optInt("joiningWeeksRemaining") else null,
                        raiseAskPct = o.optInt("raiseAskPct", 0),
                        yearSkillGained = o.optDouble("yearSkillGained", 0.0),
                        severanceOnExit = o.optBoolean("severanceOnExit", false),
                        weeksWorked = o.optInt("weeksWorked", if (o.has("joiningWeeksRemaining")) 0 else currentWeekIndex.coerceAtLeast(1)),
                        advisedTradesCount = o.optInt("advisedTradesCount", 0),
                        itFailuresCount = o.optInt("itFailuresCount", 0)
                    )
                }
                val taArr = root.optJSONArray("teamApplicants") ?: JSONArray()
                teamApplicants = (0 until taArr.length()).mapNotNull { i ->
                    val o = taArr.getJSONObject(i)
                    val dept = TeamDepartment.entries.firstOrNull { it.name == o.optString("team") } ?: return@mapNotNull null
                    TeamApplicant(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        gender = o.optString("gender", "M"),
                        team = dept,
                        tier = o.optString("tier", "Junior"),
                        skill = o.optInt("skill", 55),
                        annualSalaryUsd = o.optLong("annualSalaryUsd", 75_000L),
                        weeksRemaining = o.optInt("weeksRemaining", 3)
                    )
                }
                val tnArr = root.optJSONArray("teamNotifications") ?: JSONArray()
                teamNotifications = (0 until tnArr.length()).map { i ->
                    val o = tnArr.getJSONObject(i)
                    TeamNotification(
                        id = o.getString("id"),
                        message = o.getString("message"),
                        employeeId = if (o.has("employeeId")) o.optString("employeeId") else null,
                        isPoachOffer = o.optBoolean("isPoachOffer", false),
                        raisePct = o.optInt("raisePct", 0)
                    )
                }
                if (TeamDepartment.entries.any { dept -> teamApplicants.none { it.team == dept } }) {
                    refreshApplicantPoolForWeek(forceFill = false)
                }
                recalculateTeamLevels(rebalanceRisk = false)
            } else {
                initializeStartingTeamAndApplicants()
            }
            riskUpgradeMessage = null
            selectedRiskHorizonWeeks = lookaheadWeeksForLevel(riskLevel)
            selectedResearchHorizonWeeks = lookaheadWeeksForLevel(researchLevel)

            val hArr = root.optJSONArray("holdings") ?: JSONArray()
            holdings = (0 until hArr.length()).mapNotNull { i ->
                val o = hArr.getJSONObject(i)
                val id = o.getString("id")
                val units = o.getLong("units")
                val avg = o.getDouble("avgCostUsd")
                val isShort = o.optBoolean("isShort", false)
                val isRiskCovered = o.optBoolean("isRiskCovered", true)
                val real = o.optDouble("realizedPnlUsd", 0.0)
                if (o.has("optionType") && o.has("underlyingId")) {
                    val optType = OptionType.entries.firstOrNull { it.name == o.optString("optionType") }
                        ?: return@mapNotNull null
                    val uId = o.getString("underlyingId")
                    val underlying = marketRepository.getInstrument(uId) ?: return@mapNotNull null
                    val strike = o.optDouble("strikePriceUsd", 0.0)
                    val expWeek = o.optInt("expiryWeekIndex", currentWeekIndex + 5)
                    val vol = o.optDouble("impliedVol", 0.25)
                    val nowPrice = optionContractPrice(uId, optType, strike, (expWeek - currentWeekIndex).coerceAtLeast(0), vol)
                    HoldingItem(
                        id = id,
                        name = "${underlying.name} ${optType.label} (Exp W$expWeek)",
                        subtitle = underlying.country,
                        country = underlying.country,
                        assetClass = AssetClassType.OPTIONS,
                        units = units,
                        avgCostUsd = avg,
                        currentPriceUsd = nowPrice,
                        realizedPnlUsd = real,
                        sparkline = listOf(avg.toFloat(), nowPrice.toFloat()),
                        isShort = false,
                        isRiskCovered = isRiskCovered,
                        exitTargetWeekIndex = expWeek,
                        optionType = optType,
                        underlyingId = uId,
                        strikePriceUsd = strike,
                        expiryWeekIndex = expWeek,
                        impliedVol = vol,
                        advisorEmployeeId = if (o.has("advisorEmployeeId")) o.optString("advisorEmployeeId") else null,
                        advisorLossCounted = o.optBoolean("advisorLossCounted", false)
                    )
                } else {
                    val inst = marketRepository.getInstrument(id) ?: return@mapNotNull null
                    val nowPrice = currentPriceFor(id)
                    HoldingItem(
                        id = id,
                        name = if (isShort) "${inst.name} (Short)" else inst.name,
                        subtitle = inst.country,
                        country = inst.country,
                        assetClass = inst.assetClass,
                        units = units,
                        avgCostUsd = avg,
                        currentPriceUsd = nowPrice,
                        realizedPnlUsd = real,
                        sparkline = emptyList(),
                        isShort = isShort,
                        isRiskCovered = isRiskCovered,
                        exitTargetWeekIndex = if (o.has("exitTargetWeekIndex")) o.optInt("exitTargetWeekIndex") else null,
                        advisorEmployeeId = if (o.has("advisorEmployeeId")) o.optString("advisorEmployeeId") else null,
                        advisorLossCounted = o.optBoolean("advisorLossCounted", false)
                    )
                }
            }

            val pArr = root.optJSONArray("pendingOrders") ?: JSONArray()
            pendingOrders = (0 until pArr.length()).mapNotNull { i ->
                val o = pArr.getJSONObject(i)
                val instId = o.getString("instrumentId")
                val inst = marketRepository.getInstrument(instId)
                    ?: resolveOptionInstrumentById(instId)
                    ?: return@mapNotNull null
                PendingOrder(
                    id = o.getString("id"),
                    instrument = inst,
                    type = TradeType.valueOf(o.getString("type")),
                    units = o.getLong("units"),
                    estimatedPriceUsd = o.getDouble("estimatedPriceUsd"),
                    remainingWeeks = o.optInt("remainingWeeks", 1),
                    exitTimelineWeeks = if (o.has("exitTimelineWeeks")) o.optInt("exitTimelineWeeks") else null,
                    advisorEmployeeId = if (o.has("advisorEmployeeId")) o.optString("advisorEmployeeId") else null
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
            lastWeekSummary = null
            lastQuarterlyReport = jsonToQuarterlyReport(root.optJSONObject("lastQuarterlyReport"))
            lastBoardMeeting = jsonToBoardMeeting(root.optJSONObject("lastBoardMeeting"))
            isReopeningLastReport = false
            yearEndBonusState = null
            gameEndState = null
            boardMeetingState = null
            quarterlyReportState = null
            pendingBoardMeetingAfterQuarter = null
            val defaultQStart = lastQuarterlyReport?.endValueUsd ?: offer.fundSizeUsd.toDouble()
            quarterStartFundValueUsd = root.optDouble("quarterStartFundValueUsd", defaultQStart)
            quarterCashFlowNetUsd = root.optDouble("quarterCashFlowNetUsd", 0.0)
            quarterIncomeUsd = root.optDouble("quarterIncomeUsd", 0.0)
            quarterStartOpenPnlByInstrument.clear()
            val qOpenObj = root.optJSONObject("quarterStartOpenPnl")
            if (qOpenObj != null) {
                qOpenObj.keys().forEach { key ->
                    quarterStartOpenPnlByInstrument[key] = qOpenObj.getDouble(key)
                }
            }
        quarterIncomeUsd = 0.0
        quarterWeeklyValues.clear()
        quarterWeeklyValues.add(offer.fundSizeUsd.toFloat())
        recentWeeklyFundValues.clear()
        recentWeeklyFundValues.add(offer.fundSizeUsd.toDouble())
        quarterEventsLog.clear()
        quarterStartOpenPnlByInstrument.clear()
            pendingRandomEventModal = null
            queuedRandomEvents.clear()
            deferredGoodNewsCashDeltaUsd = 0.0
        queuedRandomEvents.clear()
        deferredGoodNewsCashDeltaUsd = 0.0
            researchMessage = null
            if (isResearchHiringFrozen() && researchLevel > 3) {
                researchLevel = 3
                selectedResearchHorizonWeeks = selectedResearchHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(researchLevel))
            }
            if (isRiskHiringFrozen() && riskLevel > 3) {
                riskLevel = 3
                selectedRiskHorizonWeeks = selectedRiskHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(riskLevel))
            }
            refreshHoldingsMarkToMarket()
            refreshRiskAndResearch()
            seenHomeAnimKeys.clear()
            homeAnimResetEpoch += 1
            prevHomeSnapshot = HomeTurnSnapshot(
                weekIndex = currentWeekIndex,
                fundValueUsd = startCapitalUsd,
                cashUsd = startCapitalUsd,
                returnUsd = 0.0,
                toGoUsd = (currentYearTargetValueUsd() - startCapitalUsd).coerceAtLeast(0.0),
                allocations = emptyMap(),
                classTotalsUsd = emptyMap(),
                careerEarningsUsd = careerBaseEarningsUsd,
                salaryEarnedUsd = 0.0,
                bonusEarnedUsd = 0.0,
                projectedBonusUsd = 0.0
            )
            onReady()
        }
    }

    fun isResearchHiringFrozen(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.KEY_PERSON_DEPARTURE && it.template.upgradeTarget == "RESEARCH" && it.remainingWeeks > 0 }

    fun researchHiringFreezeWeeksLeft(): Int =
        activeRandomEvents.firstOrNull { it.template.kind == RandomEventKind.KEY_PERSON_DEPARTURE && it.template.upgradeTarget == "RESEARCH" }?.remainingWeeks ?: 0

    fun isRiskHiringFrozen(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.KEY_PERSON_DEPARTURE && it.template.upgradeTarget == "RISK" && it.remainingWeeks > 0 }

    fun riskHiringFreezeWeeksLeft(): Int =
        activeRandomEvents.firstOrNull { it.template.kind == RandomEventKind.KEY_PERSON_DEPARTURE && it.template.upgradeTarget == "RISK" }?.remainingWeeks ?: 0

    private fun upgradeCostBaseUsd(): Double =
        (activeOffer?.fundSizeUsd?.toDouble() ?: startCapitalUsd).coerceAtLeast(0.0)

    fun researchUpgradeCostUsd(): Double = upgradeCostBaseUsd() * 0.001

    fun upgradeResearch(): String? {
        if (isResearchHiringFrozen()) {
            return "Hiring freeze: new Research hire can join in ${researchHiringFreezeWeeksLeft()}w."
        }
        if (researchLevel >= 5) return "Research team is already at max Level 5."
        val cost = researchUpgradeCostUsd()
        if (cost > availableMarginCashUsd()) return "Insufficient cash for upgrade (${formatCurrency(cost)} needed)."
        cashUsd -= cost
        researchLevel += 1
        selectedResearchHorizonWeeks = lookaheadWeeksForLevel(researchLevel)
        researchMessage = "Upgraded Research Team to Level $researchLevel (${formatCurrency(cost)})."
        refreshRiskAndResearch()
        persistCurrentGame()
        return null
    }

    fun clearResearchMessage() {
        researchMessage = null
    }

    private fun loadTeamRosterIfNeeded() {
        if (cachedTeamRoster.isNotEmpty()) return
        try {
            val raw = marketRepository.loadTeamRosterJson()
            val arr = JSONArray(raw)
            val list = mutableListOf<RosterCandidateTemplate>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val dept = TeamDepartment.entries.firstOrNull { it.name == o.getString("team") } ?: continue
                list.add(
                    RosterCandidateTemplate(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        gender = o.getString("gender"),
                        team = dept,
                        tier = o.getString("tier"),
                        baseSkill = o.getInt("skill"),
                        salaryUsd = o.getLong("salaryUsd")
                    )
                )
            }
            cachedTeamRoster = list
        } catch (_: Exception) {
            cachedTeamRoster = emptyList()
        }
    }

    fun teamLevelForSkill(combinedSkill: Int): Int = when {
        combinedSkill >= 180 -> 5
        combinedSkill >= 170 -> 4
        combinedSkill >= 150 -> 3
        combinedSkill >= 120 -> 2
        else -> 1
    }

    fun teamMembersFor(dept: TeamDepartment): List<HiredEmployee> =
        hiredTeam.filter { it.team == dept }

    fun initialsForEmployee(name: String): String =
        name.trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "TM" }

    private fun advisorFor(dept: TeamDepartment, key: String): HiredEmployee? {
        val active = teamMembersFor(dept).filter { it.joiningWeeksRemaining == null }
        if (active.isEmpty()) return null
        val idx = kotlin.math.abs(key.hashCode()) % active.size
        return active[idx]
    }

    fun teamCombinedSkill(dept: TeamDepartment): Int =
        teamMembersFor(dept).filter { it.joiningWeeksRemaining == null }.sumOf { it.skill }

    fun teamLevelFor(dept: TeamDepartment): Int = when (dept) {
        TeamDepartment.RISK -> riskLevel
        TeamDepartment.RESEARCH -> researchLevel
        TeamDepartment.IT -> itLevel
    }

    private fun recalculateTeamLevels(rebalanceRisk: Boolean = true) {
        val prevRisk = riskLevel
        val prevResearch = researchLevel
        val prevIt = itLevel
        riskLevel = teamLevelForSkill(teamCombinedSkill(TeamDepartment.RISK))
        researchLevel = teamLevelForSkill(teamCombinedSkill(TeamDepartment.RESEARCH))
        itLevel = teamLevelForSkill(teamCombinedSkill(TeamDepartment.IT))
        if (riskLevel != prevRisk) {
            selectedRiskHorizonWeeks = lookaheadWeeksForLevel(riskLevel)
            if (rebalanceRisk) {
                val msg = "Risk team level changed: Lv $prevRisk → Lv $riskLevel"
                pendingTeamTurnUpdates.add(msg)
                quarterEventsLog.add(QuarterlyEventItem("Risk team level", "${currentFullDateLabel()} · Lv $prevRisk → Lv $riskLevel", 0.0))
            }
        }
        if (researchLevel != prevResearch) {
            selectedResearchHorizonWeeks = lookaheadWeeksForLevel(researchLevel)
            if (rebalanceRisk) {
                val msg = "Research team level changed: Lv $prevResearch → Lv $researchLevel"
                pendingTeamTurnUpdates.add(msg)
                quarterEventsLog.add(QuarterlyEventItem("Research team level", "${currentFullDateLabel()} · Lv $prevResearch → Lv $researchLevel", 0.0))
            }
        }
        if (itLevel != prevIt && rebalanceRisk) {
            val msg = "IT team level changed: Lv $prevIt → Lv $itLevel"
            pendingTeamTurnUpdates.add(msg)
            quarterEventsLog.add(QuarterlyEventItem("IT team level", "${currentFullDateLabel()} · Lv $prevIt → Lv $itLevel", 0.0))
        }
        if (rebalanceRisk && (riskLevel != prevRisk || prevIt != itLevel)) {
            rebalanceRiskCoverage()
        }
    }

    private fun initializeStartingTeamAndApplicants() {
        loadTeamRosterIfNeeded()
        val starters = TeamDepartment.entries.mapNotNull { dept ->
            val pool = cachedTeamRoster.filter { it.team == dept && it.baseSkill in 52..60 }
            val pick = pool.firstOrNull() ?: cachedTeamRoster.firstOrNull { it.team == dept }
            pick?.let {
                HiredEmployee(
                    id = it.id,
                    name = it.name,
                    gender = it.gender,
                    team = it.team,
                    tier = it.tier,
                    skillProgress = it.baseSkill.toDouble(),
                    annualSalaryUsd = it.salaryUsd
                )
            }
        }
        hiredTeam = starters
        teamNotifications = emptyList()
        teamApplicants = emptyList()
        refreshApplicantPoolForWeek(forceFill = true)
        recalculateTeamLevels(rebalanceRisk = false)
    }

    private fun refreshApplicantPoolForWeek(forceFill: Boolean = false) {
        loadTeamRosterIfNeeded()
        val aged = if (forceFill) {
            teamApplicants
        } else {
            teamApplicants.mapNotNull { app ->
                val nextW = app.weeksRemaining - 1
                if (nextW <= 0) null else app.copy(weeksRemaining = nextW)
            }
        }.toMutableList()

        val hiredIds = hiredTeam.map { it.id }.toSet()
        val existingIds = aged.map { it.id }.toSet()
        val maxSkillAllowed = if (currentWeekIndex < 40) 75 else 100
        val availablePool = cachedTeamRoster.filter {
            it.id !in hiredIds &&
                it.id !in existingIds &&
                it.baseSkill in 50..maxSkillAllowed
        }.shuffled()

        val prevMaxByDept = TeamDepartment.entries.associateWith { dept ->
            teamApplicants.filter { it.team == dept }.maxOfOrNull { it.skill } ?: 0
        }
        val targetCount = if (forceFill) 7 else (aged.size + kotlin.random.Random.nextInt(0, 3)).coerceAtMost(7).coerceAtLeast(3)
        val newlyAdded = mutableListOf<TeamApplicant>()
        val usedCandIds = mutableSetOf<String>()

        // Guarantee at least 1 applicant per team (Risk, Research, IT)
        TeamDepartment.entries.forEach { dept ->
            if (aged.none { it.team == dept }) {
                val cand = availablePool.firstOrNull { it.team == dept && it.id !in usedCandIds }
                if (cand != null) {
                    if (aged.size >= 7) {
                        val crowdedDept = TeamDepartment.entries
                            .maxByOrNull { d -> aged.count { it.team == d } }
                        val toRemove = crowdedDept?.let { d ->
                            aged.filter { it.team == d }.minByOrNull { it.weeksRemaining }
                        }
                        if (toRemove != null) {
                            aged.remove(toRemove)
                        }
                    }
                    if (aged.size < 7) {
                        val newApp = TeamApplicant(
                            id = cand.id,
                            name = cand.name,
                            gender = cand.gender,
                            team = cand.team,
                            tier = cand.tier,
                            skill = cand.baseSkill,
                            annualSalaryUsd = cand.salaryUsd,
                            weeksRemaining = kotlin.random.Random.nextInt(2, 6)
                        )
                        aged.add(newApp)
                        newlyAdded.add(newApp)
                        usedCandIds.add(cand.id)
                    }
                }
            }
        }

        for (cand in availablePool) {
            if (aged.size >= targetCount) break
            if (cand.id in usedCandIds) continue
            val newApp = TeamApplicant(
                id = cand.id,
                name = cand.name,
                gender = cand.gender,
                team = cand.team,
                tier = cand.tier,
                skill = cand.baseSkill,
                annualSalaryUsd = cand.salaryUsd,
                weeksRemaining = kotlin.random.Random.nextInt(2, 6)
            )
            aged.add(newApp)
            newlyAdded.add(newApp)
            usedCandIds.add(cand.id)
        }
        teamApplicants = aged
        if (!forceFill && currentWeekIndex >= 1) {
            val standout = newlyAdded
                .filter { app ->
                    val prevMax = prevMaxByDept[app.team] ?: 0
                    prevMax > 0 && app.skill > prevMax
                }
                .maxByOrNull { it.skill }
            if (standout != null) {
                topApplicantModal = TopApplicantModalState(
                    applicantId = standout.id,
                    name = standout.name,
                    gender = standout.gender,
                    team = standout.team,
                    tier = standout.tier,
                    skill = standout.skill,
                    annualSalaryUsd = standout.annualSalaryUsd,
                    weeksRemaining = standout.weeksRemaining
                )
            }
        }
    }

    fun hireApplicant(applicantId: String): String? {
        val app = teamApplicants.firstOrNull { it.id == applicantId } ?: return "Applicant is no longer available."
        if (app.team == TeamDepartment.RISK && isRiskHiringFrozen()) {
            return "Hiring freeze: Risk hire can join in ${riskHiringFreezeWeeksLeft()}w."
        }
        if (app.team == TeamDepartment.RESEARCH && isResearchHiringFrozen()) {
            return "Hiring freeze: Research hire can join in ${researchHiringFreezeWeeksLeft()}w."
        }
        val deptMembers = teamMembersFor(app.team)
        val nonLeavingCount = deptMembers.count { it.noticeWeeksRemaining == null }
        if (nonLeavingCount >= 2) {
            return "${app.team.label} team already has 2 of 2 active/joining members."
        }
        val newEmp = HiredEmployee(
            id = app.id,
            name = app.name,
            gender = app.gender,
            team = app.team,
            tier = app.tier,
            skillProgress = app.skill.toDouble(),
            annualSalaryUsd = app.annualSalaryUsd,
            joiningWeeksRemaining = 2
        )
        hiredTeam = hiredTeam + newEmp
        teamApplicants = teamApplicants.filterNot { it.id == applicantId }
        pendingTeamTurnUpdates.add("Hired ${app.name} (${app.team.label}, Skill ${app.skill}) — joining in 2w")
        quarterEventsLog.add(QuarterlyEventItem("Hired ${app.name}", "${currentFullDateLabel()} · ${app.team.label} (joining in 2w)", 0.0))
        recalculateTeamLevels()
        refreshRiskAndResearch()
        persistCurrentGame()
        return null
    }

    fun fireEmployee(employeeId: String): String? {
        val emp = hiredTeam.firstOrNull { it.id == employeeId } ?: return "Employee not found."
        if (emp.noticeWeeksRemaining != null) return "${emp.name} is already serving notice."
        val severanceUsd = emp.annualSalaryUsd * 0.25 // 3 months severance package
        if (severanceUsd > cashUsd) {
            return "Insufficient cash for 3-month severance (${formatCurrency(severanceUsd)} needed)."
        }
        cashUsd -= severanceUsd
        teamExpenseYtdUsd += severanceUsd
        hiredTeam = hiredTeam.map {
            if (it.id == employeeId) {
                it.copy(
                    noticeWeeksRemaining = 3,
                    noticeReason = "Terminated (3-month severance paid)",
                    raiseAskPct = 0,
                    severanceOnExit = true
                )
            } else it
        }
        teamNotifications = (teamNotifications + TeamNotification(
            id = "NOTIF_FIRE_${emp.id}_$currentWeekIndex",
            message = "${emp.name} (${emp.team.label}) is on 3-week notice (${formatCurrency(severanceUsd)} severance paid).",
            employeeId = emp.id
        )).takeLast(6)
        pendingTeamTurnUpdates.add("Fired ${emp.name} (${emp.team.label}) — 3w notice, ${formatCurrency(severanceUsd)} severance")
        quarterEventsLog.add(QuarterlyEventItem("Fired ${emp.name}", "${currentFullDateLabel()} · ${emp.team.label} severance", -severanceUsd))
        persistCurrentGame()
        return null
    }

    fun retainEmployeeWithRaise(employeeId: String): String? {
        val emp = hiredTeam.firstOrNull { it.id == employeeId } ?: return "Employee not found."
        val pct = emp.raiseAskPct.coerceAtLeast(10)
        val newSalary = kotlin.math.round(emp.annualSalaryUsd * (1.0 + pct / 100.0)).toLong()
        hiredTeam = hiredTeam.map {
            if (it.id == employeeId) {
                it.copy(
                    annualSalaryUsd = newSalary,
                    noticeWeeksRemaining = null,
                    noticeReason = null,
                    raiseAskPct = 0
                )
            } else it
        }
        teamNotifications = teamNotifications.filterNot { it.employeeId == employeeId }
        if (employeeResignationModal?.employeeId == employeeId) {
            employeeResignationModal = null
        }
        persistCurrentGame()
        return null
    }

    fun acceptEmployeeResignation(employeeId: String) {
        hiredTeam = hiredTeam.map {
            if (it.id == employeeId) {
                it.copy(raiseAskPct = 0)
            } else it
        }
        teamNotifications = teamNotifications.map {
            if (it.employeeId == employeeId && it.isPoachOffer) {
                it.copy(
                    message = "${hiredTeam.firstOrNull { e -> e.id == employeeId }?.name ?: "Staff"} is on notice, leaves in ${hiredTeam.firstOrNull { e -> e.id == employeeId }?.noticeWeeksRemaining ?: 3} wk. Hire a replacement.",
                    isPoachOffer = false
                )
            } else it
        }
        if (employeeResignationModal?.employeeId == employeeId) {
            employeeResignationModal = null
        }
        persistCurrentGame()
    }

    fun allocateEmployeeBonuses(allocations: Map<String, Double>, hikesPct: Map<String, Int> = emptyMap()) {
        val modal = employeeBonusModal ?: return
        val totalAllocated = allocations.values.sum().coerceAtMost(modal.totalPoolUsd).coerceAtLeast(0.0)
        val actualPaid = totalAllocated.coerceAtMost(cashUsd.coerceAtLeast(0.0))
        if (actualPaid > 0.0) {
            cashUsd -= actualPaid
            teamExpenseYtdUsd += actualPaid
        }
        // Grant a small morale/skill boost (+1) to employees receiving >= $5K bonus and apply next-year salary hike (0-15%)
        hiredTeam = hiredTeam.map { emp ->
            val bonus = allocations[emp.id] ?: 0.0
            val hike = (hikesPct[emp.id] ?: 5).coerceIn(0, 15)
            val hikedSalary = if (emp.noticeWeeksRemaining == null && emp.joiningWeeksRemaining == null) {
                kotlin.math.round(emp.annualSalaryUsd * (1.0 + hike / 100.0) / 1000.0).toLong() * 1000L
            } else {
                emp.annualSalaryUsd
            }
            val nextSkill = if (bonus >= 5_000.0) (emp.skillProgress + 1.0).coerceAtMost(100.0) else emp.skillProgress
            emp.copy(
                skillProgress = nextSkill,
                annualSalaryUsd = hikedSalary
            )
        }
        recalculateTeamLevels()
        employeeBonusModal = null
        persistCurrentGame()
    }

    fun dismissEmployeeBonusModal() {
        employeeBonusModal = null
    }

    fun dismissTopApplicantModal() {
        topApplicantModal = null
    }

    fun allocateEmployeeSkillPoints(allocations: Map<String, Int>) {
        val modal = skillAllocationModal ?: return
        var budget = modal.totalSkillPoints
        hiredTeam = hiredTeam.map { emp ->
            if (emp.noticeWeeksRemaining == null && emp.joiningWeeksRemaining == null && budget > 0) {
                val add = (allocations[emp.id] ?: 0).coerceIn(0, budget)
                budget -= add
                if (add > 0) {
                    emp.copy(skillProgress = (emp.skillProgress + add).coerceAtMost(100.0))
                } else emp
            } else emp
        }
        recalculateTeamLevels()
        skillAllocationModal = null
        persistCurrentGame()
    }

    fun dismissSkillAllocationModal() {
        skillAllocationModal = null
    }

    fun executeBoardMandatedLayoffs(employeeIds: List<String>) {
        val idSet = employeeIds.toSet()
        var totalSeveranceUsd = 0.0
        val firedNames = mutableListOf<String>()
        hiredTeam = hiredTeam.map { emp ->
            if (emp.id in idSet && emp.noticeWeeksRemaining == null && emp.joiningWeeksRemaining == null) {
                val sev = (emp.annualSalaryUsd * 0.25).coerceAtMost(cashUsd)
                cashUsd -= sev
                teamExpenseYtdUsd += sev
                totalSeveranceUsd += sev
                firedNames.add("${emp.name} (${emp.team.label})")
                emp.copy(
                    noticeWeeksRemaining = 3,
                    noticeReason = "Board layoff mandate (3-month severance)",
                    raiseAskPct = 0,
                    severanceOnExit = true
                )
            } else emp
        }
        if (firedNames.isNotEmpty()) {
            val joined = firedNames.joinToString(", ")
            teamNotifications = (teamNotifications + TeamNotification(
                id = "NOTIF_BOARD_LAYOFF_$currentWeekIndex",
                message = "Board layoff: $joined placed on 3-week notice."
            )).takeLast(6)
            pendingTeamTurnUpdates.add("Board layoff mandate: $joined placed on 3w notice")
            quarterEventsLog.add(QuarterlyEventItem("Board layoff mandate", "${currentFullDateLabel()} · $joined", -totalSeveranceUsd))
        }
        boardLayoffModal = null
        persistCurrentGame()
    }

    fun dismissItTradeFailureModal() {
        itTradeFailureModal = null
        employeeResignationModal = null
        topApplicantModal = null
        skillAllocationModal = null
        boardLayoffModal = null
    }

    private fun advanceTeamWeeklyMechanics(): List<HiredEmployee> {
        val afterNotices = mutableListOf<HiredEmployee>()
        val departedEmployees = mutableListOf<HiredEmployee>()
        val departedIds = mutableSetOf<String>()
        hiredTeam.forEach { emp ->
            val notice = emp.noticeWeeksRemaining
            if (notice != null) {
                val nextNotice = notice - 1
                if (nextNotice <= 0) {
                    departedIds.add(emp.id)
                    departedEmployees.add(emp)
                    pendingTeamTurnUpdates.add("${emp.name} (${emp.team.label}) completed notice and left")
                    quarterEventsLog.add(QuarterlyEventItem("${emp.name} departed", "${currentFullDateLabel()} · ${emp.team.label}", 0.0))
                } else {
                    afterNotices.add(emp.copy(noticeWeeksRemaining = nextNotice))
                }
            } else {
                afterNotices.add(emp)
            }
        }

        val activeCountsByDept = TeamDepartment.entries.associateWith { dept ->
            afterNotices.count { it.team == dept && it.joiningWeeksRemaining == null }
        }.toMutableMap()

        val nextEmployees = afterNotices.map { emp ->
            val join = emp.joiningWeeksRemaining
            if (join != null) {
                val nextJoin = join - 1
                val curActive = activeCountsByDept[emp.team] ?: 0
                if (nextJoin <= 0 && curActive < 2) {
                    activeCountsByDept[emp.team] = curActive + 1
                    pendingTeamTurnUpdates.add("${emp.name} joined ${emp.team.label} team (Active)")
                    quarterEventsLog.add(QuarterlyEventItem("${emp.name} joined", "${currentFullDateLabel()} · ${emp.team.label} active", 0.0))
                    emp.copy(joiningWeeksRemaining = null)
                } else {
                    emp.copy(joiningWeeksRemaining = nextJoin.coerceAtLeast(1))
                }
            } else if (emp.noticeWeeksRemaining == null) {
                val remainingYearCap = (15.0 - emp.yearSkillGained).coerceAtLeast(0.0)
                val gain = (0.18 + kotlin.random.Random.nextDouble() * 0.14).coerceAtMost(remainingYearCap)
                val newSkill = (emp.skillProgress + gain).coerceAtMost(100.0)
                emp.copy(
                    skillProgress = newSkill,
                    yearSkillGained = emp.yearSkillGained + gain,
                    weeksWorked = emp.weeksWorked + 1
                )
            } else {
                emp.copy(weeksWorked = emp.weeksWorked + 1)
            }
        }
        hiredTeam = nextEmployees

        if (departedIds.isNotEmpty()) {
            teamNotifications = teamNotifications.filterNot { it.employeeId in departedIds }
        }
        teamNotifications = teamNotifications.map { notif ->
            val empId = notif.employeeId
            if (empId != null && !notif.isPoachOffer) {
                val emp = hiredTeam.firstOrNull { it.id == empId }
                val wk = emp?.noticeWeeksRemaining
                if (emp != null && wk != null) {
                    notif.copy(message = "${emp.name} (${emp.team.label}) is on notice, leaves in ${wk} wk. Hire a replacement.")
                } else notif
            } else notif
        }

        // Attrition / poaching: 2-3 times per year
        val activePool = hiredTeam.filter { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
        if (currentWeekIndex >= 4 &&
            attritionEventsThisYear < 3 &&
            activePool.isNotEmpty() &&
            kotlin.random.Random.nextDouble() < 0.048
        ) {
            val target = activePool.random()
            val askPct = 15 + kotlin.random.Random.nextInt(11) // 15% to 25%
            attritionEventsThisYear += 1
            hiredTeam = hiredTeam.map {
                if (it.id == target.id) {
                    it.copy(
                        noticeWeeksRemaining = 3,
                        noticeReason = "Poached by rival fund",
                        raiseAskPct = askPct
                    )
                } else it
            }
            teamNotifications = (teamNotifications + TeamNotification(
                id = "NOTIF_POACH_${target.id}_$currentWeekIndex",
                message = "${target.name} (${target.team.label}) has a rival offer (+${askPct}% raise to retain, or leaves in 3 wk).",
                employeeId = target.id,
                isPoachOffer = true,
                raisePct = askPct
            )).takeLast(6)
            employeeResignationModal = EmployeeResignationModalState(
                employeeId = target.id,
                name = target.name,
                teamLabel = target.team.label,
                skill = target.skill,
                currentSalaryUsd = target.annualSalaryUsd,
                raisePct = askPct,
                noticeWeeks = 3
            )
        }

        recalculateTeamLevels()
        refreshApplicantPoolForWeek()
        return departedEmployees
    }

    fun riskUpgradeCostUsd(): Double = upgradeCostBaseUsd() * 0.001

    fun upgradeRiskTeam(): String? {
        if (isRiskHiringFrozen()) {
            return "Hiring freeze: new Risk hire can join in ${riskHiringFreezeWeeksLeft()}w."
        }
        if (riskLevel >= 5) return "Risk team is already at max Level 5."
        val cost = riskUpgradeCostUsd()
        if (cost > availableMarginCashUsd()) return "Insufficient cash for upgrade (${formatCurrency(cost)} needed)."
        cashUsd -= cost
        riskLevel += 1
        selectedRiskHorizonWeeks = lookaheadWeeksForLevel(riskLevel)
        riskUpgradeMessage = "Upgraded Risk Team to Level $riskLevel (${formatCurrency(cost)})."
        refreshRiskAndResearch()
        persistCurrentGame()
        return null
    }

    fun currentDrawdown6mPct(): Double = maxDrawdown6mPct

    fun largestHoldingWeightPct(): Double {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        return holdings.maxOfOrNull { (it.currentValueUsd / total) * 100.0 } ?: 0.0
    }

    private fun isHoldingSafeAsset(h: HoldingItem): Boolean {
        if (h.assetClass == AssetClassType.BONDS) return true
        if (h.assetClass == AssetClassType.FX || h.assetClass == AssetClassType.PROPERTY) {
            val (worstMove, _) = marketRepository.getFutureMaxDrawdownPct(
                instrumentId = h.id,
                fromWeekIndex = currentWeekIndex,
                lookaheadWeeks = 2,
                isShort = h.isShort
            )
            val futureRet = marketRepository.getFutureReturnPct(h.id, currentWeekIndex, 2)
            return kotlin.math.abs(worstMove) <= 5.0 && kotlin.math.abs(futureRet) <= 5.0
        }
        return false
    }

    fun safeAssetsWeightPct(): Double {
        val total = totalFundValueUsd()
        if (total <= 0.0) return 100.0
        val safeUsd = cashUsd + holdings.filter { isHoldingSafeAsset(it) }.sumOf { it.currentValueUsd }
        return (safeUsd / total) * 100.0
    }

    fun cryptoWeightPct(): Double {
        val alloc = allocationByClass()
        return alloc[AssetClassType.CRYPTO] ?: 0.0
    }

    fun lookaheadWeeksForLevel(level: Int = researchLevel): Int = when (level) {
        1 -> 2
        2 -> 5
        3 -> 8
        4 -> 12
        else -> 20
    }

    fun availableHorizonsForLevel(level: Int): List<Int> =
        listOf(2, 5, 8, 12, 20).take(level.coerceIn(1, 5))

    fun accuracyPctForLevel(level: Int): Int = when (level.coerceIn(1, 5)) {
        1 -> 60
        2 -> 68
        3 -> 75
        4 -> 83
        else -> 90
    }

    fun riskCoveragePctForLevel(level: Int = riskLevel): Int = when (level.coerceIn(1, 5)) {
        1 -> 60
        2 -> 70
        else -> 80
    }

    fun researchAccuracyPctForLevel(level: Int): Int = when (level.coerceIn(1, 5)) {
        1 -> 60
        2 -> 68
        3 -> 75
        4 -> 83
        else -> 90
    }

    /**
     * Research forecast market coverage by level:
     * Lv 1 -> 60%, Lv 2 -> 75%, Lv 3 -> 80%, Lv 4 -> 90%, Lv 5 -> 100%.
     */
    fun researchCoveragePctForLevel(level: Int = researchLevel): Int = when (level) {
        1 -> 60
        2 -> 75
        3 -> 80
        4 -> 90
        else -> 100
    }

    fun isResearchForecastAvailableFor(instrumentId: String): Boolean {
        val targetId = when {
            instrumentId.startsWith("OPT|") -> parseOptionSpec(instrumentId)?.underlying?.id ?: instrumentId
            instrumentId.startsWith("OPT_HOLD_") -> holdings.firstOrNull { it.id == instrumentId }?.underlyingId ?: instrumentId
            else -> instrumentId
        }
        val coveragePct = researchCoveragePctForLevel(researchLevel)
        if (coveragePct >= 100) return true
        val bucket = (targetId.hashCode() and 0x7fffffff) % 100
        return bucket < coveragePct
    }

    fun readyToExitCount(): Int =
        holdings.count { it.exitTargetWeekIndex != null && it.exitTargetWeekIndex <= currentWeekIndex }

    fun researchPriceForecastsFor(instrumentId: String): List<AssetPriceForecastItem> {
        val maxHorizon = lookaheadWeeksForLevel(researchLevel)
        val accuracyPct = researchAccuracyPctForLevel(researchLevel)
        val currentPrice = currentPriceFor(instrumentId).coerceAtLeast(0.0)
        val optSpec = parseOptionSpec(instrumentId)
        val optHold = if (instrumentId.startsWith("OPT_HOLD_")) holdings.firstOrNull { it.id == instrumentId } else null
        return listOf(2, 5, 10, 15).map { weeks ->
            val reqLevel = when {
                weeks <= 2 -> 1
                weeks <= 5 -> 2
                weeks <= 8 -> 3
                weeks <= 12 -> 4
                else -> 5
            }
            if (weeks > maxHorizon || currentPrice <= 0.0) {
                AssetPriceForecastItem(
                    weeksAhead = weeks,
                    isUnlocked = false,
                    requiredLevel = reqLevel,
                    projectedPriceUsd = null,
                    projectedChangePct = null,
                    accuracyPct = accuracyPct
                )
            } else if (optSpec != null || (optHold != null && optHold.underlyingId != null && optHold.optionType != null && optHold.expiryWeekIndex != null)) {
                val uId = optSpec?.underlying?.id ?: optHold!!.underlyingId!!
                val optType = optSpec?.optionType ?: optHold!!.optionType!!
                val spot = currentPriceFor(uId).coerceAtLeast(0.01)
                val strike = optSpec?.let { spot * (1.0 + it.strikeOffsetPct / 100.0) } ?: optHold!!.strikePriceUsd
                val vol = optSpec?.let { optionVolFor(uId) } ?: optHold!!.impliedVol
                val totalExpWeeks = optSpec?.expiryWeeks ?: (optHold!!.expiryWeekIndex!! - currentWeekIndex).coerceAtLeast(0)
                val rawRet = marketRepository.getFutureReturnPct(uId, currentWeekIndex, weeks)
                val recRng = kotlin.random.Random(currentWeekIndex * 1013 + uId.hashCode() + weeks * 37)
                val estUnderlyingRet = applyForecastNoise(rawRet, accuracyPct, recRng)
                val estSpot = (spot * (1.0 + estUnderlyingRet / 100.0)).coerceAtLeast(0.01)
                val remWeeks = (totalExpWeeks - weeks).coerceAtLeast(0)
                val r = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0) / 100.0
                val estPrice = OptionPricingEngine.blackScholesPrice(
                    spot = estSpot,
                    strike = strike,
                    timeYears = remWeeks / 52.0,
                    riskFreeRate = r,
                    volatility = vol,
                    isCall = (optType == OptionType.CALL)
                )
                val estOptRetPct = ((estPrice - currentPrice) / currentPrice) * 100.0
                AssetPriceForecastItem(
                    weeksAhead = weeks,
                    isUnlocked = true,
                    requiredLevel = reqLevel,
                    projectedPriceUsd = estPrice,
                    projectedChangePct = estOptRetPct,
                    accuracyPct = accuracyPct
                )
            } else {
                val rawRet = marketRepository.getFutureReturnPct(instrumentId, currentWeekIndex, weeks)
                val recRng = kotlin.random.Random(currentWeekIndex * 1013 + instrumentId.hashCode() + weeks * 37)
                val estRetPct = applyForecastNoise(rawRet, accuracyPct, recRng)
                val estPrice = currentPrice * (1.0 + estRetPct / 100.0)
                AssetPriceForecastItem(
                    weeksAhead = weeks,
                    isUnlocked = true,
                    requiredLevel = reqLevel,
                    projectedPriceUsd = estPrice,
                    projectedChangePct = estRetPct,
                    accuracyPct = accuracyPct
                )
            }
        }
    }

    fun setRiskHorizonWeeks(weeks: Int) {
        if (weeks in availableHorizonsForLevel(riskLevel)) {
            selectedRiskHorizonWeeks = weeks
            positionRisks = assessPositionRisks()
        }
    }

    fun setResearchHorizonWeeks(weeks: Int) {
        if (weeks in availableHorizonsForLevel(researchLevel)) {
            selectedResearchHorizonWeeks = weeks
            researchRecommendations = generateResearchRecommendations()
        }
    }

    private fun rebalanceRiskCoverage() {
        if (holdings.isEmpty()) return
        val covFrac = riskCoveragePctForLevel(riskLevel) / 100.0
        val targetCovered = kotlin.math.round(holdings.size * covFrac).toInt().coerceIn(0, holdings.size)
        val currentCovered = holdings.count { it.isRiskCovered }
        if (currentCovered == targetCovered) return
        val mutable = holdings.toMutableList()
        if (currentCovered > targetCovered) {
            val coveredIndices = mutable.indices.filter { mutable[it].isRiskCovered }.shuffled()
            val toFlip = (currentCovered - targetCovered).coerceAtMost(coveredIndices.size)
            for (i in 0 until toFlip) {
                val idx = coveredIndices[i]
                mutable[idx] = mutable[idx].copy(isRiskCovered = false)
            }
        } else {
            val uncoveredIndices = mutable.indices.filter { !mutable[it].isRiskCovered }.shuffled()
            val toFlip = (targetCovered - currentCovered).coerceAtMost(uncoveredIndices.size)
            for (i in 0 until toFlip) {
                val idx = uncoveredIndices[i]
                mutable[idx] = mutable[idx].copy(isRiskCovered = true)
            }
        }
        holdings = mutable
    }

    fun resolveHoldingInstrument(holdingId: String): MarketInstrument? {
        instruments.firstOrNull { it.id == holdingId }?.let { return it }
        val h = holdings.firstOrNull { it.id == holdingId } ?: return null
        if (h.assetClass == AssetClassType.OPTIONS && h.underlyingId != null && h.optionType != null) {
            val underlying = marketRepository.getInstrument(h.underlyingId) ?: return null
            val remWeeks = ((h.expiryWeekIndex ?: currentWeekIndex) - currentWeekIndex).coerceAtLeast(5)
            val expOpt = OptionPricingEngine.EXPIRY_OPTIONS_WEEKS.minByOrNull { kotlin.math.abs(it - remWeeks) } ?: 5
            return buildOptionInstrument(underlying, h.optionType, strikeOffsetPct = 0, expiryWeeks = expOpt)
        }
        return null
    }

    fun riskInfoForDetail(instrument: MarketInstrument): Pair<RiskFlag, String> {
        if (isResearchAndRiskOutageActive()) {
            return RiskFlag.ORANGE to "Risk systems offline due to active outage."
        }
        positionRisks.firstOrNull { it.holdingId == instrument.id }?.let {
            return it.flag to it.reason
        }
        val horizon = selectedRiskHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(riskLevel))
        val (worstDrop, worstWeek) = marketRepository.getFutureMaxDrawdownPct(
            instrumentId = instrument.id,
            fromWeekIndex = currentWeekIndex,
            lookaheadWeeks = horizon,
            isShort = false
        )
        return when {
            worstDrop <= -10.0 -> RiskFlag.RED to String.format(Locale.US, "Risk (${horizon}w): Projected %.1f%% fall in %dw", worstDrop, worstWeek)
            worstDrop <= -5.0 -> RiskFlag.ORANGE to String.format(Locale.US, "Risk (${horizon}w): Projected %.1f%% dip in %dw", worstDrop, worstWeek)
            else -> RiskFlag.GREEN to "Risk (${horizon}w): Low projected drawdown"
        }
    }

    fun riskFlagFor(holdingId: String): RiskFlag {
        return positionRisks.firstOrNull { it.holdingId == holdingId }?.flag ?: RiskFlag.GREEN
    }

    fun riskyAssetsWeightPct(): Double {
        val total = totalFundValueUsd()
        if (total <= 0.0) return 0.0
        val riskyUsd = holdings
            .filter { !isHoldingSafeAsset(it) }
            .sumOf { it.currentValueUsd }
        return (riskyUsd / total) * 100.0
    }

    /**
     * Computes the worst projected overall-portfolio drop (%) across [1..lookaheadWeeks],
     * weighting each holding's projected move by its current value relative to total fund value.
     * Negative return = projected portfolio drop.
     */
    fun projectedPortfolioDropPct(lookaheadWeeks: Int = 2): Double {
        if (holdings.isEmpty() || lookaheadWeeks <= 0) return 0.0
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        var worstPortfolioMovePct = 0.0
        for (w in 1..lookaheadWeeks) {
            var portfolioDeltaUsd = 0.0
            holdings.forEach { h ->
                val p0 = marketRepository.getPriceAtWeek(h.id, currentWeekIndex)
                val pw = marketRepository.getPriceAtWeek(h.id, currentWeekIndex + w)
                if (p0 > 0.0) {
                    val rawMove = if (h.isShort) (p0 - pw) / p0 else (pw - p0) / p0
                    portfolioDeltaUsd += h.currentValueUsd * rawMove
                }
            }
            val portfolioMovePct = (portfolioDeltaUsd / total) * 100.0
            if (portfolioMovePct < worstPortfolioMovePct) {
                worstPortfolioMovePct = portfolioMovePct
            }
        }
        return worstPortfolioMovePct
    }

    fun overallPortfolioRiskFlag(): RiskFlag {
        val projectedDrop = projectedPortfolioDropPct(lookaheadWeeks = 2)
        if (projectedDrop <= -5.0) {
            return RiskFlag.RED
        }
        val riskyPct = riskyAssetsWeightPct()
        return when {
            projectedDrop <= -3.0 || riskyPct >= 70.0 -> RiskFlag.ORANGE
            projectedDrop <= -1.5 || riskyPct >= 50.0 -> RiskFlag.YELLOW
            else -> RiskFlag.GREEN
        }
    }

    private fun refreshRiskAndResearch() {
        positionRisks = assessPositionRisks()
        researchRecommendations = generateResearchRecommendations()
    }

    private data class EvaluatedHoldingRisk(
        val assessment: PositionRiskAssessment,
        val projectedDropPct: Double,
        val currentValueUsd: Double
    )

    private fun riskSeverityRank(flag: RiskFlag): Int = when (flag) {
        RiskFlag.RED -> 3
        RiskFlag.ORANGE -> 2
        RiskFlag.YELLOW -> 1
        RiskFlag.GREEN -> 0
    }

    private fun assessPositionRisks(): List<PositionRiskAssessment> {
        val lookaheadWeeks = selectedRiskHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(riskLevel))
        return evaluateHoldingsRisk(lookaheadWeeks)
            .sortedWith(
                compareByDescending<EvaluatedHoldingRisk> { riskSeverityRank(it.assessment.flag) }
                    .thenBy { it.projectedDropPct }
                    .thenByDescending { it.currentValueUsd }
            )
            .map { it.assessment }
    }

    /**
     * Returns the top [limit] highest-risk holdings evaluated over a 2-week horizon for the Home ticker.
     */
    fun hasTwoWeekRedRisk(): Boolean =
        holdings.isNotEmpty() && evaluateHoldingsRisk(lookaheadWeeks = 2).any { it.assessment.flag == RiskFlag.RED }

    fun topTwoWeekRiskItems(limit: Int = 2): List<PositionRiskAssessment> {
        if (holdings.isEmpty()) return emptyList()
        return evaluateHoldingsRisk(lookaheadWeeks = 2)
            .filter { it.assessment.flag != RiskFlag.GREEN }
            .sortedWith(
                compareByDescending<EvaluatedHoldingRisk> { riskSeverityRank(it.assessment.flag) }
                    .thenBy { it.projectedDropPct }
                    .thenByDescending { it.currentValueUsd }
            )
            .take(limit)
            .map { it.assessment }
    }

    private fun evaluateHoldingsRisk(lookaheadWeeks: Int): List<EvaluatedHoldingRisk> {
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val offer = activeOffer
        val singleCap = (offer?.maxSingleHoldingPct ?: 15.0)
        val cryptoCap = (offer?.maxCryptoPct ?: 2.0)
        val accuracyPct = accuracyPctForLevel(riskLevel)

        return holdings.map { h ->
            val weightPct = (h.currentValueUsd / total) * 100.0
            val pnlPct = h.openPnlPct
            val isCrypto = h.assetClass == AssetClassType.CRYPTO
            if (h.assetClass == AssetClassType.OPTIONS && h.underlyingId != null && h.optionType != null && h.expiryWeekIndex != null) {
                val remWeeks = (h.expiryWeekIndex - currentWeekIndex).coerceAtLeast(0)
                val evalHorizon = minOf(lookaheadWeeks, remWeeks)
                val spot = currentPriceFor(h.underlyingId)
                val intrinsicNow = OptionPricingEngine.intrinsicValue(spot, h.strikePriceUsd, h.optionType == OptionType.CALL)
                val rawRetPct = if (evalHorizon > 0) {
                    marketRepository.getFutureReturnPct(h.underlyingId, currentWeekIndex, evalHorizon)
                } else {
                    0.0
                }
                val riskRng = kotlin.random.Random(currentWeekIndex * 1009 + h.id.hashCode() + lookaheadWeeks * 31)
                val effectiveRetPct = if (riskRng.nextInt(100) >= accuracyPct) rawRetPct * 0.4 else rawRetPct
                val futureSpot = (spot * (1.0 + effectiveRetPct / 100.0)).coerceAtLeast(0.01)
                val r = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0) / 100.0
                val futureOptPrice = OptionPricingEngine.blackScholesPrice(
                    spot = futureSpot,
                    strike = h.strikePriceUsd,
                    timeYears = (remWeeks - evalHorizon).coerceAtLeast(0) / 52.0,
                    riskFreeRate = r,
                    volatility = h.impliedVol,
                    isCall = (h.optionType == OptionType.CALL)
                )
                val projectedDropPct = if (h.currentPriceUsd > 0.0) {
                    ((futureOptPrice - h.currentPriceUsd) / h.currentPriceUsd * 100.0).coerceIn(-100.0, 500.0)
                } else {
                    0.0
                }
                val (optFlag, optReason) = when {
                    weightPct > singleCap ->
                        RiskFlag.RED to String.format(Locale.US, "Over single-holding cap (%.1f%% > %.0f%%)", weightPct, singleCap)
                    remWeeks <= 3 && intrinsicNow <= 0.0 ->
                        RiskFlag.RED to "Expires OTM in ${remWeeks}w — 100% loss risk"
                    projectedDropPct <= -20.0 ->
                        RiskFlag.RED to String.format(Locale.US, "Projected %.1f%% option decay/loss in %dw", projectedDropPct, evalHorizon.coerceAtLeast(1))
                    projectedDropPct <= -8.0 || remWeeks <= 5 ->
                        RiskFlag.ORANGE to "High option theta/gamma risk (${remWeeks}w to expiry)"
                    intrinsicNow >= h.currentPriceUsd * 0.85 ->
                        RiskFlag.GREEN to "Deep ITM option (${remWeeks}w to expiry)"
                    else ->
                        RiskFlag.YELLOW to "Leveraged option (${remWeeks}w to expiry)"
                }
                val riskAdvisor = advisorFor(TeamDepartment.RISK, h.id)
                return@map EvaluatedHoldingRisk(
                    assessment = PositionRiskAssessment(
                        holdingId = h.id,
                        holdingName = h.name,
                        flag = optFlag,
                        reason = optReason,
                        advisorEmployeeId = riskAdvisor?.id,
                        advisorInitials = riskAdvisor?.let { initialsForEmployee(it.name) }
                    ),
                    projectedDropPct = projectedDropPct,
                    currentValueUsd = h.currentValueUsd
                )
            }
            val (rawWorstFuturePct, worstWeek) = marketRepository.getFutureMaxDrawdownPct(
                instrumentId = h.id,
                fromWeekIndex = currentWeekIndex,
                lookaheadWeeks = lookaheadWeeks,
                isShort = h.isShort
            )
            // Apply level-based risk accuracy (80% at Lv1 -> 100% at Lv5) without fabricating fake crashes
            val riskRng = kotlin.random.Random(currentWeekIndex * 1009 + h.id.hashCode() + lookaheadWeeks * 31)
            val isNoisy = riskRng.nextInt(100) >= accuracyPct
            val worstFuturePct = if (isNoisy && rawWorstFuturePct < 0.0) {
                rawWorstFuturePct * 0.4
            } else {
                rawWorstFuturePct
            }
            // Level 4+ factors in the asset's entropy multiplier when projecting downside
            val entropyMult = assetEntropyMultipliers[h.id] ?: 1.0
            val entropyPenaltyPct = if (riskLevel >= 4) {
                val adverseBias = if (h.isShort) (1.0 - entropyMult) * 100.0 else (entropyMult - 1.0) * 100.0
                adverseBias.coerceAtMost(0.0)
            } else {
                0.0
            }
            val rawProjectedDropPct = worstFuturePct + entropyPenaltyPct
            val isOptionHedged = isHoldingHedgedByOption(h)
            val projectedDropPct = if (isOptionHedged) rawProjectedDropPct * 0.4 else rawProjectedDropPct

            val (flag, reason) = when {
                weightPct > singleCap ->
                    RiskFlag.RED to String.format(Locale.US, "Over single-holding cap (%.1f%% > %.0f%%)", weightPct, singleCap)
                isCrypto && weightPct > cryptoCap ->
                    RiskFlag.RED to String.format(Locale.US, "Over crypto cap (%.1f%% > %.0f%%)", weightPct, cryptoCap)
                !h.isRiskCovered ->
                    RiskFlag.ORANGE to "Unverified position — outside 80% risk coverage"
                isOptionHedged && rawProjectedDropPct <= -5.0 ->
                    RiskFlag.YELLOW to "Hedged with option — downside cushioned"
                projectedDropPct <= -10.0 ->
                    RiskFlag.RED to if (h.isShort) {
                        String.format(Locale.US, "Projected +%.1f%% rally (short loss) in %dw — cover recommended", -projectedDropPct, worstWeek)
                    } else {
                        String.format(Locale.US, "Projected %.1f%% fall in %dw — exit recommended", projectedDropPct, worstWeek)
                    }
                riskLevel >= 4 && projectedDropPct <= -5.0 ->
                    RiskFlag.RED to if (h.isShort) {
                        String.format(Locale.US, "Lv %d Alert: +%.1f%% rally (short risk) within %dw", riskLevel, -projectedDropPct, worstWeek)
                    } else {
                        String.format(Locale.US, "Lv %d Alert: %.1f%% fall within %dw", riskLevel, projectedDropPct, worstWeek)
                    }
                projectedDropPct <= -5.0 ->
                    RiskFlag.ORANGE to if (h.isShort) {
                        String.format(Locale.US, "Projected +%.1f%% rally within %dw — consider cover", -projectedDropPct, worstWeek)
                    } else {
                        String.format(Locale.US, "Projected %.1f%% fall within %dw — consider exit", projectedDropPct, worstWeek)
                    }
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
            val riskAdvisor = advisorFor(TeamDepartment.RISK, h.id)
            val assessment = PositionRiskAssessment(
                holdingId = h.id,
                holdingName = if (h.isShort && !h.name.contains("(Short)")) "${h.name} (Short)" else h.name,
                flag = flag,
                reason = reason,
                advisorEmployeeId = riskAdvisor?.id,
                advisorInitials = riskAdvisor?.let { initialsForEmployee(it.name) }
            )
            EvaluatedHoldingRisk(
                assessment = assessment,
                projectedDropPct = projectedDropPct,
                currentValueUsd = h.currentValueUsd
            )
        }
    }

    private fun generateResearchRecommendations(): List<ResearchRecommendation> {
        if (instruments.isEmpty()) return emptyList()
        val total = totalFundValueUsd().coerceAtLeast(1.0)
        val capUsd = total * ((activeOffer?.maxSingleHoldingPct ?: 15.0) / 100.0) * 0.85
        val recs = mutableListOf<ResearchRecommendation>()

        // AI lookahead: Level 1->2w, 2->5w, 3->8w, 4->12w, 5->20w (player can choose unlocked period)
        val lookaheadWeeks = selectedResearchHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(researchLevel))
        val accuracyPct = researchAccuracyPctForLevel(researchLevel)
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

        // 2. Multi-asset-class Buy & Short opportunities:
        //    - Shares: up to 4 Buy + 4 Short
        //    - Other asset classes: up to 2 each (Property, Business, Startups are Buy-only)
        //    - Only recommend meaningful profit opportunities (sorted by largest projected profit)
        val nonShortableClasses = setOf(AssetClassType.PROPERTY, AssetClassType.BUSINESS, AssetClassType.STARTUPS)
        val minBuyPct = if (lookaheadWeeks <= 2) 2.0 else 3.0
        val shortThreshold = if (researchLevel == 1) -2.0 else -1.5
        val opportunityRecs = mutableListOf<Pair<ResearchRecommendation, Double>>()

        fun forecastedReturn(inst: MarketInstrument): Double {
            val rawRet = marketRepository.getFutureReturnPct(inst.id, currentWeekIndex, lookaheadWeeks)
            val recRng = kotlin.random.Random(currentWeekIndex * 1013 + inst.id.hashCode() + lookaheadWeeks * 37)
            return applyForecastNoise(rawRet, accuracyPct, recRng)
        }

        fun hasAcceptableInterimRisk(inst: MarketInstrument, tradeType: TradeType, forecastedRet: Double): Boolean {
            if (currentDifficulty() != GameDifficulty.EASY) {
                val rawRet = marketRepository.getFutureReturnPct(inst.id, currentWeekIndex, lookaheadWeeks)
                if ((rawRet > 0.0 && forecastedRet < 0.0) || (rawRet < 0.0 && forecastedRet > 0.0)) {
                    return true
                }
            }
            val (worstAdversePct, _) = marketRepository.getFutureMaxDrawdownPct(
                instrumentId = inst.id,
                fromWeekIndex = currentWeekIndex,
                lookaheadWeeks = lookaheadWeeks,
                isShort = (tradeType == TradeType.SHORT)
            )
            return worstAdversePct > -5.0
        }

        fun addOpportunity(inst: MarketInstrument, tradeType: TradeType, futureRet: Double) {
            val price = currentPriceFor(inst.id).coerceAtLeast(1.0)
            val availCash = availableMarginCashUsd()
            val units = if (inst.assetClass == AssetClassType.PROPERTY) {
                1L
            } else {
                val budgetUsd = if (availCash >= price) minOf(capUsd * 0.45, availCash) else price
                (budgetUsd / price).toLong().coerceAtLeast(1L)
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
            val recAdvisor = advisorFor(TeamDepartment.RESEARCH, inst.id)
            val rec = ResearchRecommendation(
                instrument = inst,
                tradeType = tradeType,
                suggestedUnits = units,
                confidencePct = baseConfidence,
                headerTag = headerTag,
                rationale = rationale,
                riskNote = String.format(Locale.US, "Risk: Sized within %.0f%% single-holding limit.", activeOffer?.maxSingleHoldingPct ?: 15.0),
                theoryTitle = theoryTitle,
                detailedExplanation = detailedExplanation,
                advisorEmployeeId = recAdvisor?.id,
                advisorInitials = recAdvisor?.let { initialsForEmployee(it.name) }
            )
            val expectedProfitPct = if (tradeType == TradeType.SHORT) -futureRet else futureRet
            opportunityRecs.add(rec to expectedProfitPct)
        }

        // Shares: up to 4 Buy + 4 Short
        val shareScored = instruments
            .filter { it.assetClass == AssetClassType.SHARES && holdingFor(it.id) == null }
            .map { it to forecastedReturn(it) }
        val shareBuys = shareScored
            .filter { it.second >= minBuyPct && hasAcceptableInterimRisk(it.first, TradeType.BUY, it.second) }
            .sortedByDescending { it.second }
            .take(4)
        shareBuys.forEach { (inst, ret) -> addOpportunity(inst, TradeType.BUY, ret) }

        val shareShorts = shareScored
            .filter {
                it.second <= shortThreshold &&
                    it.first.id !in shareBuys.map { b -> b.first.id } &&
                    hasAcceptableInterimRisk(it.first, TradeType.SHORT, it.second)
            }
            .sortedBy { it.second }
            .take(4)
        shareShorts.forEach { (inst, ret) -> addOpportunity(inst, TradeType.SHORT, ret) }

        // Other asset classes: up to 2 each (Property, Business, Startups are Buy-only)
        val otherClasses = listOf(
            AssetClassType.BONDS,
            AssetClassType.COMMODITIES,
            AssetClassType.CRYPTO,
            AssetClassType.FX,
            AssetClassType.PROPERTY,
            AssetClassType.BUSINESS,
            AssetClassType.STARTUPS
        )
        otherClasses.forEach { cls ->
            val classScored = instruments
                .filter { it.assetClass == cls && holdingFor(it.id) == null }
                .map { it to forecastedReturn(it) }
            if (classScored.isEmpty()) return@forEach

            if (cls in nonShortableClasses) {
                classScored
                    .filter { it.second >= minBuyPct && hasAcceptableInterimRisk(it.first, TradeType.BUY, it.second) }
                    .sortedByDescending { it.second }
                    .take(2)
                    .forEach { (inst, ret) -> addOpportunity(inst, TradeType.BUY, ret) }
            } else {
                val picked = mutableListOf<Pair<MarketInstrument, TradeType>>()
                val bestBuy = classScored
                    .filter { it.second >= minBuyPct && hasAcceptableInterimRisk(it.first, TradeType.BUY, it.second) }
                    .maxByOrNull { it.second }
                if (bestBuy != null) {
                    addOpportunity(bestBuy.first, TradeType.BUY, bestBuy.second)
                    picked.add(bestBuy.first to TradeType.BUY)
                }
                val bestShort = classScored
                    .filter {
                        it.second <= shortThreshold &&
                            it.first.id != bestBuy?.first?.id &&
                            hasAcceptableInterimRisk(it.first, TradeType.SHORT, it.second)
                    }
                    .minByOrNull { it.second }
                if (bestShort != null) {
                    addOpportunity(bestShort.first, TradeType.SHORT, bestShort.second)
                    picked.add(bestShort.first to TradeType.SHORT)
                }
                if (picked.size < 2) {
                    val usedIds = picked.map { it.first.id }.toSet()
                    classScored
                        .filter { (inst, ret) ->
                            inst.id !in usedIds && (
                                (ret >= minBuyPct && hasAcceptableInterimRisk(inst, TradeType.BUY, ret)) ||
                                    (ret <= shortThreshold && hasAcceptableInterimRisk(inst, TradeType.SHORT, ret))
                                )
                        }
                        .sortedByDescending { kotlin.math.abs(it.second) }
                        .take(2 - picked.size)
                        .forEach { (inst, ret) ->
                            val type = if (ret <= shortThreshold) TradeType.SHORT else TradeType.BUY
                            addOpportunity(inst, type, ret)
                        }
                }
            }
        }

        // Profit-focused options recommendations (max 2, 5w / 10w / 15w / 20w) on Commodities, Bonds & Share Indexes
        val optExpiryWeeks = when {
            lookaheadWeeks <= 5 -> 5
            lookaheadWeeks <= 10 -> 10
            lookaheadWeeks <= 15 -> 15
            else -> 20
        }
        val minOptMovePct = if (lookaheadWeeks <= 2) 1.5 else 2.5
        val optCandidates = optionEligibleUnderlyings()
            .map { it to forecastedReturn(it) }
            .filter { kotlin.math.abs(it.second) >= minOptMovePct }
            .sortedByDescending { kotlin.math.abs(it.second) }
            .take(2)
        optCandidates.forEach { (underlying, ret) ->
            val optType = if (ret >= 0.0) OptionType.CALL else OptionType.PUT
            val optInst = buildOptionInstrument(underlying, optType, strikeOffsetPct = 0, expiryWeeks = optExpiryWeeks)
            addOpportunity(optInst, TradeType.BUY, kotlin.math.abs(ret) * 2.5)
        }

        // Risk-mitigation option hedge suggestions (max 2) for open holdings
        val hedgeExpiryWeeks = when {
            lookaheadWeeks <= 5 -> 5
            lookaheadWeeks <= 10 -> 10
            lookaheadWeeks <= 15 -> 15
            else -> 20
        }
        val riskFlagMap = evaluateHoldingsRisk(lookaheadWeeks).associate { it.assessment.holdingId to it.assessment.flag }
        val addedHedgeContracts = mutableSetOf<String>()
        val hedgeHoldings = holdings
            .filter { it.assetClass != AssetClassType.OPTIONS && !isHoldingHedgedByOption(it) }
            .sortedWith(
                compareByDescending<HoldingItem> {
                    when (riskFlagMap[it.id]) {
                        RiskFlag.RED -> 3
                        RiskFlag.ORANGE -> 2
                        RiskFlag.YELLOW -> 1
                        else -> 0
                    }
                }.thenByDescending { it.currentValueUsd }
            )
        var hedgeCount = 0
        for (h in hedgeHoldings) {
            if (hedgeCount >= 2) break
            val hedgeUnderlying = hedgeUnderlyingFor(h) ?: continue
            val hedgeOptType = if (h.isShort) OptionType.CALL else OptionType.PUT
            val strikeOffset = if (hedgeOptType == OptionType.PUT) -5 else 5
            val optInst = buildOptionInstrument(hedgeUnderlying, hedgeOptType, strikeOffset, hedgeExpiryWeeks)
            if (optInst.id in addedHedgeContracts) continue
            val alreadyPending = pendingOrders.any { it.instrument.id == optInst.id }
            if (alreadyPending) continue
            val optPrice = currentPriceFor(optInst.id).coerceAtLeast(0.01)
            val targetNotional = (h.currentValueUsd * 0.25).coerceAtMost(capUsd * 0.45)
            val availCash = availableMarginCashUsd()
            val units = if (availCash >= optPrice) {
                (minOf(targetNotional, availCash) / optPrice).toLong().coerceAtLeast(1L)
            } else {
                1L
            }
            addedHedgeContracts.add(optInst.id)
            hedgeCount += 1
            val strikeLabel = if (strikeOffset < 0) "$strikeOffset%" else "+$strikeOffset%"
            val hedgeAdvisor = advisorFor(TeamDepartment.RESEARCH, optInst.id)
            recs.add(
                ResearchRecommendation(
                    instrument = optInst,
                    tradeType = TradeType.BUY,
                    suggestedUnits = units,
                    confidencePct = (baseConfidence + 5).coerceAtMost(95),
                    headerTag = "Level $researchLevel • Risk Hedge • ${hedgeExpiryWeeks}W",
                    rationale = "Mitigate risk on ${h.name}: buy ${hedgeUnderlying.name} ${hedgeOptType.label} ($strikeLabel, ${hedgeExpiryWeeks}w) to cap downside.",
                    riskNote = "Risk mitigation: Protective ${hedgeOptType.label} offsets adverse moves in ${h.name}.",
                    theoryTitle = "Protective ${hedgeOptType.label} Hedge (${hedgeExpiryWeeks}W)",
                    detailedExplanation = "Investment-bank downside protection: Buying a $strikeLabel ${hedgeOptType.label} on ${hedgeUnderlying.name} for ${hedgeExpiryWeeks}w acts as portfolio insurance for your ${h.name} position, limiting drawdown while keeping your core position open.",
                    advisorEmployeeId = hedgeAdvisor?.id,
                    advisorInitials = hedgeAdvisor?.let { initialsForEmployee(it.name) }
                )
            )
        }

        // Order opportunities by largest projected profit first
        recs.addAll(opportunityRecs.sortedByDescending { it.second }.map { it.first })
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

    private fun quarterlyReportToJson(q: QuarterlyReportState): JSONObject = JSONObject().apply {
        put("quarterLabel", q.quarterLabel)
        put("officeAndPeriod", q.officeAndPeriod)
        put("startValueUsd", q.startValueUsd)
        put("investmentPnlUsd", q.investmentPnlUsd)
        put("investmentPnlPct", q.investmentPnlPct)
        put("moneyAddedAndWithdrawnUsd", q.moneyAddedAndWithdrawnUsd)
        put("endValueUsd", q.endValueUsd)
        put("weeklyValues", JSONArray().apply { q.weeklyValues.forEach { put(it.toDouble()) } })
        put("maxDrawdownPct", q.maxDrawdownPct)
        put("maxDrawdownLimitPct", q.maxDrawdownLimitPct)
        put("targetDuePct", q.targetDuePct)
        put("metQuarterTarget", q.metQuarterTarget)
        put("highlights", JSONArray().apply { q.highlights.forEach { put(it) } })
        q.topPerformer?.let { p ->
            put("topPerformer", JSONObject().apply {
                put("name", p.name)
                put("pnlUsd", p.pnlUsd)
                put("pnlPct", p.pnlPct)
            })
        }
        q.worstPerformer?.let { p ->
            put("worstPerformer", JSONObject().apply {
                put("name", p.name)
                put("pnlUsd", p.pnlUsd)
                put("pnlPct", p.pnlPct)
            })
        }
        put("pnlBySource", JSONArray().apply {
            q.pnlBySource.forEach { (k, v) ->
                put(JSONObject().apply {
                    put("name", k)
                    put("amount", v)
                })
            }
        })
        put("eventsThisQuarter", JSONArray().apply {
            q.eventsThisQuarter.forEach { e ->
                put(JSONObject().apply {
                    put("title", e.title)
                    put("subtitle", e.subtitle)
                    put("amountUsd", e.amountUsd)
                })
            }
        })
        put("marketEnvironmentLabel", q.marketEnvironmentLabel)
    }

    private fun jsonToQuarterlyReport(o: JSONObject?): QuarterlyReportState? {
        if (o == null) return null
        return try {
            val wArr = o.optJSONArray("weeklyValues") ?: JSONArray()
            val weeklyVals = (0 until wArr.length()).map { wArr.getDouble(it).toFloat() }
            val hArr = o.optJSONArray("highlights") ?: JSONArray()
            val highlights = (0 until hArr.length()).map { hArr.getString(it) }
            val top = o.optJSONObject("topPerformer")?.let {
                QuarterlyPerformerItem(it.getString("name"), it.getDouble("pnlUsd"), it.getDouble("pnlPct"))
            }
            val worst = o.optJSONObject("worstPerformer")?.let {
                QuarterlyPerformerItem(it.getString("name"), it.getDouble("pnlUsd"), it.getDouble("pnlPct"))
            }
            val sArr = o.optJSONArray("pnlBySource") ?: JSONArray()
            val sources = (0 until sArr.length()).map { i ->
                val obj = sArr.getJSONObject(i)
                obj.getString("name") to obj.getDouble("amount")
            }
            val eArr = o.optJSONArray("eventsThisQuarter") ?: JSONArray()
            val events = (0 until eArr.length()).map { i ->
                val obj = eArr.getJSONObject(i)
                QuarterlyEventItem(obj.getString("title"), obj.getString("subtitle"), obj.getDouble("amountUsd"))
            }
            QuarterlyReportState(
                quarterLabel = o.getString("quarterLabel"),
                officeAndPeriod = o.getString("officeAndPeriod"),
                startValueUsd = o.getDouble("startValueUsd"),
                investmentPnlUsd = o.getDouble("investmentPnlUsd"),
                investmentPnlPct = o.getDouble("investmentPnlPct"),
                moneyAddedAndWithdrawnUsd = o.getDouble("moneyAddedAndWithdrawnUsd"),
                endValueUsd = o.getDouble("endValueUsd"),
                weeklyValues = weeklyVals,
                maxDrawdownPct = o.getDouble("maxDrawdownPct"),
                maxDrawdownLimitPct = o.getDouble("maxDrawdownLimitPct"),
                targetDuePct = o.getDouble("targetDuePct"),
                metQuarterTarget = o.getBoolean("metQuarterTarget"),
                highlights = highlights,
                topPerformer = top,
                worstPerformer = worst,
                pnlBySource = sources,
                eventsThisQuarter = events,
                marketEnvironmentLabel = o.optString("marketEnvironmentLabel", "Easy")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun boardMeetingToJson(b: BoardMeetingState): JSONObject = JSONObject().apply {
        put("dateLabel", b.dateLabel)
        put("chairName", b.chairName)
        put("verdict", b.verdict.name)
        put("message", b.message)
        put("boardConfidence", b.boardConfidence)
        put("confidenceDeltaSinceLastMeeting", b.confidenceDeltaSinceLastMeeting)
        put("lastMeetingMonthLabel", b.lastMeetingMonthLabel)
        put("nextDueDateLabel", b.nextDueDateLabel)
        put("isEmergency", b.isEmergency)
        put("nextObjectives", JSONArray().apply {
            b.nextObjectives.forEach { obj ->
                put(JSONObject().apply {
                    put("title", obj.title)
                    put("isNew", obj.isNew)
                })
            }
        })
        put("penaltyNotes", JSONArray().apply { b.penaltyNotes.forEach { put(it) } })
    }

    private fun jsonToBoardMeeting(o: JSONObject?): BoardMeetingState? {
        if (o == null) return null
        return try {
            val verdict = BoardVerdict.entries.firstOrNull { it.name == o.optString("verdict") } ?: BoardVerdict.NEUTRAL
            val oArr = o.optJSONArray("nextObjectives") ?: JSONArray()
            val objs = (0 until oArr.length()).map { i ->
                val obj = oArr.getJSONObject(i)
                BoardMeetingObjectiveItem(obj.getString("title"), obj.optBoolean("isNew", false))
            }
            val pArr = o.optJSONArray("penaltyNotes") ?: JSONArray()
            val notes = (0 until pArr.length()).map { pArr.getString(it) }
            BoardMeetingState(
                dateLabel = o.getString("dateLabel"),
                chairName = o.getString("chairName"),
                verdict = verdict,
                message = o.getString("message"),
                boardConfidence = o.getInt("boardConfidence"),
                confidenceDeltaSinceLastMeeting = o.getInt("confidenceDeltaSinceLastMeeting"),
                lastMeetingMonthLabel = o.getString("lastMeetingMonthLabel"),
                nextDueDateLabel = o.getString("nextDueDateLabel"),
                nextObjectives = objs,
                isEmergency = o.optBoolean("isEmergency", false),
                penaltyNotes = notes
            )
        } catch (_: Exception) {
            null
        }
    }

    fun openLastWeekSummary() {
        val s = lastWeekSummary ?: return
        isReopeningLastReport = true
        latestWeekSummary = s
    }

    fun openLastQuarterlyReport() {
        val q = lastQuarterlyReport ?: return
        isReopeningLastReport = true
        quarterlyReportState = q
    }

    fun openLastBoardMeeting() {
        val b = lastBoardMeeting ?: return
        isReopeningLastReport = true
        boardMeetingState = b
    }

    fun dismissWeekSummary() {
        latestWeekSummary = null
        if (isReopeningLastReport) {
            isReopeningLastReport = false
            return
        }
        if (queuedRandomEvents.isNotEmpty() &&
            quarterlyReportState == null &&
            boardMeetingState == null &&
            gameEndState == null
        ) {
            pendingRandomEventModal = queuedRandomEvents.removeFirst()
            return
        }
        maybeTriggerReviewModal()
    }

    fun dismissGameEndModal() {
        gameEndState = null
    }

    fun dismissYearEndBonusModal() {
        yearEndBonusState = null
    }

    fun dismissBoardMeeting() {
        val meeting = boardMeetingState
        boardMeetingState = null
        if (isReopeningLastReport) {
            isReopeningLastReport = false
            return
        }
        if (meeting != null && !meeting.isEmergency && meeting.verdict != BoardVerdict.FIRED) {
            boardMeetingsSurvivedInCurrentJob += 1
            val objStatuses = evaluateObjectives()
            cumulativeObjectivesMetInJob += objStatuses.count { it.isMet }
            cumulativeObjectivesTotalInJob += objStatuses.size
            val activeTrainees = hiredTeam.filter { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
            if (activeTrainees.isNotEmpty()) {
                when (meeting.verdict) {
                    BoardVerdict.HAPPY -> {
                        val pts = (8 + (meeting.confidenceDeltaSinceLastMeeting / 5).coerceIn(0, 2)).coerceIn(8, 10)
                        skillAllocationModal = SkillAllocationModalState(
                            totalSkillPoints = pts,
                            employees = hiredTeam.toList()
                        )
                    }
                    BoardVerdict.NEUTRAL -> {
                        val pts = (5 + (meeting.confidenceDeltaSinceLastMeeting / 4).coerceIn(0, 2)).coerceIn(5, 7)
                        skillAllocationModal = SkillAllocationModalState(
                            totalSkillPoints = pts,
                            employees = hiredTeam.toList()
                        )
                    }
                    BoardVerdict.WARNING -> {
                        val severe = meeting.confidenceDeltaSinceLastMeeting <= -8 || boardConfidence < 45
                        val reqCount = (if (severe) 2 else 1).coerceAtMost(activeTrainees.size)
                        boardLayoffModal = BoardLayoffModalState(
                            requiredCount = reqCount,
                            reason = if (severe) {
                                "Poor quarterly performance has triggered a board restructuring. You must dismiss $reqCount team members."
                            } else {
                                "Underperformance this quarter prompted the board to demand $reqCount staff reduction."
                            },
                            employees = hiredTeam.toList()
                        )
                    }
                    BoardVerdict.FIRED -> Unit
                }
            }
            upsertCurrentJobToResume("In progress")
            persistCurrentGame()
        }
        maybeTriggerReviewModal()
    }

    fun dismissQuarterlyReport() {
        quarterlyReportState = null
        if (isReopeningLastReport) {
            isReopeningLastReport = false
            return
        }
        boardMeetingState = pendingBoardMeetingAfterQuarter
        if (boardMeetingState != null) {
            lastBoardMeeting = boardMeetingState
            persistCurrentGame()
        }
        pendingBoardMeetingAfterQuarter = null
    }

    fun dismissRandomEventModal() {
        val prev = pendingRandomEventModal
        pendingRandomEventModal = null
        if (prev?.template?.kind == RandomEventKind.GOOD_NEWS_CASH) {
            deferredGoodNewsCashDeltaUsd = (deferredGoodNewsCashDeltaUsd - prev.template.cashDeltaUsd).coerceAtLeast(0.0)
        }
        if (queuedRandomEvents.isNotEmpty()) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(200)
                if (pendingRandomEventModal == null && queuedRandomEvents.isNotEmpty()) {
                    pendingRandomEventModal = queuedRandomEvents.removeFirst()
                }
            }
            return
        }
        maybeTriggerReviewModal()
    }

    fun dismissStarEarnedModal() {
        starEarnedModal = null
        maybeTriggerReviewModal()
    }

    private fun maybeTriggerReviewModal() {
        if (quarterlyReportState != null ||
            latestWeekSummary != null ||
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

    fun isResearchAndRiskOutageActive(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.RESEARCH_RISK_OUTAGE && it.remainingWeeks > 0 }

    fun hasActiveRiskLimitWaiver(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.WAIVE_RISK_LIMIT && it.remainingWeeks > 0 }

    fun hasActiveBoardObjectiveWaiver(): Boolean =
        activeRandomEvents.any { it.template.kind == RandomEventKind.WAIVE_BOARD_OBJECTIVES && it.remainingWeeks > 0 }

    fun isAssetClassFrozen(cls: AssetClassType): Boolean =
        activeRandomEvents.any {
            it.template.kind == RandomEventKind.TRADING_FREEZE && it.template.frozenAssetClass == cls
        }

    fun isBoardMeetingUpcomingIn2Turns(): Boolean {
        val w1 = currentWeekIndex + 1
        val w2 = currentWeekIndex + 2
        return (w1 % 13 == 0) || (w2 % 13 == 0) || w1 >= 364
    }

    fun advanceTwoWeeks() {
        if (isBoardMeetingUpcomingIn2Turns()) return
        advanceOneWeek()
        val firstSummary = latestWeekSummary
        if (gameEndState == null &&
            boardMeetingState == null &&
            quarterlyReportState == null &&
            pendingRandomEventModal == null &&
            starEarnedModal == null
        ) {
            latestWeekSummary = null
            isReopeningLastReport = false
            advanceOneWeek()
            val secondSummary = latestWeekSummary
            if (firstSummary != null && secondSummary != null) {
                val mergedIncome = linkedMapOf<String, IncomeLineItem>()
                (firstSummary.incomeLines + secondSummary.incomeLines).forEach { line ->
                    val existing = mergedIncome[line.label]
                    mergedIncome[line.label] = if (existing == null) {
                        line
                    } else {
                        existing.copy(amountUsd = existing.amountUsd + line.amountUsd)
                    }
                }
                val baseWeek = (secondSummary.weekNumber - 2).coerceAtLeast(0)
                val combinedMovers = holdings.mapNotNull { h ->
                    val prevPrice = marketRepository.getPriceAtWeek(h.id, baseWeek)
                    val currPrice = marketRepository.getPriceAtWeek(h.id, secondSummary.weekNumber)
                    if (prevPrice <= 0.0) {
                        null
                    } else {
                        val pct = ((currPrice - prevPrice) / prevPrice) * 100.0
                        AssetMovementItem(
                            instrumentId = h.id,
                            name = h.name,
                            country = h.country,
                            changePct = pct,
                            currentPriceUsd = h.currentPriceUsd,
                            isShort = h.isShort
                        )
                    }
                }.sortedByDescending { kotlin.math.abs(it.changePct) }.take(5)

                val combinedDeltaUsd = secondSummary.fundValueUsd - firstSummary.startFundValueUsd
                val combinedDeltaPct = if (firstSummary.startFundValueUsd > 0.0) {
                    (combinedDeltaUsd / firstSummary.startFundValueUsd) * 100.0
                } else {
                    0.0
                }
                latestWeekSummary = secondSummary.copy(
                    titleOverride = "Weeks ${firstSummary.weekNumber}–${secondSummary.weekNumber} complete",
                    dateLabel = "${firstSummary.dateLabel} → ${secondSummary.dateLabel}",
                    startFundValueUsd = firstSummary.startFundValueUsd,
                    fundDeltaUsd = combinedDeltaUsd,
                    fundDeltaPct = combinedDeltaPct,
                    executedOrders = firstSummary.executedOrders + secondSummary.executedOrders,
                    incomeLines = mergedIncome.values.toList(),
                    totalIncomeUsd = firstSummary.totalIncomeUsd + secondSummary.totalIncomeUsd,
                    confidenceDelta = firstSummary.confidenceDelta + secondSummary.confidenceDelta,
                    confidenceReasons = firstSummary.confidenceReasons + secondSummary.confidenceReasons,
                    boardAlertTitle = secondSummary.boardAlertTitle ?: firstSummary.boardAlertTitle,
                    boardAlertDetails = firstSummary.boardAlertDetails + secondSummary.boardAlertDetails,
                    topMovers = combinedMovers,
                    teamUpdates = firstSummary.teamUpdates + secondSummary.teamUpdates
                )
                lastWeekSummary = latestWeekSummary
            }
        }
    }

    fun advanceOneWeek() {
        if (currentWeekIndex >= 364 || gameEndState != null || boardMeetingState != null || pendingRandomEventModal != null || starEarnedModal != null) return
        captureHomeTurnSnapshot()
        seenHomeAnimKeys.clear()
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
        var itFailedCount = 0
        var itDelayedCount = 0
        val itFailProb = when (itLevel) {
            1 -> 0.10
            2 -> 0.08
            3 -> 0.04
            4 -> 0.02
            else -> 0.0
        }
        // Execute all SELL orders first so proceeds are available, then BUY/SHORT orders
        val orderedToRun = toRun.sortedBy { if (it.type == TradeType.SELL) 0 else 1 }
        orderedToRun.forEach { order ->
            val assignedItId = hiredTeam
                .filter { it.team == TeamDepartment.IT && it.joiningWeeksRemaining == null }
                .randomOrNull()?.id
            if (itFailProb > 0.0 && kotlin.random.Random.nextDouble() < itFailProb) {
                if (assignedItId != null) {
                    hiredTeam = hiredTeam.map { emp ->
                        if (emp.id == assignedItId) {
                            emp.copy(
                                advisedTradesCount = emp.advisedTradesCount + 1,
                                itFailuresCount = emp.itFailuresCount + 1
                            )
                        } else emp
                    }
                }
                val isDelay = kotlin.random.Random.nextBoolean()
                if (isDelay) {
                    itDelayedCount += 1
                    pendingOrders = pendingOrders + order.copy(remainingWeeks = 1)
                    executedSummaries.add(
                        ExecutedOrderSummary(
                            type = order.type,
                            label = "IT delay (1w): ${order.instrument.name} deferred (IT Level $itLevel)",
                            amountUsd = 0.0,
                            isFailed = true
                        )
                    )
                } else {
                    itFailedCount += 1
                    executedSummaries.add(
                        ExecutedOrderSummary(
                            type = order.type,
                            label = "IT execution failed: ${order.instrument.name} dropped (IT Level $itLevel)",
                            amountUsd = 0.0,
                            isFailed = true
                        )
                    )
                }
                return@forEach
            }
            val err = when (order.type) {
                TradeType.BUY -> buyAsset(order.instrument, order.units, order.exitTimelineWeeks, order.advisorEmployeeId)
                TradeType.SELL -> sellAsset(order.instrument.id, order.units)
                TradeType.SHORT -> shortAsset(order.instrument, order.units, order.exitTimelineWeeks, order.advisorEmployeeId)
            }
            if (err == null) {
                val advisorId = if (order.type != TradeType.SELL) order.advisorEmployeeId else null
                hiredTeam = hiredTeam.map { emp ->
                    when (emp.id) {
                        advisorId -> emp.copy(advisedTradesCount = emp.advisedTradesCount + 1)
                        assignedItId -> emp.copy(advisedTradesCount = emp.advisedTradesCount + 1)
                        else -> emp
                    }
                }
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
            } else {
                val fineUsd = 100_000.0
                cashUsd = (cashUsd - fineUsd).coerceAtLeast(0.0)
                val verb = when (order.type) {
                    TradeType.BUY -> "Buy"
                    TradeType.SELL -> "Sell"
                    TradeType.SHORT -> "Short"
                }
                executedSummaries.add(
                    ExecutedOrderSummary(
                        type = order.type,
                        label = "Failed trade ($verb ${String.format(Locale.US, "%,d", order.units)} ${order.instrument.name}): $100K fine — watch your orders",
                        amountUsd = -fineUsd,
                        isFailed = true
                    )
                )
            }
        }
        if (itFailedCount + itDelayedCount > 0) {
            itTradeFailureModal = ItTradeFailureModalState(
                title = "IT Execution Disruption",
                message = "Low IT infrastructure (Level $itLevel) caused $itFailedCount failed and $itDelayedCount delayed order(s) this week.",
                itLevel = itLevel,
                failedCount = itFailedCount,
                delayedCount = itDelayedCount
            )
        }

        // 2. Apply active macro regime shocks, mark-to-market holdings & update Risk/Research
        val activeMacroShocks = activeRandomEvents.filter { it.template.kind == RandomEventKind.MACRO_SHOCK }
        if (activeMacroShocks.isNotEmpty()) {
            activeMacroShocks.forEach { ev ->
                val classMults = ev.template.macroClassMultipliers
                if (classMults.isNotEmpty()) {
                    instruments.forEach { inst ->
                        val weeklyShock = classMults[inst.assetClass] ?: 0.0
                        if (weeklyShock != 0.0) {
                            val cur = assetEntropyMultipliers[inst.id] ?: 1.0
                            assetEntropyMultipliers[inst.id] = (cur * (1.0 + weeklyShock)).coerceAtLeast(0.1)
                        }
                    }
                }
            }
        }
        refreshHoldingsMarkToMarket()
        // Auto-settle any expired Option contracts
        val expiredOptions = holdings.filter {
            it.assetClass == AssetClassType.OPTIONS &&
                it.expiryWeekIndex != null &&
                it.expiryWeekIndex <= currentWeekIndex &&
                it.underlyingId != null &&
                it.optionType != null
        }
        if (expiredOptions.isNotEmpty()) {
            val expiredIds = expiredOptions.map { it.id }.toSet()
            holdings = holdings.filterNot { it.id in expiredIds }
            expiredOptions.forEach { h ->
                val spot = currentPriceFor(h.underlyingId!!)
                val intrinsic = OptionPricingEngine.intrinsicValue(
                    spot = spot,
                    strike = h.strikePriceUsd,
                    isCall = (h.optionType == OptionType.CALL)
                )
                val proceeds = h.units * intrinsic
                val realized = proceeds - (h.units * h.avgCostUsd)
                if (h.advisorEmployeeId != null && !h.advisorLossCounted && realized < 0.0) {
                    hiredTeam = hiredTeam.map { emp ->
                        if (emp.id == h.advisorEmployeeId) emp.copy(itFailuresCount = emp.itFailuresCount + 1) else emp
                    }
                }
                cashUsd += proceeds
                trades = trades + TradeRecord(
                    instrumentId = h.id,
                    type = TradeType.SELL,
                    weekIndex = currentWeekIndex,
                    dateLabel = currentFullDateLabel(),
                    units = h.units,
                    priceUsd = intrinsic,
                    realizedPnlUsd = realized
                )
                executedSummaries.add(
                    ExecutedOrderSummary(
                        type = if (proceeds > 0.0) TradeType.BUY else TradeType.SELL,
                        label = if (proceeds > 0.0) {
                            "Option settled ITM: ${h.name}"
                        } else {
                            "Option expired worthless: ${h.name}"
                        },
                        amountUsd = proceeds,
                        isFailed = proceeds <= 0.0
                    )
                )
            }
        }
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
        val expenseLines = mutableListOf<IncomeLineItem>()
        var totalWeeklyExpensesUsd = 0.0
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
            val monthlyPayrollUsd = hiredTeam.filter { it.joiningWeeksRemaining == null }.sumOf { it.annualSalaryUsd / 12.0 }
            if (monthlyPayrollUsd >= 1.0) {
                cashUsd = (cashUsd - monthlyPayrollUsd).coerceAtLeast(0.0)
                totalWeeklyExpensesUsd += monthlyPayrollUsd
                teamExpenseYtdUsd += monthlyPayrollUsd
                expenseLines.add(IncomeLineItem("Team payroll (monthly)", monthlyPayrollUsd))
            }
        }

        // 4. Jan 1 year rollover: settle annual bonus, declare year-end bonus modal, and reset annual target baseline
        val currentTotal = totalFundValueUsd()
        if (newDate.year > currentCalendarYear) {
            val completedYear = currentCalendarYear
            val targetPct = effectiveTargetAnnualReturnPct()
            val yearTarget = yearStartFundValueUsd * (1.0 + targetPct / 100.0)
            val excessProfit = (currentTotal - yearTarget).coerceAtLeast(0.0)
            val bonusRate = offer?.bonusRatePct ?: 0.0
            val yearBonusUsd = if (currentTotal > yearTarget && offer != null) {
                excessProfit * (bonusRate / 100.0)
            } else {
                0.0
            }
            bonusEarnedUsd += yearBonusUsd
            val actualRetPct = if (yearStartFundValueUsd > 0.0) {
                ((currentTotal - yearStartFundValueUsd) / yearStartFundValueUsd) * 100.0
            } else {
                0.0
            }
            if (currentDifficulty() != GameDifficulty.EASY && actualRetPct > targetPct + 10.0) {
                val step = if (currentDifficulty() == GameDifficulty.HARD) 3.0 else 2.0
                targetEscalationPct += step
            }
            yearEndBonusState = YearEndBonusState(
                completedYear = completedYear,
                officeName = offer?.officeName ?: "Family Office",
                startFundValueUsd = yearStartFundValueUsd,
                endFundValueUsd = currentTotal,
                targetFundValueUsd = yearTarget,
                targetReturnPct = targetPct,
                actualReturnPct = actualRetPct,
                excessProfitUsd = excessProfit,
                bonusRatePct = bonusRate,
                bonusEarnedUsd = yearBonusUsd,
                totalSalaryToDateUsd = salaryEarnedUsd,
                totalCareerEarningsUsd = totalCareerEarningsUsd()
            )
            val annualGrowthUsd = (currentTotal - yearStartFundValueUsd).coerceAtLeast(0.0)
            val empPoolUsd = annualGrowthUsd * 0.01
            val willShowBonusModal = empPoolUsd >= 1000.0 && hiredTeam.any { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
            hiredTeam = hiredTeam.map { emp ->
                if (!willShowBonusModal && emp.noticeWeeksRemaining == null && emp.joiningWeeksRemaining == null) {
                    val hikePct = 5 + kotlin.random.Random.nextInt(6) // 5% to 10%
                    val hikedSalary = kotlin.math.round(emp.annualSalaryUsd * (1.0 + hikePct / 100.0) / 1000.0).toLong() * 1000L
                    emp.copy(annualSalaryUsd = hikedSalary, yearSkillGained = 0.0)
                } else {
                    emp.copy(yearSkillGained = 0.0)
                }
            }
            if (willShowBonusModal) {
                employeeBonusModal = EmployeeBonusModalState(
                    completedYear = completedYear,
                    fundGrowthUsd = annualGrowthUsd,
                    totalPoolUsd = empPoolUsd,
                    employees = hiredTeam.toList()
                )
            }
            teamExpenseYtdUsd = 0.0
            attritionEventsThisYear = 0
            currentCalendarYear = newDate.year
            yearStartFundValueUsd = currentTotal
            annualTargetHitInYear = false
            wasAboveAnnualTargetLastWeek = false
        }

        val departedEmployees = advanceTeamWeeklyMechanics()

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
        departedEmployees.forEach { emp ->
            weeklyDelta -= 2
            confidenceReasons.add("-2 ${emp.name} (${emp.team.label}) left the firm")
        }
        val filledTeamSlots = hiredTeam.count { it.noticeWeeksRemaining == null }
        val vacantTeamSlots = (6 - filledTeamSlots).coerceAtLeast(0)
        if (vacantTeamSlots > 0) {
            weeklyDelta -= vacantTeamSlots
            confidenceReasons.add("-$vacantTeamSlots Vacant team ${if (vacantTeamSlots == 1) "slot" else "slots"} ($vacantTeamSlots of 6 unfilled)")
        }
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
        val targetPct = effectiveTargetAnnualReturnPct()
        val pacePct = targetPct * (weeksInYear / 52.0)
        val actualYtdPct = if (yearStartFundValueUsd > 0.0) {
            ((currentTotal - yearStartFundValueUsd) / yearStartFundValueUsd) * 100.0
        } else {
            0.0
        }
        val isAboveTarget = currentTotal >= currentYearTargetValueUsd()
        when {
            isAboveTarget && !annualTargetHitInYear -> {
                annualTargetHitInYear = true
                weeklyDelta += 5
                confidenceReasons.add("+5 Annual return target reached!")
            }
            isAboveTarget && !wasAboveAnnualTargetLastWeek -> {
                weeklyDelta += 1
                confidenceReasons.add("+1 Annual return target reclaimed")
            }
            isAboveTarget -> {
                // Remains above target: 0 confidence change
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
        wasAboveAnnualTargetLastWeek = isAboveTarget

        // 3. Big Weekly Move Reactions
        val weeklyReturnPct = if (prevWeekTotalUsd > 0.0) {
            ((currentTotal - prevWeekTotalUsd) / prevWeekTotalUsd) * 100.0
        } else {
            0.0
        }
        if (weeklyReturnPct >= 2.0) {
            weeklyDelta += 1
            confidenceReasons.add("+1 Strong week (+${String.format(Locale.US, "%.1f", weeklyReturnPct)}%)")
        } else if (weeklyReturnPct <= -3.0) {
            weeklyDelta -= 2
            confidenceReasons.add("-2 Sharp weekly drop (${String.format(Locale.US, "%.1f", weeklyReturnPct)}%)")
        }

        // Track monthly & weekly job risk-objective breaches (-1 confidence per week per breached criterion)
        val safePct = safeAssetsWeightPct()
        val minSafePct = offer?.minSafeAssetsPct ?: 0.0
        val maxSinglePct = offer?.maxSingleHoldingPct ?: 100.0
        val maxCryptoPct = offer?.maxCryptoPct ?: 100.0
        val maxHoldPct = largestHoldingWeightPct()
        val cryptoPct = cryptoWeightPct()
        val portRiskFlag = overallPortfolioRiskFlag()

        val riskBreaches = mutableListOf<String>()
        if (inCurrentDrawdownBreach) riskBreaches.add("6m fall limit")
        if (safePct < minSafePct) riskBreaches.add("safe assets min")
        if (offer != null && maxHoldPct > maxSinglePct) riskBreaches.add("max holding")
        if (offer != null && cryptoPct > maxCryptoPct) riskBreaches.add("crypto cap")
        if (portRiskFlag == RiskFlag.RED) riskBreaches.add("RED portfolio risk")

        if (riskBreaches.isNotEmpty() && hasActiveRiskLimitWaiver()) {
            riskBreaches.removeAt(0)
        }
        if (riskBreaches.isNotEmpty()) {
            hadRiskBreachThisMonth = true
            riskBreaches.forEach { breach ->
                weeklyDelta -= 1
                confidenceReasons.add("-1 Risk limit not met: $breach")
            }
        }
        val isHighRiskRed = portRiskFlag == RiskFlag.RED
        if (isHighRiskRed) {
            consecutiveRedRiskWeeks += 1
            if (consecutiveRedRiskWeeks >= 6 && (consecutiveRedRiskWeeks - 6) % 3 == 0) {
                weeklyDelta -= 2
                confidenceReasons.add("-2 Portfolio stayed RED risk for ${consecutiveRedRiskWeeks} weeks")
            }
        } else {
            consecutiveRedRiskWeeks = 0
        }

        // 4. Monthly Check (every 4 weeks): Objectives + Risk-Discipline Streak (with Target-Beat Waiver)
        val beatTargetPace = actualYtdPct >= pacePct
        val missedDirectionalCount = objStatuses.zip(objectives).count { (s, o) ->
            !s.isMet && o.groupName == "SPECIFIC_TRADE"
        }
        val paceWaived = if (beatTargetPace) missedDirectionalCount.coerceAtMost(2) else 0
        val eventObjWaived = if (hasActiveBoardObjectiveWaiver()) 2 else 0
        val waivedMissedCount = (paceWaived + eventObjWaived).coerceAtMost(missedCount)
        val effectiveMetCount = (metCount + waivedMissedCount).coerceAtMost(objStatuses.size)
        val effectiveMissedCount = (missedCount - waivedMissedCount).coerceAtLeast(0)

        if (currentWeekIndex % 4 == 0) {
            monthlyChecksSinceBoardMeeting += 1
            if (monthlyChecksSinceBoardMeeting <= 2 && monthStartFundValueUsd > 0.0) {
                val monthlyGrowthPct = ((currentTotal - monthStartFundValueUsd) / monthStartFundValueUsd) * 100.0
                val growthBonus = when {
                    monthlyGrowthPct > 20.0 -> 10
                    monthlyGrowthPct > 10.0 -> 5
                    monthlyGrowthPct > 5.0 -> 2
                    else -> 0
                }
                if (growthBonus > 0) {
                    weeklyDelta += growthBonus
                    confidenceReasons.add("+$growthBonus Monthly growth (+${String.format(Locale.US, "%.1f", monthlyGrowthPct)}%)")
                }
            }
            monthStartFundValueUsd = currentTotal

            val objDelta = when {
                effectiveMetCount > effectiveMissedCount -> (effectiveMetCount - effectiveMissedCount).coerceAtMost(2)
                effectiveMissedCount > effectiveMetCount -> -(effectiveMissedCount - effectiveMetCount).coerceAtMost(2)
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
                quarterCashFlowNetUsd -= withdrawn
                quarterEventsLog.add(
                    QuarterlyEventItem(
                        reasonLabel,
                        "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · withdrawn",
                        -withdrawn
                    )
                )
                boardAlertDetails.add("$reasonLabel: ${formatMillions(withdrawn)} withdrawn from cash")
            } else {
                boardAlertDetails.add("$reasonLabel: no liquid cash available to withdraw")
            }
        }

        // 5. 3-Month (Quarterly) Board Review Swing (every 13 weeks)
        if (currentWeekIndex % 13 == 0) {
            monthlyChecksSinceBoardMeeting = 0
            monthStartFundValueUsd = currentTotal
            val waivedObjectiveCheck = beatTargetPace && metCount < 3 && effectiveMetCount >= 3
            val checks = listOf(
                beatTargetPace,
                maxDrawdown6mPct <= maxFallLimit,
                overallPortfolioRiskFlag() != RiskFlag.RED,
                effectiveMetCount >= 3
            )
            val passedCount = checks.count { it }
            val failedCount = checks.size - passedCount
            when {
                failedCount == 0 -> {
                    val outperformancePct = (actualYtdPct - pacePct).coerceAtLeast(0.0)
                    val returnScore = (outperformancePct * 1.5).toInt().coerceIn(0, 8)
                    val objScore = when {
                        objStatuses.isNotEmpty() && effectiveMetCount >= objStatuses.size -> 2
                        effectiveMetCount >= 4 -> 1
                        else -> 0
                    }
                    val riskScore = if (portRiskFlag == RiskFlag.GREEN) 2 else 0
                    val drawdownScore = when {
                        maxDrawdown6mPct <= maxFallLimit * 0.5 -> 3
                        maxDrawdown6mPct < maxFallLimit -> 1
                        else -> 0
                    }
                    val boardBonus = (returnScore + objScore + riskScore + drawdownScore).coerceIn(0, 15)
                    weeklyDelta += boardBonus
                    confidenceReasons.add("+$boardBonus 3M Board Review: all 4 checks passed")
                    if (waivedObjectiveCheck) {
                        confidenceReasons.add("Target-beat waiver applied to missed directional objective(s)")
                    }
                    val added = (currentTotal * 0.05).coerceAtLeast(0.0)
                    cashUsd += added
                    startCapitalUsd += added
                    yearStartFundValueUsd += added
                    peakFundValue6mUsd += added
                    quarterCashFlowNetUsd += added
                    quarterEventsLog.add(QuarterlyEventItem("Board capital injection", "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · all checks passed", added))
                    boardAlertTitle = "Quarterly Board Review: Passed"
                    boardAlertDetails.add("All 4 board checks passed (+$boardBonus confidence)")
                    if (waivedObjectiveCheck) {
                        boardAlertDetails.add("Target beaten: board waived missed directional objective(s)")
                    }
                    boardAlertDetails.add("Board injected +5% new capital (${formatMillions(added)})")
                }
                failedCount == 1 -> {
                    val shortfallPct = (pacePct - actualYtdPct).coerceAtLeast(0.0)
                    val boardPenalty = if (shortfallPct < 0.5 && portRiskFlag != RiskFlag.RED && maxDrawdown6mPct <= maxFallLimit) {
                        0
                    } else {
                        (2 + (shortfallPct * 0.5).toInt()).coerceIn(0, 5)
                    }
                    weeklyDelta -= boardPenalty
                    confidenceReasons.add("-$boardPenalty 3M Board Review: 1 check failed (warning)")
                    boardAlertTitle = "Quarterly Board Review: Warning"
                    boardAlertDetails.add("1 of 4 board checks failed (-$boardPenalty confidence)")
                }
                failedCount == 2 -> {
                    val shortfallPct = (pacePct - actualYtdPct).coerceAtLeast(0.0)
                    val boardPenalty = (6 + (shortfallPct * 0.5).toInt()).coerceIn(6, 10)
                    weeklyDelta -= boardPenalty
                    confidenceReasons.add("-$boardPenalty 3M Board Review: 2 checks failed")
                    boardAlertTitle = "Quarterly Board Review: Penalty"
                    boardAlertDetails.add("2 of 4 board checks failed (-$boardPenalty confidence)")
                    withdrawCapitalPct(0.10, "10% capital withdrawal")
                }
                else -> {
                    val shortfallPct = (pacePct - actualYtdPct).coerceAtLeast(0.0)
                    val boardPenalty = (11 + (shortfallPct * 0.5).toInt() + if (failedCount == 4) 1 else 0).coerceIn(11, 15)
                    weeklyDelta -= boardPenalty
                    confidenceReasons.add("-$boardPenalty 3M Board Review: $failedCount checks failed")
                    boardAlertTitle = "Quarterly Board Review: Severe Penalty"
                    boardAlertDetails.add("$failedCount of 4 board checks failed (-$boardPenalty confidence)")
                    withdrawCapitalPct(0.15, "15% capital withdrawal")
                    if (pendingOrders.isNotEmpty()) {
                        pendingOrders = emptyList()
                        boardAlertDetails.add("Queued orders frozen by board")
                    }
                }
            }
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
                        quarterCashFlowNetUsd -= tmpl.requiredCashUsd
                        quarterEventsLog.add(QuarterlyEventItem(tmpl.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · settled", -tmpl.requiredCashUsd))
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

        // Trigger a new random event (at least 3 per 13-week quarter; Risk & Research outage at least once per 25 weeks)
        val outageDue = (currentWeekIndex - lastRiskResearchOutageWeekIndex) >= 25 &&
            !isResearchAndRiskOutageActive() &&
            currentWeekIndex % 13 != 0
        val weekInQuarter = currentWeekIndex % 13
        val remainingNonMeetingWeeks = if (weekInQuarter == 0) 0 else (13 - weekInQuarter)
        val neededInQuarter = (3 - quarterRandomEventCount).coerceAtLeast(0)
        val quarterQuotaDue = neededInQuarter > 0 &&
            remainingNonMeetingWeeks <= neededInQuarter &&
            currentWeekIndex % 13 != 0

        val maxItOutages = when (itLevel) {
            1 -> 5
            2 -> 3
            3 -> 2
            4 -> 1
            else -> 0
        }
        val itOutageAllowedThisWeek = itOutagesThisQuarter < maxItOutages &&
            !(itLevel == 3 && (weekInQuarter in 1..3 || weekInQuarter in 10..12))
        val itOutageProb = when (itLevel) {
            1 -> if (weekInQuarter in 10..12) 0.45 else 0.16
            2 -> 0.15
            3 -> 0.12
            4 -> 0.08
            else -> 0.0
        }
        val itOutageTriggered = !outageDue &&
            !isTradingSystemDown() &&
            currentWeekIndex >= 2 &&
            currentWeekIndex % 13 != 0 &&
            itOutageAllowedThisWeek &&
            kotlin.random.Random.nextDouble() < itOutageProb

        if (outageDue) {
            val outageCandidate = RandomEventCatalog.all
                .filter { it.kind == RandomEventKind.RESEARCH_RISK_OUTAGE }
                .randomOrNull()
            if (outageCandidate != null) {
                lastRiskResearchOutageWeekIndex = currentWeekIndex
                lastRandomEventWeekIndex = currentWeekIndex
                quarterRandomEventCount += 1
                activeRandomEvents = activeRandomEvents + ActiveRandomEvent(outageCandidate, outageCandidate.durationWeeks)
                quarterEventsLog.add(QuarterlyEventItem(outageCandidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · ${outageCandidate.durationWeeks}w", 0.0))
                queuedRandomEvents.addLast(RandomEventModalState(outageCandidate, cashUsd, cashUsd))
            }
        } else if (itOutageTriggered) {
            val techCandidate = RandomEventCatalog.all
                .filter { it.kind == RandomEventKind.TECH_FAILURE }
                .randomOrNull()
            if (techCandidate != null) {
                itOutagesThisQuarter += 1
                lastRandomEventWeekIndex = currentWeekIndex
                quarterRandomEventCount += 1
                activeRandomEvents = activeRandomEvents + ActiveRandomEvent(techCandidate, techCandidate.durationWeeks)
                quarterEventsLog.add(QuarterlyEventItem(techCandidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · IT Lv $itLevel outage", 0.0))
                queuedRandomEvents.addLast(RandomEventModalState(techCandidate, cashUsd, cashUsd))
            }
        } else if (currentWeekIndex >= 2 &&
            currentWeekIndex % 13 != 0 &&
            (quarterQuotaDue || ((currentWeekIndex - lastRandomEventWeekIndex) >= 3 && activeRandomEvents.size < 2))
        ) {
            if (quarterQuotaDue || kotlin.random.Random.nextDouble() < 0.30) {
                val activeIds = activeRandomEvents.map { it.template.id }.toSet()
                val frozenClasses = activeRandomEvents.mapNotNull { it.template.frozenAssetClass }.toSet()
                val candidate = RandomEventCatalog.all
                    .filter {
                        it.id !in activeIds &&
                            (it.frozenAssetClass == null || it.frozenAssetClass !in frozenClasses) &&
                            (it.kind != RandomEventKind.CYBER_ATTACK || itLevel < 5) &&
                            (it.kind != RandomEventKind.TECH_FAILURE || itOutageAllowedThisWeek) &&
                            (it.kind != RandomEventKind.MACRO_SHOCK || currentDifficulty() != GameDifficulty.EASY) &&
                            (it.kind != RandomEventKind.DIFFICULTY_SURGE || currentDifficulty() != GameDifficulty.HARD) &&
                            (it.kind != RandomEventKind.KEY_PERSON_DEPARTURE ||
                                (it.upgradeTarget == "RESEARCH" && researchLevel > 2) ||
                                (it.upgradeTarget == "RISK" && riskLevel > 2))
                    }
                    .randomOrNull()
                if (candidate != null) {
                    lastRandomEventWeekIndex = currentWeekIndex
                    quarterRandomEventCount += 1
                    if (candidate.kind == RandomEventKind.RESEARCH_RISK_OUTAGE) {
                        lastRiskResearchOutageWeekIndex = currentWeekIndex
                    }
                    if (candidate.kind == RandomEventKind.GOOD_NEWS_CASH) {
                        val before = cashUsd
                        cashUsd += candidate.cashDeltaUsd
                        startCapitalUsd += candidate.cashDeltaUsd
                        yearStartFundValueUsd += candidate.cashDeltaUsd
                        peakFundValue6mUsd += candidate.cashDeltaUsd
                        quarterCashFlowNetUsd += candidate.cashDeltaUsd
                        quarterEventsLog.add(QuarterlyEventItem(candidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · added to cash", candidate.cashDeltaUsd))
                        deferredGoodNewsCashDeltaUsd += candidate.cashDeltaUsd
                        queuedRandomEvents.addLast(RandomEventModalState(candidate, before, cashUsd))
                    } else if (candidate.kind == RandomEventKind.CONFIDENCE_EVENT) {
                        weeklyDelta += candidate.confidenceDelta
                        val deltaLabel = if (candidate.confidenceDelta >= 0) "+${candidate.confidenceDelta}" else "${candidate.confidenceDelta}"
                        confidenceReasons.add("$deltaLabel ${candidate.title}")
                        quarterEventsLog.add(QuarterlyEventItem(candidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · $deltaLabel confidence", 0.0))
                        queuedRandomEvents.addLast(RandomEventModalState(candidate, cashUsd, cashUsd))
                    } else if (candidate.kind == RandomEventKind.GOOD_NEWS_UPGRADE) {
                        if (candidate.upgradeTarget == "RISK") {
                            if (riskLevel < 5) {
                                riskLevel += 1
                                selectedRiskHorizonWeeks = lookaheadWeeksForLevel(riskLevel)
                                refreshRiskAndResearch()
                            }
                        } else {
                            if (researchLevel < 5) {
                                researchLevel += 1
                                selectedResearchHorizonWeeks = lookaheadWeeksForLevel(researchLevel)
                                refreshRiskAndResearch()
                            }
                        }
                        quarterEventsLog.add(QuarterlyEventItem(candidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · free +1 level", 0.0))
                        queuedRandomEvents.addLast(RandomEventModalState(candidate, cashUsd, cashUsd))
                    } else if (candidate.kind == RandomEventKind.KEY_PERSON_DEPARTURE) {
                        if (candidate.upgradeTarget == "RISK") {
                            riskLevel = (if (riskLevel >= 5) 3 else 2).coerceAtMost(riskLevel)
                            selectedRiskHorizonWeeks = selectedRiskHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(riskLevel))
                        } else {
                            researchLevel = (if (researchLevel >= 5) 3 else 2).coerceAtMost(researchLevel)
                            selectedResearchHorizonWeeks = selectedResearchHorizonWeeks.coerceAtMost(lookaheadWeeksForLevel(researchLevel))
                        }
                        refreshRiskAndResearch()
                        activeRandomEvents = activeRandomEvents + ActiveRandomEvent(candidate, candidate.durationWeeks)
                        quarterEventsLog.add(QuarterlyEventItem(candidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · ${candidate.durationWeeks}w freeze", 0.0))
                        queuedRandomEvents.addLast(RandomEventModalState(candidate, cashUsd, cashUsd))
                    } else {
                        activeRandomEvents = activeRandomEvents + ActiveRandomEvent(candidate, candidate.durationWeeks)
                        if (candidate.requiredCashUsd <= 0.0) {
                            quarterEventsLog.add(QuarterlyEventItem(candidate.title, "${newDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))} · ${candidate.durationWeeks}w", 0.0))
                        }
                        queuedRandomEvents.addLast(RandomEventModalState(candidate, cashUsd, cashUsd))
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

        quarterIncomeUsd += totalWeeklyIncomeUsd
        val updatedTotal = totalFundValueUsd()
        quarterWeeklyValues.add(updatedTotal.toFloat())
        recentWeeklyFundValues.add(updatedTotal)
        while (recentWeeklyFundValues.size > 5) {
            recentWeeklyFundValues.removeAt(0)
        }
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

        val isQuarterlyMeeting = currentWeekIndex % 13 == 0
        val isEmergencyMeeting = boardAlertTitle?.contains("Emergency") == true
        if (isQuarterlyMeeting || isEmergencyMeeting) {
            val nextDueStr = startDate.plusWeeks(((currentWeekIndex / 13 + 1) * 13).toLong())
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.US))

            val nextObjItems: List<BoardMeetingObjectiveItem> = if (isQuarterlyMeeting && objectives.isNotEmpty()) {
                val retained = objectives.take(3)
                val retainedIds = retained.map { it.id }.toSet()
                val updated = ObjectiveRepository.selectCompatibleObjectives(
                    pool = cachedAllObjectives.filter { !it.requiresHolding },
                    existing = retained,
                    riskAppetite = offer?.riskAppetite ?: "LOW",
                    totalCount = 5,
                    marketFilter = { cand -> isObjectiveMarketAligned(cand) }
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
                BoardVerdict.HAPPY -> "Excellent quarter. You beat our target and respected every limit. We are very pleased."
                BoardVerdict.NEUTRAL -> "A steady quarter. You stayed within limits, but we expect more progress from here."
                BoardVerdict.WARNING -> if (isEmergencyMeeting) {
                    "Emergency review triggered by a 20%+ fund loss. We have tightened controls and pulled capital."
                } else {
                    "We are concerned. You missed the quarterly target. Improve by next review or your role is at risk."
                }
                BoardVerdict.FIRED -> "The board has lost confidence in you. Your contract ends today."
            }

            val meetingObj = BoardMeetingState(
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

            if (isQuarterlyMeeting) {
                val qStartVal = quarterStartFundValueUsd.takeIf { it > 0.0 } ?: startCapitalUsd
                val invPnlUsd = updatedTotal - qStartVal - quarterCashFlowNetUsd
                val invPnlPct = if (qStartVal > 0.0) (invPnlUsd / qStartVal) * 100.0 else 0.0
                val qTargetPct = effectiveTargetAnnualReturnPct() / 4.0
                val qNum = ((newDate.monthValue - 1) / 3) + 1
                val qStartDate = startDate.plusWeeks((currentWeekIndex - 13).coerceAtLeast(0).toLong())
                val periodSub = "${offer?.officeName ?: "Family Office"} · ${qStartDate.format(DateTimeFormatter.ofPattern("MMM", Locale.US))} — ${newDate.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.US))}"

                val qStartWeek = (currentWeekIndex - 13).coerceAtLeast(0)
                val qTrades = trades.filter { it.weekIndex in (qStartWeek + 1)..currentWeekIndex }
                val realizedByInst = qTrades.groupBy { it.instrumentId }.mapValues { (_, list) ->
                    list.sumOf { it.realizedPnlUsd }
                }
                val openByInst = holdings.groupBy { it.id }.mapValues { (_, list) ->
                    list.sumOf { it.openPnlUsd }
                }
                val allInstIds = (openByInst.keys + realizedByInst.keys + quarterStartOpenPnlByInstrument.keys).distinct()
                val instById = instruments.associateBy { it.id }
                val quarterPnlByInst: Map<String, Double> = allInstIds.associateWith { id ->
                    (openByInst[id] ?: 0.0) + (realizedByInst[id] ?: 0.0) - (quarterStartOpenPnlByInstrument[id] ?: 0.0)
                }
                val performers = allInstIds.mapNotNull { id ->
                    val qPnl = quarterPnlByInst[id] ?: 0.0
                    if (kotlin.math.abs(qPnl) < 1.0 && !openByInst.containsKey(id)) return@mapNotNull null
                    val holdingList = holdings.filter { it.id == id }
                    val name = holdingList.firstOrNull()?.name ?: instById[id]?.name ?: id
                    val basisUsd = if (holdingList.isNotEmpty()) {
                        holdingList.sumOf { it.avgCostUsd * it.units }.coerceAtLeast(1.0)
                    } else {
                        qTrades.filter { it.instrumentId == id }
                            .maxOfOrNull { it.units * it.priceUsd }
                            ?.coerceAtLeast(1.0) ?: 1.0
                    }
                    QuarterlyPerformerItem(name, qPnl, (qPnl / basisUsd) * 100.0)
                }.sortedByDescending { it.pnlUsd }
                val topH = performers.firstOrNull()
                val worstH = performers.lastOrNull()
                fun pnlFor(vararg classes: AssetClassType): Double =
                    allInstIds.filter { id ->
                        val cls = holdings.firstOrNull { it.id == id }?.assetClass ?: instById[id]?.assetClass
                        cls in classes
                    }.sumOf { quarterPnlByInst[it] ?: 0.0 }
                val sources = listOf(
                    "Shares" to pnlFor(AssetClassType.SHARES),
                    "Bonds" to pnlFor(AssetClassType.BONDS),
                    "Commodities" to pnlFor(AssetClassType.COMMODITIES),
                    "Crypto" to pnlFor(AssetClassType.CRYPTO),
                    "FX" to pnlFor(AssetClassType.FX),
                    "Property and business" to pnlFor(AssetClassType.PROPERTY, AssetClassType.BUSINESS, AssetClassType.STARTUPS),
                    "Income" to quarterIncomeUsd
                )
                val bestSrc = sources.maxByOrNull { it.second }
                val highlights = buildList {
                    if (bestSrc != null && kotlin.math.abs(bestSrc.second) >= 1000.0) {
                        val verb = if (bestSrc.second >= 0.0) "added" else "lost"
                        add("${bestSrc.first} $verb ${formatMillions(kotlin.math.abs(bestSrc.second))} this quarter.")
                    }
                    add(if (maxDrawdown6mPct <= maxFallLimit) "Drawdown stayed within your ${maxFallLimit.toInt()}% limit." else "Drawdown breached your ${maxFallLimit.toInt()}% limit.")
                    if (quarterIncomeUsd >= 1.0) {
                        add("Income earned: ${formatMillions(quarterIncomeUsd)}.")
                    }
                }

                quarterlyReportState = QuarterlyReportState(
                    quarterLabel = "Q$qNum ${newDate.year}",
                    officeAndPeriod = periodSub,
                    startValueUsd = qStartVal,
                    investmentPnlUsd = invPnlUsd,
                    investmentPnlPct = invPnlPct,
                    moneyAddedAndWithdrawnUsd = quarterCashFlowNetUsd,
                    endValueUsd = updatedTotal,
                    weeklyValues = quarterWeeklyValues.toList(),
                    maxDrawdownPct = maxDrawdown6mPct,
                    maxDrawdownLimitPct = maxFallLimit,
                    targetDuePct = qTargetPct,
                    metQuarterTarget = invPnlPct >= qTargetPct,
                    highlights = highlights,
                    topPerformer = topH,
                    worstPerformer = worstH,
                    pnlBySource = sources,
                    eventsThisQuarter = quarterEventsLog.toList(),
                    marketEnvironmentLabel = currentDifficulty().label
                )
                lastQuarterlyReport = quarterlyReportState
                pendingBoardMeetingAfterQuarter = meetingObj

                // Reset quarterly & drawdown trackers for the next quarter
                quarterStartFundValueUsd = updatedTotal
                quarterCashFlowNetUsd = 0.0
                quarterIncomeUsd = 0.0
                quarterRandomEventCount = 0
                monthStartFundValueUsd = updatedTotal
                monthlyChecksSinceBoardMeeting = 0
                itOutagesThisQuarter = 0
                quarterWeeklyValues.clear()
                quarterWeeklyValues.add(updatedTotal.toFloat())
        recentWeeklyFundValues.add(updatedTotal)
        while (recentWeeklyFundValues.size > 5) {
            recentWeeklyFundValues.removeAt(0)
        }
                quarterEventsLog.clear()
                quarterStartOpenPnlByInstrument.clear()
                holdings.forEach { h ->
                    quarterStartOpenPnlByInstrument[h.id] =
                        (quarterStartOpenPnlByInstrument[h.id] ?: 0.0) + h.openPnlUsd
                }
                peakFundValue6mUsd = updatedTotal
                maxDrawdown6mPct = 0.0
                wasInDrawdownBreach = false
            } else {
                boardMeetingState = meetingObj
                lastBoardMeeting = meetingObj
            }
            persistCurrentGame()
            return
        }

        val prevWeek = (currentWeekIndex - 1).coerceAtLeast(0)
        val topMovers = holdings.mapNotNull { h ->
            val prevPrice = marketRepository.getPriceAtWeek(h.id, prevWeek)
            val currPrice = marketRepository.getPriceAtWeek(h.id, currentWeekIndex)
            if (prevPrice <= 0.0) {
                null
            } else {
                val pct = ((currPrice - prevPrice) / prevPrice) * 100.0
                AssetMovementItem(
                    instrumentId = h.id,
                    name = h.name,
                    country = h.country,
                    changePct = pct,
                    currentPriceUsd = h.currentPriceUsd,
                    isShort = h.isShort
                )
            }
        }.sortedByDescending { kotlin.math.abs(it.changePct) }.take(5)

        persistCurrentGame()
        val turnDeltaUsd = updatedTotal - prevWeekTotalUsd
        val turnDeltaPct = if (prevWeekTotalUsd > 0.0) (turnDeltaUsd / prevWeekTotalUsd) * 100.0 else 0.0
        latestWeekSummary = WeekSummary(
            weekNumber = currentWeekIndex,
            dateLabel = currentFullDateLabel(),
            executedOrders = executedSummaries,
            incomeLines = incomeLines,
            totalIncomeUsd = totalWeeklyIncomeUsd,
            expenseLines = expenseLines,
            totalExpensesUsd = totalWeeklyExpensesUsd,
            fundValueUsd = updatedTotal,
            startFundValueUsd = prevWeekTotalUsd,
            fundDeltaUsd = turnDeltaUsd,
            fundDeltaPct = turnDeltaPct,
            cashUsd = cashUsd,
            boardConfidence = boardConfidence,
            confidenceDelta = boardConfidence - prevConfidence,
            confidenceReasons = confidenceReasons,
            objectiveStatuses = objStatuses,
            boardAlertTitle = boardAlertTitle,
            boardAlertDetails = boardAlertDetails,
            portfolioRiskFlag = portRiskFlag,
            riskyWeightPct = riskyAssetsWeightPct(),
            consecutiveRedRiskWeeks = consecutiveRedRiskWeeks,
            topMovers = topMovers,
            teamUpdates = pendingTeamTurnUpdates.toList()
        )
        pendingTeamTurnUpdates.clear()
        lastWeekSummary = latestWeekSummary
    }

    private fun isObjectiveMarketAligned(obj: ObjectiveEntity): Boolean {
        if (instruments.isEmpty()) return true
        val horizon = 12
        fun avgReturn(matching: List<MarketInstrument>): Double? {
            if (matching.isEmpty()) return null
            return matching.map { marketRepository.getFutureReturnPct(it.id, currentWeekIndex, horizon) }.average()
        }
        return when (obj.ruleType) {
            "MIN_INSTRUMENT_LONG_PCT" -> {
                val ret = marketRepository.getFutureReturnPct(obj.targetCode, currentWeekIndex, horizon)
                val held = holdingFor(obj.targetCode)
                ret > -12.0 && (held == null || held.openPnlPct > -10.0)
            }
            "MIN_INSTRUMENT_SHORT_PCT" -> {
                val ret = marketRepository.getFutureReturnPct(obj.targetCode, currentWeekIndex, horizon)
                ret < 12.0
            }
            "MIN_CLASS_LONG_PCT", "MIN_CLASS_PCT" -> {
                val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode } ?: return true
                val avg = avgReturn(instruments.filter { it.assetClass == cls }) ?: return true
                avg > -12.0
            }
            "MIN_CLASS_SHORT_PCT" -> {
                val cls = AssetClassType.entries.firstOrNull { it.name == obj.targetCode } ?: return true
                val avg = avgReturn(instruments.filter { it.assetClass == cls }) ?: return true
                avg < 12.0
            }
            "MIN_COUNTRY_CLASS_PCT" -> {
                val parts = obj.targetCode.split(":")
                if (parts.size != 2) return true
                val cls = AssetClassType.entries.firstOrNull { it.name == parts[1] } ?: return true
                val avg = avgReturn(instruments.filter {
                    it.country.equals(parts[0], ignoreCase = true) && it.assetClass == cls
                }) ?: return true
                avg > -12.0
            }
            "MIN_COUNTRY_CLASS_SHORT_PCT" -> {
                val parts = obj.targetCode.split(":")
                if (parts.size != 2) return true
                val cls = AssetClassType.entries.firstOrNull { it.name == parts[1] } ?: return true
                val avg = avgReturn(instruments.filter {
                    it.country.equals(parts[0], ignoreCase = true) && it.assetClass == cls
                }) ?: return true
                avg < 12.0
            }
            else -> true
        }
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
                    val tbillRatePct = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0)
                    annualizedReturnPct() > tbillRatePct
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
                    safeAssetsWeightPct() >= (offer?.minSafeAssetsPct ?: 30.0)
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

    fun baseDifficulty(): GameDifficulty = when (activeOffer?.difficulty?.uppercase()) {
        "MEDIUM" -> GameDifficulty.MEDIUM
        "HARD" -> GameDifficulty.HARD
        else -> GameDifficulty.EASY
    }

    fun currentDifficulty(): GameDifficulty {
        val base = baseDifficulty()
        val baseVal = upgradeCostBaseUsd().coerceAtLeast(1.0)
        val ratio = totalFundValueUsd() / baseVal
        val growthTier = when {
            ratio >= 10.0 -> GameDifficulty.HARD
            ratio >= 5.0 -> when (base) {
                GameDifficulty.EASY -> GameDifficulty.MEDIUM
                GameDifficulty.MEDIUM, GameDifficulty.HARD -> GameDifficulty.HARD
            }
            else -> base
        }
        val hasSurge = activeRandomEvents.any { it.template.kind == RandomEventKind.DIFFICULTY_SURGE }
        val baseOrGrowth = if (growthTier.ordinal > base.ordinal) growthTier else base
        return if (hasSurge) {
            when (baseOrGrowth) {
                GameDifficulty.EASY -> GameDifficulty.MEDIUM
                GameDifficulty.MEDIUM, GameDifficulty.HARD -> GameDifficulty.HARD
            }
        } else {
            baseOrGrowth
        }
    }

    fun effectiveTargetAnnualReturnPct(): Double =
        (activeOffer?.targetAnnualReturnPct ?: 10.0) + targetEscalationPct

    private fun tradeEntropyBoundPct(): Double = when (currentDifficulty()) {
        GameDifficulty.EASY -> 5.0
        GameDifficulty.MEDIUM -> 10.0
        GameDifficulty.HARD -> 15.0
    }

    fun marketImpactSlippagePct(assetClass: AssetClassType, tradeValueUsd: Double): Double {
        if (currentDifficulty() != GameDifficulty.HARD) return 0.0
        val fundVal = totalFundValueUsd().coerceAtLeast(1.0)
        val baseVal = upgradeCostBaseUsd().coerceAtLeast(1.0)
        val fundScale = fundVal / baseVal
        val orderWeightPct = (tradeValueUsd / fundVal) * 100.0
        if (fundScale < 2.0 && orderWeightPct < 5.0) return 0.0
        val liquidityFactor = when (assetClass) {
            AssetClassType.BONDS, AssetClassType.FX, AssetClassType.CASH -> 0.5
            AssetClassType.COMMODITIES, AssetClassType.SHARES -> 1.0
            AssetClassType.PROPERTY, AssetClassType.BUSINESS -> 1.25
            AssetClassType.CRYPTO, AssetClassType.STARTUPS, AssetClassType.OPTIONS -> 1.5
        }
        val rawSlippage = (0.25 + (orderWeightPct * 0.08) + ((fundScale - 2.0).coerceAtLeast(0.0) * 0.05)) * liquidityFactor
        return rawSlippage.coerceIn(0.25, 2.0)
    }

    private fun applyForecastNoise(rawRet: Double, accuracyPct: Int, rng: kotlin.random.Random): Double {
        if (rng.nextInt(100) < accuracyPct) return rawRet
        val diff = currentDifficulty()
        val invertChance = when (diff) {
            GameDifficulty.EASY -> 0
            GameDifficulty.MEDIUM -> 50
            GameDifficulty.HARD -> 65
        }
        return if (invertChance > 0 && rng.nextInt(100) < invertChance) {
            val scale = 0.6 + rng.nextDouble() * 0.7
            -rawRet * scale
        } else {
            val scale = 0.65 + rng.nextDouble() * 0.55
            rawRet * scale
        }
    }

    fun weeksUntilNextBoardMeeting(): Int =
        (((currentWeekIndex / 13) + 1) * 13) - currentWeekIndex

    fun nextBoardMeetingShortDateLabel(): String {
        val nextReviewWeek = ((currentWeekIndex / 13) + 1) * 13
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
                "Keep your annualized return higher than the current 3-month US Treasury bill rate."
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
                "At least ${offer?.minSafeAssetsPct?.toInt() ?: 30}% of the fund must be in safe assets (Cash, Bonds, and stable FX/Property within ±5%)."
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

    fun queueOrder(
        instrument: MarketInstrument,
        type: TradeType,
        units: Long,
        exitTimelineWeeks: Int? = null,
        advisorEmployeeId: String? = null
    ): String? {
        if (isTradingSystemDown()) return "Trading systems are currently down."
        if (isAssetClassFrozen(instrument.assetClass)) return "${instrument.assetClass.label} trading is currently frozen."
        if (instrument.assetClass == AssetClassType.OPTIONS && type == TradeType.SHORT) {
            return "Options cannot be shorted; buy a Put option instead."
        }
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
        if (type == TradeType.SELL) {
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
        val resolvedAdvisorId = advisorEmployeeId ?: hiredTeam
            .filter { (it.team == TeamDepartment.RISK || it.team == TeamDepartment.RESEARCH) && it.joiningWeeksRemaining == null }
            .randomOrNull()?.id
        val order = PendingOrder(
            id = "${instrument.id}_${System.currentTimeMillis()}",
            instrument = instrument,
            type = type,
            units = units,
            estimatedPriceUsd = price,
            remainingWeeks = settleWeeks,
            exitTimelineWeeks = if (type == TradeType.SELL) null else exitTimelineWeeks,
            advisorEmployeeId = resolvedAdvisorId
        )
        pendingOrders = pendingOrders + order
        researchRecommendations = generateResearchRecommendations().filterNot {
            it.instrument.id == instrument.id && it.tradeType == type
        }
        persistCurrentGame()
        return null
    }

    fun updatePendingOrder(orderId: String, newUnits: Long, newExitTimelineWeeks: Int? = null): String? {
        if (newUnits <= 0L) return "Enter a quantity greater than 0."
        val target = pendingOrders.firstOrNull { it.id == orderId } ?: return "Order not found."
        val price = currentPriceFor(target.instrument.id)
        if (target.type == TradeType.SELL) {
            val held = holdingFor(target.instrument.id)?.units ?: 0L
            val otherReserved = pendingOrders
                .filter { it.type == TradeType.SELL && it.instrument.id == target.instrument.id && it.id != orderId }
                .sumOf { it.units }
            if (newUnits > (held - otherReserved)) {
                return "Exceeds available units to sell."
            }
        }
        pendingOrders = pendingOrders.map {
            if (it.id == orderId) {
                it.copy(
                    units = newUnits,
                    estimatedPriceUsd = price,
                    exitTimelineWeeks = if (it.type == TradeType.SELL) null else newExitTimelineWeeks
                )
            } else it
        }
        persistCurrentGame()
        return null
    }

    fun cancelPendingOrder(orderId: String) {
        pendingOrders = pendingOrders.filterNot { it.id == orderId }
        researchRecommendations = generateResearchRecommendations()
        persistCurrentGame()
    }

    data class PendingOrderDisplayItem(
        val order: PendingOrder,
        val hasInsufficientFunds: Boolean
    )

    fun orderedPendingOrdersWithFunding(): List<PendingOrderDisplayItem> {
        val sells = pendingOrders.filter { it.type == TradeType.SELL }
        val buysAndShorts = pendingOrders.filter { it.type != TradeType.SELL }
        val sorted = sells + buysAndShorts
        var projectedCash = cashUsd
        return sorted.map { order ->
            if (order.type == TradeType.SELL) {
                val price = currentPriceFor(order.instrument.id)
                val existing = holdingFor(order.instrument.id)
                val gross = if (existing?.isShort == true) {
                    ((existing.avgCostUsd * order.units) + (existing.avgCostUsd - price) * order.units).coerceAtLeast(0.0)
                } else {
                    order.units * price
                }
                val net = gross * (1.0 - exitLoadPctFor(order.instrument.assetClass) / 100.0)
                if (order.remainingWeeks <= 1) {
                    projectedCash += net
                }
                PendingOrderDisplayItem(order, hasInsufficientFunds = false)
            } else {
                val cost = order.units * currentPriceFor(order.instrument.id)
                if (cost > projectedCash) {
                    PendingOrderDisplayItem(order, hasInsufficientFunds = true)
                } else {
                    projectedCash -= cost
                    PendingOrderDisplayItem(order, hasInsufficientFunds = false)
                }
            }
        }
    }

    fun availableMarginCashUsd(excludingOrderId: String? = null): Double {
        val reserved = pendingOrders
            .filter { (it.type == TradeType.BUY || it.type == TradeType.SHORT) && it.id != excludingOrderId }
            .sumOf { it.units * it.estimatedPriceUsd }
        return (cashUsd - reserved).coerceAtLeast(0.0)
    }

    data class PreTradeCheckResult(
        val limitPassed: Boolean,
        val limitMessage: String,
        val cashPassed: Boolean,
        val cashMessage: String,
        val availableCashUsd: Double,
        val cashAfterTradeUsd: Double
    )

    fun preTradeCheck(
        instrument: MarketInstrument,
        type: TradeType,
        units: Long,
        excludingOrderId: String? = null
    ): PreTradeCheckResult {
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
        val limitPassed = pct <= limitPct
        val limitMessage = if (limitPassed) {
            String.format(Locale.US, "Passed: %s %s would be %.1f%% of the fund (limit %.0f%%).", instrument.name, sideLabel, pct, limitPct)
        } else {
            String.format(Locale.US, "Warning: %s %s would be %.1f%% of the fund (limit %.0f%%).", instrument.name, sideLabel, pct, limitPct)
        }

        val availableCash = availableMarginCashUsd(excludingOrderId)
        val exitLoadPct = if (type == TradeType.SELL) exitLoadPctFor(instrument.assetClass) else 0.0
        val netProceeds = if (type == TradeType.SELL) orderValue * (1.0 - exitLoadPct / 100.0) else 0.0
        val cashAfterTrade = when (type) {
            TradeType.BUY, TradeType.SHORT -> availableCash - orderValue
            TradeType.SELL -> availableCash + netProceeds
        }
        val cashPassed = when (type) {
            TradeType.BUY, TradeType.SHORT -> units <= 0L || orderValue <= availableCash
            TradeType.SELL -> true
        }
        val cashMessage = when {
            units <= 0L -> "Cash available: ${formatCurrency(availableCash)}."
            type == TradeType.SELL -> "Passed: Sale adds +${formatCurrency(netProceeds)} net proceeds to cash."
            cashPassed -> "Passed: Cash available (${formatCurrency(availableCash)} covers ${formatCurrency(orderValue)})."
            else -> "Warning: Overdrawing cash (${formatCurrency(orderValue - availableCash)} short) — must be financed by a sale."
        }

        return PreTradeCheckResult(
            limitPassed = limitPassed,
            limitMessage = limitMessage,
            cashPassed = cashPassed,
            cashMessage = cashMessage,
            availableCashUsd = availableCash,
            cashAfterTradeUsd = cashAfterTrade
        )
    }

    fun shortAsset(
        instrument: MarketInstrument,
        units: Long,
        exitTimelineWeeks: Int? = null,
        advisorEmployeeId: String? = null
    ): String? {
        if (units <= 0L) return "Enter a quantity greater than 0."
        val bound = tradeEntropyBoundPct()
        val entropyPct = kotlin.random.Random.nextDouble(-bound, bound)
        val nextMult = (assetEntropyMultipliers[instrument.id] ?: 1.0) * (1.0 + entropyPct / 100.0)
        val basePrice = marketRepository.getPriceAtWeek(instrument.id, currentWeekIndex) * nextMult
        val slippagePct = marketImpactSlippagePct(instrument.assetClass, units * basePrice)
        val price = basePrice * (1.0 - slippagePct / 100.0)
        val marginCost = units * price
        if (marginCost > cashUsd) return "Insufficient cash for margin."

        assetEntropyMultipliers[instrument.id] = nextMult
        lastTradeEntropyPct = entropyPct
        cashUsd -= marginCost
        val existing = shortHoldingFor(instrument.id)
        val slice = priceSeriesFor(instrument.id).map { it.second.toFloat() }
        val targetWeek = exitTimelineWeeks?.let { currentWeekIndex + it }

        holdings = if (existing == null) {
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
                isShort = true,
                isRiskCovered = true,
                exitTargetWeekIndex = targetWeek,
                advisorEmployeeId = advisorEmployeeId
            )
        } else {
            val newUnits = existing.units + units
            val newAvg = ((existing.units * existing.avgCostUsd) + marginCost) / newUnits
            holdings.map {
                if (it.id == instrument.id && it.isShort) {
                    it.copy(
                        units = newUnits,
                        avgCostUsd = newAvg,
                        currentPriceUsd = price,
                        sparkline = if (slice.size >= 2) slice else it.sparkline,
                        exitTargetWeekIndex = targetWeek ?: it.exitTargetWeekIndex,
                        advisorEmployeeId = it.advisorEmployeeId ?: advisorEmployeeId
                    )
                } else it
            }
        }

        rebalanceRiskCoverage()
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

    private data class ParsedOptionSpec(
        val underlying: MarketInstrument,
        val optionType: OptionType,
        val strikeOffsetPct: Int,
        val expiryWeeks: Int
    )

    fun optionEligibleUnderlyings(): List<MarketInstrument> =
        instruments.filter { OptionPricingEngine.isEligibleUnderlying(it) }

    private fun regionalIndexIdForCountry(country: String): String = when (country.trim().uppercase()) {
        "US", "USA" -> "US_IDX_SP500"
        "INDIA" -> "IN_IDX_NIFTY50"
        "UK" -> "UK_IDX_FTSE100"
        "CHINA" -> "CN_IDX_CSI300"
        "GERMANY" -> "DE_IDX_DAX"
        "AUSTRALIA" -> "AU_IDX_ASX200"
        "SINGAPORE" -> "SG_IDX_STI"
        else -> "US_IDX_SP500"
    }

    private fun hedgeUnderlyingFor(holding: HoldingItem): MarketInstrument? {
        val direct = instruments.firstOrNull { it.id == holding.id && OptionPricingEngine.isEligibleUnderlying(it) }
        if (direct != null) return direct
        if (holding.assetClass == AssetClassType.SHARES) {
            val idxId = regionalIndexIdForCountry(holding.country)
            return instruments.firstOrNull { it.id == idxId }
        }
        return null
    }

    private fun isHoldingHedgedByOption(holding: HoldingItem): Boolean {
        if (holding.assetClass == AssetClassType.OPTIONS) return false
        val expectedType = if (holding.isShort) OptionType.CALL else OptionType.PUT
        val regionalIdxId = if (holding.assetClass == AssetClassType.SHARES) regionalIndexIdForCountry(holding.country) else null
        return holdings.any { opt ->
            opt.assetClass == AssetClassType.OPTIONS &&
                opt.optionType == expectedType &&
                (opt.expiryWeekIndex ?: 0) > currentWeekIndex &&
                (opt.underlyingId == holding.id || (regionalIdxId != null && opt.underlyingId == regionalIdxId))
        }
    }

    fun optionVolFor(underlyingId: String): Double {
        // Max 5w historical data for option pricing; longer tenors (10w/15w/20w) use this 5w estimate
        val prices = marketRepository.getSeriesSlice(underlyingId, currentWeekIndex, 5).map { it.second }
        return OptionPricingEngine.annualizedVolatility(prices)
    }

    fun buildOptionInstrument(
        underlying: MarketInstrument,
        optionType: OptionType,
        strikeOffsetPct: Int,
        expiryWeeks: Int
    ): MarketInstrument {
        val strikeTag = if (strikeOffsetPct == 0) "ATM" else String.format(Locale.US, "%+d%%", strikeOffsetPct)
        return MarketInstrument(
            id = "OPT|${underlying.id}|${optionType.name}|$strikeOffsetPct|$expiryWeeks",
            ticker = "${underlying.ticker} ${optionType.name.take(1)} ${expiryWeeks}W",
            name = "${underlying.name} ${optionType.label} ($strikeTag, ${expiryWeeks}w)",
            assetClass = AssetClassType.OPTIONS,
            sector = underlying.id,
            country = underlying.country,
            currency = underlying.currency,
            unitType = "CONTRACT"
        )
    }

    fun resolveOptionInstrumentById(instrumentId: String): MarketInstrument? {
        val spec = parseOptionSpec(instrumentId) ?: return null
        return buildOptionInstrument(spec.underlying, spec.optionType, spec.strikeOffsetPct, spec.expiryWeeks)
    }

    private fun parseOptionSpec(instrumentId: String): ParsedOptionSpec? {
        if (!instrumentId.startsWith("OPT|")) return null
        val parts = instrumentId.split("|")
        if (parts.size != 5) return null
        val underlying = marketRepository.getInstrument(parts[1]) ?: return null
        val optType = OptionType.entries.firstOrNull { it.name == parts[2] } ?: return null
        val strikeOffset = parts[3].toIntOrNull() ?: return null
        val expWeeks = parts[4].toIntOrNull() ?: return null
        return ParsedOptionSpec(underlying, optType, strikeOffset, expWeeks)
    }

    fun optionContractPrice(
        underlyingId: String,
        optionType: OptionType,
        strikePrice: Double,
        remainingWeeks: Int,
        vol: Double
    ): Double {
        val spot = currentPriceFor(underlyingId)
        val r = marketRepository.getPriceAtWeek("US_TBILL_3M", currentWeekIndex).coerceAtLeast(0.0) / 100.0
        val remW = remainingWeeks.coerceAtLeast(0)
        // 10w/15w/20w data isn't used for pricing; scale from the max-5w estimate so OTM/longer options aren't overpriced
        val estimatedVol = when {
            remW <= 5 -> vol
            remW <= 10 -> vol * 0.85
            remW <= 15 -> vol * 0.78
            else -> vol * 0.72
        }
        return OptionPricingEngine.blackScholesPrice(
            spot = spot,
            strike = strikePrice,
            timeYears = remW / 52.0,
            riskFreeRate = r,
            volatility = estimatedVol,
            isCall = (optionType == OptionType.CALL)
        )
    }

    private fun refreshHoldingsMarkToMarket() {
        holdings = holdings.map { h ->
            if (h.assetClass == AssetClassType.OPTIONS && h.underlyingId != null && h.optionType != null && h.expiryWeekIndex != null) {
                val remWeeks = (h.expiryWeekIndex - currentWeekIndex).coerceAtLeast(0)
                val newPrice = optionContractPrice(h.underlyingId, h.optionType, h.strikePriceUsd, remWeeks, h.impliedVol)
                val nextSpark = (h.sparkline + newPrice.toFloat()).takeLast(12)
                h.copy(
                    currentPriceUsd = newPrice,
                    sparkline = if (nextSpark.size >= 2) nextSpark else listOf(newPrice.toFloat(), newPrice.toFloat())
                )
            } else {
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
    }

    fun currentPriceFor(instrumentId: String): Double {
        if (instrumentId.startsWith("OPT|")) {
            val spec = parseOptionSpec(instrumentId) ?: return 0.0
            val spot = currentPriceFor(spec.underlying.id)
            val strike = spot * (1.0 + spec.strikeOffsetPct / 100.0)
            val vol = optionVolFor(spec.underlying.id)
            return optionContractPrice(spec.underlying.id, spec.optionType, strike, spec.expiryWeeks, vol)
        }
        if (instrumentId.startsWith("OPT_HOLD_")) {
            val h = holdings.firstOrNull { it.id == instrumentId }
            if (h != null && h.underlyingId != null && h.optionType != null && h.expiryWeekIndex != null) {
                val remWeeks = (h.expiryWeekIndex - currentWeekIndex).coerceAtLeast(0)
                return optionContractPrice(h.underlyingId, h.optionType, h.strikePriceUsd, remWeeks, h.impliedVol)
            }
        }
        val mult = assetEntropyMultipliers[instrumentId] ?: 1.0
        return marketRepository.getPriceAtWeek(instrumentId, currentWeekIndex) * mult
    }

    fun currentWeekNews(): List<WeeklyNewsItem> {
        return marketRepository.getNewsForWeek(currentWeekIndex)
    }

    fun priceSeriesFor(instrumentId: String): List<Pair<String, Double>> {
        val targetId = when {
            instrumentId.startsWith("OPT|") -> parseOptionSpec(instrumentId)?.underlying?.id ?: instrumentId
            instrumentId.startsWith("OPT_HOLD_") -> holdings.firstOrNull { it.id == instrumentId }?.underlyingId ?: instrumentId
            else -> instrumentId
        }
        val mult = assetEntropyMultipliers[targetId] ?: 1.0
        return marketRepository.getSeriesSlice(targetId, currentWeekIndex, 12)
            .map { (label, p) -> label to (p * mult) }
    }

    fun tradesFor(instrumentId: String): List<TradeRecord> {
        return trades.filter { it.instrumentId == instrumentId }
    }

    fun longHoldingFor(instrumentId: String): HoldingItem? {
        return holdings.firstOrNull { it.id == instrumentId && !it.isShort }
    }

    fun shortHoldingFor(instrumentId: String): HoldingItem? {
        return holdings.firstOrNull { it.id == instrumentId && it.isShort }
    }

    fun holdingFor(instrumentId: String): HoldingItem? {
        return longHoldingFor(instrumentId) ?: shortHoldingFor(instrumentId)
    }

    fun buyAsset(
        instrument: MarketInstrument,
        units: Long,
        exitTimelineWeeks: Int? = null,
        advisorEmployeeId: String? = null
    ): String? {
        if (units <= 0L) return "Enter a quantity greater than 0."
        if (instrument.assetClass == AssetClassType.OPTIONS) {
            val spec = parseOptionSpec(instrument.id) ?: return "Invalid option contract."
            val spot = currentPriceFor(spec.underlying.id)
            val strike = spot * (1.0 + spec.strikeOffsetPct / 100.0)
            val vol = optionVolFor(spec.underlying.id)
            val basePrice = optionContractPrice(spec.underlying.id, spec.optionType, strike, spec.expiryWeeks, vol)
            val slippagePct = marketImpactSlippagePct(AssetClassType.OPTIONS, units * basePrice)
            val price = basePrice * (1.0 + slippagePct / 100.0)
            val cost = units * price
            if (cost > cashUsd) return "Insufficient cash (${formatMillions(cashUsd)} available)."

            cashUsd -= cost
            val expiryWeek = currentWeekIndex + spec.expiryWeeks
            val holdId = "OPT_HOLD_${spec.underlying.id}_${spec.optionType.name}_K${String.format(Locale.US, "%.2f", strike)}_W$expiryWeek"
            val existing = longHoldingFor(holdId)
            holdings = if (existing == null) {
                holdings + HoldingItem(
                    id = holdId,
                    name = "${spec.underlying.name} ${spec.optionType.label} (Exp W$expiryWeek)",
                    subtitle = spec.underlying.country,
                    country = spec.underlying.country,
                    assetClass = AssetClassType.OPTIONS,
                    units = units,
                    avgCostUsd = price,
                    currentPriceUsd = price,
                    realizedPnlUsd = 0.0,
                    sparkline = listOf(price.toFloat(), price.toFloat()),
                    isShort = false,
                    exitTargetWeekIndex = expiryWeek,
                    optionType = spec.optionType,
                    underlyingId = spec.underlying.id,
                    strikePriceUsd = strike,
                    expiryWeekIndex = expiryWeek,
                    impliedVol = vol
                )
            } else {
                val newUnits = existing.units + units
                val newAvg = ((existing.units * existing.avgCostUsd) + cost) / newUnits
                holdings.map {
                    if (it.id == holdId && !it.isShort) {
                        it.copy(units = newUnits, avgCostUsd = newAvg, currentPriceUsd = price)
                    } else it
                }
            }
            rebalanceRiskCoverage()
            trades = trades + TradeRecord(
                instrumentId = holdId,
                type = TradeType.BUY,
                weekIndex = currentWeekIndex,
                dateLabel = currentFullDateLabel(),
                units = units,
                priceUsd = price
            )
            return null
        }
        val bound = tradeEntropyBoundPct()
        val entropyPct = kotlin.random.Random.nextDouble(-bound, bound)
        val nextMult = (assetEntropyMultipliers[instrument.id] ?: 1.0) * (1.0 + entropyPct / 100.0)
        val basePrice = marketRepository.getPriceAtWeek(instrument.id, currentWeekIndex) * nextMult
        val slippagePct = marketImpactSlippagePct(instrument.assetClass, units * basePrice)
        val price = basePrice * (1.0 + slippagePct / 100.0)
        val cost = units * price
        if (cost > cashUsd) return "Insufficient cash (${formatMillions(cashUsd)} available)."

        assetEntropyMultipliers[instrument.id] = nextMult
        lastTradeEntropyPct = entropyPct
        cashUsd -= cost
        val existing = longHoldingFor(instrument.id)
        val slice = priceSeriesFor(instrument.id).map { it.second.toFloat() }
        val targetWeek = exitTimelineWeeks?.let { currentWeekIndex + it }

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
                sparkline = if (slice.size >= 2) slice else listOf(price.toFloat(), price.toFloat()),
                isShort = false,
                exitTargetWeekIndex = targetWeek,
                advisorEmployeeId = advisorEmployeeId
            )
        } else {
            val newUnits = existing.units + units
            val newAvg = ((existing.units * existing.avgCostUsd) + cost) / newUnits
            holdings.map {
                if (it.id == instrument.id && !it.isShort) {
                    it.copy(
                        units = newUnits,
                        avgCostUsd = newAvg,
                        currentPriceUsd = price,
                        sparkline = if (slice.size >= 2) slice else it.sparkline,
                        exitTargetWeekIndex = targetWeek ?: it.exitTargetWeekIndex,
                        advisorEmployeeId = it.advisorEmployeeId ?: advisorEmployeeId
                    )
                } else it
            }
        }

        rebalanceRiskCoverage()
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
        AssetClassType.OPTIONS -> 0.5
        AssetClassType.CASH -> 0.0
    }

    fun sellAsset(instrumentId: String, units: Long, preferShort: Boolean = false): String? {
        val existing = if (preferShort) {
            shortHoldingFor(instrumentId) ?: longHoldingFor(instrumentId)
        } else {
            longHoldingFor(instrumentId) ?: shortHoldingFor(instrumentId)
        } ?: return "No active position to sell."
        if (units <= 0L) return "Enter a quantity greater than 0."
        if (units > existing.units) return "You only hold ${existing.units} units."

        val basePrice = currentPriceFor(instrumentId)
        val slippagePct = marketImpactSlippagePct(existing.assetClass, units * basePrice)
        val price = if (existing.isShort) {
            basePrice * (1.0 + slippagePct / 100.0)
        } else {
            basePrice * (1.0 - slippagePct / 100.0)
        }
        val rawRealized = if (existing.isShort) (existing.avgCostUsd - price) * units else (price - existing.avgCostUsd) * units
        val grossProceeds = if (existing.isShort) ((existing.avgCostUsd * units) + rawRealized).coerceAtLeast(0.0) else units * price
        val exitLoadUsd = grossProceeds * (exitLoadPctFor(existing.assetClass) / 100.0)
        val proceeds = (grossProceeds - exitLoadUsd).coerceAtLeast(0.0)
        val realized = rawRealized - exitLoadUsd
        cashUsd += proceeds

        val shouldCountAdvisorLoss = existing.advisorEmployeeId != null && !existing.advisorLossCounted && realized < 0.0
        if (shouldCountAdvisorLoss) {
            hiredTeam = hiredTeam.map { emp ->
                if (emp.id == existing.advisorEmployeeId) {
                    emp.copy(itFailuresCount = emp.itFailuresCount + 1)
                } else emp
            }
        }

        val remaining = existing.units - units
        holdings = if (remaining == 0L) {
            holdings.filterNot { it.id == instrumentId && it.isShort == existing.isShort }
        } else {
            holdings.map {
                if (it.id == instrumentId && it.isShort == existing.isShort) {
                    it.copy(
                        units = remaining,
                        currentPriceUsd = price,
                        realizedPnlUsd = it.realizedPnlUsd + realized,
                        advisorLossCounted = it.advisorLossCounted || shouldCountAdvisorLoss
                    )
                } else it
            }
        }

        if (remaining == 0L) {
            rebalanceRiskCoverage()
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
        if (activeOffer == null) return 0.0
        return yearStartFundValueUsd * (1.0 + effectiveTargetAnnualReturnPct() / 100.0)
    }

    fun totalFundValueUsd(): Double = cashUsd + holdings.sumOf { it.currentValueUsd }

    fun totalReturnUsd(): Double = totalFundValueUsd() - yearStartFundValueUsd

    fun totalReturnPct(): Double {
        if (yearStartFundValueUsd <= 0.0) return 0.0
        return (totalReturnUsd() / yearStartFundValueUsd) * 100.0
    }

    fun annualizedReturnPct(): Double {
        val weeksInJob = (currentWeekIndex - jobStartWeekIndex).coerceAtLeast(0)
        if (weeksInJob == 0 || yearStartFundValueUsd <= 0.0) return 0.0
        val weeksInYear = (currentWeekIndex % 52).let { if (it == 0) 52 else it }
        return totalReturnPct() * (52.0 / weeksInYear)
    }

    fun careerReturnUsd(): Double = totalFundValueUsd() - startCapitalUsd

    fun isCagrPeriod(): Boolean = (currentWeekIndex - jobStartWeekIndex) >= 52

    /** Mutual-fund convention: Absolute return for < 1 year, CAGR for >= 1 year. */
    fun careerMutualFundReturnPct(): Double {
        if (startCapitalUsd <= 0.0) return 0.0
        val weeksInJob = (currentWeekIndex - jobStartWeekIndex).coerceAtLeast(0)
        val ratio = (totalFundValueUsd() / startCapitalUsd).coerceAtLeast(0.0)
        return if (weeksInJob < 52) {
            (ratio - 1.0) * 100.0
        } else {
            val years = weeksInJob / 52.0
            (ratio.pow(1.0 / years) - 1.0) * 100.0
        }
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
