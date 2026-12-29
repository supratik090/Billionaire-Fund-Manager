package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.board.HapticsHelper
import com.hos.games.fundmanager.ui.board.StagedRevealCard
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekCompleteModalSheet(
    summary: WeekSummary,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var skipped by remember(summary) { mutableStateOf(reducedMotion) }
    var stage by remember(summary) { mutableIntStateOf(if (reducedMotion) 10 else 0) }
    var showFooter by remember(summary) { mutableStateOf(reducedMotion) }
    val scrollState = rememberScrollState()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(summary, skipped) {
        if (skipped) {
            stage = 10
            showFooter = true
            return@LaunchedEffect
        }
        delay(250)
        stage = 1
        HapticsHelper.vibrateOneShot(context, 25)

        delay(550)
        stage = 2
        if (summary.portfolioRiskFlag == RiskFlag.RED) {
            HapticsHelper.vibrateOneShot(context, 120)
        } else {
            HapticsHelper.vibrateOneShot(context, 35)
        }

        delay(550)
        stage = 3

        delay(550)
        stage = 4
        showFooter = true
        HapticsHelper.vibrateOneShot(context, 30)
    }

    LaunchedEffect(stage) {
        if (!skipped && stage >= 2) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        containerColor = Color(0xFF111317),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!showFooter) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            HapticsHelper.cancel(context)
                            skipped = true
                        }
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(scrollState)
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 22.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.titleOverride ?: "Week ${summary.weekNumber} complete",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary.dateLabel,
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF23272F))
                        .clickable(onClick = onContinue)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            StagedRevealCard(visible = stage >= 1) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val deltaPct = summary.fundDeltaPct
                    val deltaUsd = summary.fundDeltaUsd
                    val moodAccent = when {
                        deltaPct > 5.0 -> BrandGreen
                        deltaPct < -1.0 -> ErrorRed
                        else -> Color(0xFF4C8DFF)
                    }
                    val moodLabel = when {
                        deltaPct > 5.0 -> "Happy"
                        deltaPct < -1.0 -> "Sad"
                        else -> "Neutral"
                    }
                    val moodTextOnBadge = if (deltaPct <= 5.0 && deltaPct >= -1.0) Color.White else Color.Black
                    val deltaSign = if (deltaUsd >= 0.0) "+" else ""
                    val pctSign = if (deltaPct >= 0.0) "+" else ""

                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(moodAccent.copy(alpha = 0.10f))
                            .border(1.dp, moodAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Fund value change",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(moodAccent)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = moodLabel,
                                    color = moodTextOnBadge,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$deltaSign${GameViewModel.formatCurrency(deltaUsd)} ($pctSign${String.format(Locale.US, "%.2f", deltaPct)}%)",
                            color = moodAccent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Start: ${GameViewModel.formatCurrency(summary.startFundValueUsd)}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "End: ${GameViewModel.formatCurrency(summary.fundValueUsd)}",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (summary.boardAlertTitle != null) {
                val isPositiveAlert = summary.boardAlertTitle.contains("Passed", ignoreCase = true)
                val alertColor = if (isPositiveAlert) BrandGreen else ErrorRed
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(alertColor.copy(alpha = 0.12f))
                        .border(1.dp, alertColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = summary.boardAlertTitle,
                        color = alertColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.boardAlertDetails.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        summary.boardAlertDetails.forEach { detail ->
                            Text(
                                text = "• $detail",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (summary.teamUpdates.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Team updates",
                        color = BrandGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    summary.teamUpdates.forEach { upd ->
                        Text(
                            text = "• $upd",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Orders executed
            Text(
                text = "Orders executed",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (summary.executedOrders.isEmpty()) {
                Text(
                    text = "No orders executed this week.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            } else {
                summary.executedOrders.forEach { order ->
                    val amountColor = when {
                        order.isFailed -> ErrorRed
                        order.type == TradeType.BUY -> BrandGreen
                        else -> ErrorRed
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = order.label,
                            color = if (order.isFailed) ErrorRed else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (order.isFailed) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (order.amountUsd < 0.0) {
                                String.format(Locale.US, "-$%,.0f", kotlin.math.abs(order.amountUsd))
                            } else {
                                String.format(Locale.US, "$%,.0f", order.amountUsd)
                            },
                            color = amountColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Income accrued
            var showIncomeHelp by remember { mutableStateOf(false) }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Income accrued",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171A20))
                        .border(1.dp, Color(0xFF343B46), CircleShape)
                        .clickable { showIncomeHelp = !showIncomeHelp }
                ) {
                    Text(
                        text = "?",
                        color = BrandGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (showIncomeHelp) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF11151B))
                        .border(1.dp, Color(0xFF262D37), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Income schedule (paid to Cash)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "• Idle Cash: Weekly 3M US T-Bill sweep", color = TextSecondary, fontSize = 12.sp)
                    Text(text = "• Bonds: Semi-annual coupon (every 26w, 2.0%)", color = TextSecondary, fontSize = 12.sp)
                    Text(text = "• Shares: Quarterly dividend (every 13w, 0.5%)", color = TextSecondary, fontSize = 12.sp)
                    Text(text = "• Business: Quarterly cashflow profit (every 13w, 2.5%)", color = TextSecondary, fontSize = 12.sp)
                    Text(text = "• Property: Monthly rent (every 4w, 0.4%)", color = TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
                summary.incomeLines.filter { it.amountUsd >= 0.0 }.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(text = line.label, color = TextSecondary, fontSize = 14.sp)
                    Text(
                        text = String.format(Locale.US, "+$%,.0f", line.amountUsd),
                        color = BrandGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                    Text(text = "Total income", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = String.format(Locale.US, "+$%,.0f", summary.totalIncomeUsd.coerceAtLeast(0.0)),
                        color = BrandGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (summary.expenseLines.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Expenses",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    summary.expenseLines.forEach { exp ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Text(text = exp.label, color = TextSecondary, fontSize = 14.sp)
                            Text(
                                text = String.format(Locale.US, "-$%,.0f", kotlin.math.abs(exp.amountUsd)),
                                color = ErrorRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Your position
            StagedRevealCard(visible = stage >= 2) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Your position",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(text = "Fund value", color = TextSecondary, fontSize = 14.sp)
                Text(
                    text = GameViewModel.formatMillions(summary.fundValueUsd),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(text = "Cash", color = TextSecondary, fontSize = 14.sp)
                Text(
                    text = GameViewModel.formatMillions(summary.cashUsd),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    text = "Board confidence",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(end = 12.dp)
                )
                val deltaText = when {
                    summary.confidenceDelta > 0 -> " (+${summary.confidenceDelta})"
                    summary.confidenceDelta < 0 -> " (${summary.confidenceDelta})"
                    else -> ""
                }
                val confColor = when {
                    summary.boardConfidence < 50 -> ErrorRed
                    summary.confidenceDelta > 0 -> BrandGreen
                    summary.confidenceDelta < 0 -> ErrorRed
                    else -> AmberWarning
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${summary.boardConfidence}/100$deltaText",
                        color = confColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.boardConfidence < 50) {
                        Text(
                            text = "Low confidence",
                            color = ErrorRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (summary.portfolioRiskFlag == RiskFlag.RED || summary.portfolioRiskFlag == RiskFlag.ORANGE) {
                val rColor = if (summary.portfolioRiskFlag == RiskFlag.RED) ErrorRed else Color(0xFFFF8A33)
                val riskyPct = summary.riskyWeightPct.toInt()
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(rColor.copy(alpha = 0.12f))
                        .border(1.dp, rColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (summary.portfolioRiskFlag == RiskFlag.RED) {
                            "⚠ High Risk Warning: RED ($riskyPct% at risk)"
                        } else {
                            "⚠ Risk Warning: ORANGE ($riskyPct% at risk)"
                        },
                        color = rColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.portfolioRiskFlag == RiskFlag.RED) {
                        Text(
                            text = "${summary.consecutiveRedRiskWeeks}/6 consecutive weeks under RED risk (-2 confidence every 6 weeks).",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            if (summary.objectiveStatuses.isNotEmpty()) {
                val metCount = summary.objectiveStatuses.count { it.isMet }
                val totalCount = summary.objectiveStatuses.size
                val pendingCount = (totalCount - metCount).coerceAtLeast(0)
                val objColor = when {
                    pendingCount >= 3 -> ErrorRed
                    pendingCount == 0 -> BrandGreen
                    else -> Color(0xFFFF8A33)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(objColor.copy(alpha = 0.12f))
                        .border(1.dp, objColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (pendingCount == 0) {
                            "✓ Objectives: All $metCount/$totalCount met"
                        } else {
                            "Objectives: $metCount/$totalCount met ($pendingCount pending)"
                        },
                        color = objColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (summary.confidenceReasons.isNotEmpty()) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    summary.confidenceReasons.forEach { reason ->
                        val rColor = when {
                            reason.startsWith("+") -> BrandGreen
                            reason.startsWith("-") -> ErrorRed
                            else -> TextSecondary
                        }
                        Text(
                            text = "• $reason",
                            color = rColor,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }
                }
            }

            StagedRevealCard(visible = stage >= 4) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (summary.topMovers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Largest movements (Top 5)",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                summary.topMovers.forEachIndexed { idx, mover ->
                    val isFavorable = if (mover.isShort) mover.changePct <= 0.0 else mover.changePct >= 0.0
                    val moveColor = if (isFavorable) BrandGreen else ErrorRed
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                    ) {
                        RegionBadge(country = mover.country, size = 32.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mover.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(Locale.US, "Price $%,.2f", mover.currentPriceUsd),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%+.2f%%", mover.changePct),
                            color = moveColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (idx < summary.topMovers.lastIndex) {
                        HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGreen,
                    contentColor = GreenOnPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Close",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
