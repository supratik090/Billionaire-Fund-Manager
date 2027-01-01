package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.board.BoardMeetingScreen
import com.hos.games.fundmanager.ui.offers.ResumeModal
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    gameViewModel: GameViewModel,
    playerName: String,
    onBackToOffers: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Home", "Orders", "Risk", "Research", "Team")
    var teamInitialDept by remember { mutableStateOf(TeamDepartment.RISK) }
    val homeScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var ordersTabBumpTrigger by remember { mutableIntStateOf(0) }
    val ordersTabScale = remember { Animatable(1f) }
    LaunchedEffect(ordersTabBumpTrigger) {
        if (ordersTabBumpTrigger > 0) {
            ordersTabScale.animateTo(1.16f, tween(75, easing = FastOutSlowInEasing))
            ordersTabScale.animateTo(1f, tween(75, easing = FastOutSlowInEasing))
        }
    }
    val hasHighRisk = gameViewModel.hasTwoWeekRedRisk()

    var showChooseAssetSheet by remember { mutableStateOf(false) }
    var showResumeModal by remember { mutableStateOf(false) }
    var activeDetailInstrument by remember { mutableStateOf<MarketInstrument?>(null) }
    var showTradeActionSheet by remember { mutableStateOf(false) }
    var activeTradeType by remember { mutableStateOf<TradeType?>(null) }
    var editingPendingOrder by remember { mutableStateOf<PendingOrder?>(null) }
    var suggestedOrderUnits by remember { mutableStateOf<Long?>(null) }
    var activeAdvisorEmployeeId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = PureBlack,
        topBar = {
            OfficeTopHeader(
                gameViewModel = gameViewModel,
                playerName = playerName,
                onOpenResume = { showResumeModal = true },
                onExitToOffers = onBackToOffers
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(PureBlack)) {
                HorizontalDivider(color = DarkDivider, thickness = 1.dp)
                Row(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    val outageActive = gameViewModel.isResearchAndRiskOutageActive()
                    LaunchedEffect(outageActive) {
                        if (outageActive && (selectedTab == 2 || selectedTab == 3)) {
                            selectedTab = 0
                        }
                    }
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        val isTabLocked = outageActive && (idx == 2 || idx == 3)
                        val isRiskAlert = !isTabLocked && label == "Risk" && hasHighRisk
                        val barColor = when {
                            isTabLocked -> Color.Transparent
                            active && isRiskAlert -> ErrorRed
                            active -> BrandGreen
                            isRiskAlert -> ErrorRed.copy(alpha = 0.65f)
                            else -> Color.Transparent
                        }
                        val labelColor = when {
                            isTabLocked -> TextSecondary.copy(alpha = 0.35f)
                            isRiskAlert -> ErrorRed
                            active -> BrandGreen
                            else -> TextSecondary
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable(enabled = !isTabLocked) { selectedTab = idx }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(barColor)
                            )
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (label == "Orders") {
                                            Modifier.graphicsLayer {
                                                scaleX = ordersTabScale.value
                                                scaleY = ordersTabScale.value
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Text(
                                    text = label,
                                    color = labelColor,
                                    fontSize = 13.sp,
                                    fontWeight = if (active || isRiskAlert) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (label == "Orders" && gameViewModel.pendingOrders.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(AmberWarning)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = gameViewModel.pendingOrders.size.toString(),
                                            color = PureBlack,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (isRiskAlert) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ErrorRed)
                                    )
                                } else if (label == "Team" && gameViewModel.teamNotifications.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(AmberWarning)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isOverlayOpen = gameViewModel.latestWeekSummary != null ||
                gameViewModel.pendingRandomEventModal != null ||
                gameViewModel.quarterlyReportState != null ||
                gameViewModel.boardMeetingState != null ||
                gameViewModel.yearEndBonusState != null ||
                gameViewModel.employeeBonusModal != null ||
                gameViewModel.itTradeFailureModal != null ||
                gameViewModel.employeeResignationModal != null ||
                gameViewModel.topApplicantModal != null ||
                gameViewModel.skillAllocationModal != null ||
                gameViewModel.boardLayoffModal != null ||
                gameViewModel.starEarnedModal != null ||
                gameViewModel.gameEndState != null ||
                gameViewModel.showReviewModal ||
                showResumeModal ||
                showChooseAssetSheet ||
                showTradeActionSheet ||
                activeDetailInstrument != null ||
                activeTradeType != null
            when (selectedTab) {
                0 -> HomeTabScreen(
                    gameViewModel = gameViewModel,
                    onNavigateToResearch = { selectedTab = 3 },
                    onAssetClick = { id ->
                        suggestedOrderUnits = null
                        showTradeActionSheet = false
                        activeDetailInstrument = gameViewModel.instruments.firstOrNull { it.id == id }
                    },
                    onTradeClick = {
                        showChooseAssetSheet = true
                    },
                    onExitToOffers = onBackToOffers,
                    scrollState = homeScrollState,
                    animationsAllowed = !isOverlayOpen
                )
                1 -> OrdersTabScreen(
                    gameViewModel = gameViewModel,
                    onTradeClick = { inst ->
                        editingPendingOrder = null
                        suggestedOrderUnits = null
                        activeDetailInstrument = inst
                        showTradeActionSheet = true
                    },
                    onEditPendingOrder = { order ->
                        editingPendingOrder = order
                        suggestedOrderUnits = null
                        activeDetailInstrument = order.instrument
                        showTradeActionSheet = false
                        activeTradeType = order.type
                    },
                    onAssetClick = { inst ->
                        editingPendingOrder = null
                        suggestedOrderUnits = null
                        showTradeActionSheet = false
                        activeDetailInstrument = inst
                        activeTradeType = null
                    },
                    onExitToOffers = onBackToOffers
                )
                2 -> RiskTabScreen(
                    gameViewModel = gameViewModel,
                    onAssetClick = { inst ->
                        editingPendingOrder = null
                        suggestedOrderUnits = null
                        showTradeActionSheet = false
                        activeDetailInstrument = inst
                        activeTradeType = null
                    },
                    onRiskTradeClick = { inst, advisorId ->
                        editingPendingOrder = null
                        suggestedOrderUnits = null
                        activeAdvisorEmployeeId = advisorId
                        activeDetailInstrument = inst
                        activeTradeType = null
                        showTradeActionSheet = true
                    },
                    onManageTeam = {
                        teamInitialDept = TeamDepartment.RISK
                        selectedTab = 4
                    }
                )
                3 -> ResearchTabScreen(
                    gameViewModel = gameViewModel,
                    onAssetClick = { inst ->
                        editingPendingOrder = null
                        suggestedOrderUnits = null
                        showTradeActionSheet = false
                        activeDetailInstrument = inst
                        activeTradeType = null
                    },
                    onRecommendationAction = { inst, type, units, advisorId ->
                        editingPendingOrder = null
                        suggestedOrderUnits = units
                        activeAdvisorEmployeeId = advisorId
                        showTradeActionSheet = false
                        activeDetailInstrument = inst
                        activeTradeType = type
                    },
                    onExitToOffers = onBackToOffers,
                    onManageTeam = {
                        teamInitialDept = TeamDepartment.RESEARCH
                        selectedTab = 4
                    }
                )
                4 -> TeamTabScreen(
                    gameViewModel = gameViewModel,
                    initialDepartment = teamInitialDept
                )
            }
        }
    }

    if (showResumeModal) {
        ResumeModal(
            playerName = playerName,
            stars = gameViewModel.playerStars,
            careerWeekIndex = gameViewModel.careerWeekIndex,
            currentMonthYear = gameViewModel.careerFullMonthYearLabel(),
            hasActiveGame = true,
            activeGameName = gameViewModel.activeOffer?.officeName,
            careerHistory = gameViewModel.careerHistory,
            skills = gameViewModel.getCareerSkills(),
            boardMeetingsSurvived = gameViewModel.totalBoardMeetingsSurvived(),
            onDismiss = { showResumeModal = false }
        )
    }

    if (showChooseAssetSheet) {
        ChooseAssetBottomSheet(
            gameViewModel = gameViewModel,
            onDismiss = { showChooseAssetSheet = false },
            onSelectInstrument = { inst ->
                showChooseAssetSheet = false
                editingPendingOrder = null
                suggestedOrderUnits = null
                activeDetailInstrument = inst
                showTradeActionSheet = true
            }
        )
    }

    val detailInst = activeDetailInstrument
    val tradeType = activeTradeType
    if (detailInst != null && showTradeActionSheet) {
        TradeActionBottomSheet(
            instrument = detailInst,
            onDismiss = {
                showTradeActionSheet = false
                activeDetailInstrument = null
            },
            onChooseAction = { chosen ->
                showTradeActionSheet = false
                activeTradeType = chosen
            }
        )
    } else if (detailInst != null && tradeType == null) {
        AssetDetailBottomSheet(
            instrument = detailInst,
            gameViewModel = gameViewModel,
            onDismiss = { activeDetailInstrument = null },
            onTradeClick = { showTradeActionSheet = true }
        )
    } else if (detailInst != null && tradeType != null) {
        TradeOrderBottomSheet(
            instrument = detailInst,
            tradeType = tradeType,
            gameViewModel = gameViewModel,
            editingOrder = editingPendingOrder,
            suggestedUnits = suggestedOrderUnits,
            advisorEmployeeId = activeAdvisorEmployeeId,
            onDismiss = {
                activeTradeType = null
                editingPendingOrder = null
                suggestedOrderUnits = null
                activeAdvisorEmployeeId = null
                activeDetailInstrument = null
            },
            onOrderExecuted = {
                activeTradeType = null
                editingPendingOrder = null
                suggestedOrderUnits = null
                activeAdvisorEmployeeId = null
                activeDetailInstrument = null
                ordersTabBumpTrigger += 1
            }
        )
    }

    val weekSummary = gameViewModel.latestWeekSummary
    if (weekSummary != null) {
        WeekCompleteModalSheet(
            summary = weekSummary,
            onContinue = {
                gameViewModel.dismissWeekSummary()
                selectedTab = 0
                coroutineScope.launch { homeScrollState.scrollTo(0) }
            }
        )
    }

    val randomEventModal = gameViewModel.pendingRandomEventModal
    if (randomEventModal != null) {
        RandomEventModalSheet(
            state = randomEventModal,
            requiredCashUsd = gameViewModel.effectiveEventRequiredCashUsd(randomEventModal.template),
            onAccept = { gameViewModel.dismissRandomEventModal() }
        )
    }

    val quarterlyReport = gameViewModel.quarterlyReportState
    if (quarterlyReport != null) {
        com.hos.games.fundmanager.ui.board.QuarterlyReportScreen(
            state = quarterlyReport,
            onContinueToBoardMeeting = { gameViewModel.dismissQuarterlyReport() }
        )
    }

    val boardMeeting = gameViewModel.boardMeetingState
    if (boardMeeting != null) {
        BoardMeetingScreen(
            state = boardMeeting,
            playerName = playerName,
            onContinue = { gameViewModel.dismissBoardMeeting() },
            onExitToJobOffers = {
                gameViewModel.dismissBoardMeeting()
                onBackToOffers()
            }
        )
    }

    val yearEndBonus = gameViewModel.yearEndBonusState
    if (yearEndBonus != null &&
        gameViewModel.latestWeekSummary == null &&
        gameViewModel.quarterlyReportState == null &&
        gameViewModel.boardMeetingState == null
    ) {
        EndOfYearBonusDialog(
            state = yearEndBonus,
            playerName = playerName,
            onContinue = { gameViewModel.dismissYearEndBonusModal() }
        )
    }

    val starModal = gameViewModel.starEarnedModal
    if (starModal != null) {
        AlertDialog(
            onDismissRequest = { gameViewModel.dismissStarEarnedModal() },
            containerColor = Color(0xFF0D1014),
            title = {
                Text(
                    text = "★ Star Earned!",
                    color = AmberWarning,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Congratulations! You completed ${starModal.yearsCompleted} years at ${starModal.officeName}.",
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Total stars: ★ ${starModal.starsEarnedTotal} — higher-tier job openings are now closer to unlocking.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { gameViewModel.dismissStarEarnedModal() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    )
                ) {
                    Text(text = "Continue", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val endState = gameViewModel.gameEndState
    if (endState != null) {
        EndOfGameDialog(
            state = endState,
            playerName = playerName,
            onReturnToJobOffers = {
                gameViewModel.retireAsChairman()
                onBackToOffers()
            },
            onViewFinalPortfolio = {
                gameViewModel.dismissGameEndModal()
            },
            onExtendTenYears = {
                gameViewModel.extendCareerTenYears()
            }
        )
    }

    if (gameViewModel.showReviewModal) {
        ReviewModal(
            onSubmit = { rating, comment -> gameViewModel.submitReview(rating, comment) },
            onDismiss = { gameViewModel.dismissReviewModal() }
        )
    }

    val canShowTeamModals = gameViewModel.latestWeekSummary == null &&
        gameViewModel.pendingRandomEventModal == null &&
        gameViewModel.quarterlyReportState == null &&
        gameViewModel.boardMeetingState == null &&
        gameViewModel.yearEndBonusState == null

    val rcaModal = gameViewModel.activeRcaModal
    val autoCloseModal = gameViewModel.autoCloseNoticeModal
    val empBonusModal = gameViewModel.employeeBonusModal
    val layoffModal = gameViewModel.boardLayoffModal
    val skillModal = gameViewModel.skillAllocationModal
    val itFailModal = gameViewModel.itTradeFailureModal
    val resignModal = gameViewModel.employeeResignationModal
    val topAppModal = gameViewModel.topApplicantModal

    if (canShowTeamModals && rcaModal != null) {
        RcaModalSheet(
            state = rcaModal,
            managerWarningsCount = gameViewModel.managerWarningsCount,
            onAssignWarning = { targetId -> gameViewModel.assignRcaWarning(targetId) }
        )
    } else if (canShowTeamModals && autoCloseModal != null) {
        AutoCloseNoticeModalSheet(
            state = autoCloseModal,
            onGoToPendingOrders = {
                gameViewModel.dismissAutoCloseNoticeModal()
                selectedTab = 1
            },
            onDismiss = { gameViewModel.dismissAutoCloseNoticeModal() }
        )
    } else if (canShowTeamModals && empBonusModal != null) {
        EmployeeBonusDialog(
            state = empBonusModal,
            onAllocate = { allocations, hikesPct -> gameViewModel.allocateEmployeeBonuses(allocations, hikesPct) },
            onDismiss = { gameViewModel.dismissEmployeeBonusModal() }
        )
    } else if (canShowTeamModals && layoffModal != null) {
        BoardLayoffModalSheet(
            state = layoffModal,
            onConfirmLayoffs = { ids -> gameViewModel.executeBoardMandatedLayoffs(ids) }
        )
    } else if (canShowTeamModals && skillModal != null) {
        SkillAllocationDialog(
            state = skillModal,
            onAllocate = { allocations -> gameViewModel.allocateEmployeeSkillPoints(allocations) },
            onDismiss = { gameViewModel.dismissSkillAllocationModal() }
        )
    } else if (canShowTeamModals && itFailModal != null) {
        ItFailureModalSheet(
            state = itFailModal,
            onGoToItTeam = {
                gameViewModel.dismissItTradeFailureModal()
                teamInitialDept = TeamDepartment.IT
                selectedTab = 4
            },
            onDismiss = { gameViewModel.dismissItTradeFailureModal() }
        )
    } else if (canShowTeamModals && resignModal != null) {
        EmployeeResignationModal(
            state = resignModal,
            onRetain = { id -> gameViewModel.retainEmployeeWithRaise(id) },
            onAcceptNotice = { id -> gameViewModel.acceptEmployeeResignation(id) }
        )
    } else if (canShowTeamModals && topAppModal != null) {
        TopApplicantModalSheet(
            state = topAppModal,
            onGoToTeam = { dept ->
                gameViewModel.dismissTopApplicantModal()
                teamInitialDept = dept
                selectedTab = 4
            },
            onDismiss = { gameViewModel.dismissTopApplicantModal() }
        )
    }
}
