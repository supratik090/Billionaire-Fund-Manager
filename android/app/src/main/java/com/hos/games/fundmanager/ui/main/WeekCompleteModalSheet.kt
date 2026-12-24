package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekCompleteModalSheet(
    summary: WeekSummary,
    onContinue: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onContinue,
        sheetState = sheetState,
        containerColor = Color(0xFF111317),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Text(
                text = "Week ${summary.weekNumber} complete",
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
                    val amountColor = if (order.type == TradeType.BUY) BrandGreen else ErrorRed
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = order.label,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "$%,.0f", order.amountUsd),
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
            summary.incomeLines.forEach { line ->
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
                    text = String.format(Locale.US, "+$%,.0f", summary.totalIncomeUsd),
                    color = BrandGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Your position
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(text = "Board confidence", color = TextSecondary, fontSize = 14.sp)
                val deltaText = when {
                    summary.confidenceDelta > 0 -> " (+${summary.confidenceDelta})"
                    summary.confidenceDelta < 0 -> " (${summary.confidenceDelta})"
                    else -> ""
                }
                val lowConfSuffix = if (summary.boardConfidence < 50) " · Low confidence" else ""
                val confColor = when {
                    summary.boardConfidence < 50 -> ErrorRed
                    summary.confidenceDelta > 0 -> BrandGreen
                    summary.confidenceDelta < 0 -> ErrorRed
                    else -> AmberWarning
                }
                Text(
                    text = "${summary.boardConfidence}/100$deltaText$lowConfSuffix",
                    color = confColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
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

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Your objectives (redesigned to match Home tab "Your objectives" modal)
            Text(
                text = "Your objectives",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.text.buildAnnotatedString {
                    withStyle(androidx.compose.ui.text.SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
                        append("✓ ")
                    }
                    withStyle(androidx.compose.ui.text.SpanStyle(color = TextSecondary)) {
                        append("met now   ")
                    }
                    withStyle(androidx.compose.ui.text.SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)) {
                        append("✗ ")
                    }
                    withStyle(androidx.compose.ui.text.SpanStyle(color = TextSecondary)) {
                        append("not met yet")
                    }
                },
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            summary.objectiveStatuses.forEachIndexed { idx, status ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = status.title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (status.isMet) "✓" else "✗",
                        color = if (status.isMet) BrandGreen else ErrorRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (status.hint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = status.hint,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                if (idx < summary.objectiveStatuses.lastIndex) {
                    Spacer(modifier = Modifier.height(14.dp))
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
                    text = "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
