package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.board.BoardMeetingScreen
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun MainDashboardScreen(
    gameViewModel: GameViewModel,
    playerName: String,
    onBackToOffers: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Home", "Orders", "Research")

    var showChooseAssetSheet by remember { mutableStateOf(false) }
    var activeDetailInstrument by remember { mutableStateOf<MarketInstrument?>(null) }
    var showTradeActionSheet by remember { mutableStateOf(false) }
    var activeTradeType by remember { mutableStateOf<TradeType?>(null) }
    var editingPendingOrder by remember { mutableStateOf<PendingOrder?>(null) }
    var suggestedOrderUnits by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = PureBlack,
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(PureBlack)) {
                HorizontalDivider(color = DarkDivider, thickness = 1.dp)
                Row(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable { selectedTab = idx }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(if (active) BrandGreen else Color.Transparent)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) BrandGreen else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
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
            when (selectedTab) {
                0 -> HomeTabScreen(
                    gameViewModel = gameViewModel,
                    onNavigateToResearch = { selectedTab = 2 },
                    onAssetClick = { id ->
                        suggestedOrderUnits = null
                        showTradeActionSheet = false
                        activeDetailInstrument = gameViewModel.instruments.firstOrNull { it.id == id }
                    },
                    onTradeClick = {
                        showChooseAssetSheet = true
                    },
                    onExitToOffers = onBackToOffers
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
                2 -> ResearchTabScreen(
                    gameViewModel = gameViewModel,
                    onRecommendationAction = { inst, type, units ->
                        editingPendingOrder = null
                        suggestedOrderUnits = units
                        showTradeActionSheet = false
                        activeDetailInstrument = inst
                        activeTradeType = type
                    },
                    onExitToOffers = onBackToOffers
                )
            }
        }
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
            onDismiss = {
                activeTradeType = null
                editingPendingOrder = null
                suggestedOrderUnits = null
                activeDetailInstrument = null
            },
            onOrderExecuted = {
                activeTradeType = null
                editingPendingOrder = null
                suggestedOrderUnits = null
                activeDetailInstrument = null
            }
        )
    }

    val weekSummary = gameViewModel.latestWeekSummary
    if (weekSummary != null) {
        WeekCompleteModalSheet(
            summary = weekSummary,
            onContinue = { gameViewModel.dismissWeekSummary() }
        )
    }

    val randomEventModal = gameViewModel.pendingRandomEventModal
    if (randomEventModal != null) {
        RandomEventModalSheet(
            state = randomEventModal,
            onAccept = { gameViewModel.dismissRandomEventModal() }
        )
    }

    val boardMeeting = gameViewModel.boardMeetingState
    if (boardMeeting != null) {
        BoardMeetingScreen(
            state = boardMeeting,
            onContinue = { gameViewModel.dismissBoardMeeting() },
            onExitToJobOffers = {
                gameViewModel.dismissBoardMeeting()
                onBackToOffers()
            }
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
            onReturnToJobOffers = {
                gameViewModel.dismissGameEndModal()
                onBackToOffers()
            },
            onViewFinalPortfolio = {
                gameViewModel.dismissGameEndModal()
            }
        )
    }

    if (gameViewModel.showReviewModal) {
        ReviewModal(
            onSubmit = { rating, comment -> gameViewModel.submitReview(rating, comment) },
            onDismiss = { gameViewModel.dismissReviewModal() }
        )
    }
}
