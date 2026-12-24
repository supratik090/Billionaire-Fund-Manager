package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun ResearchTabScreen(
    gameViewModel: GameViewModel,
    onRecommendationAction: (MarketInstrument, TradeType, Long) -> Unit,
    onExitToOffers: () -> Unit
) {
    val offer = gameViewModel.activeOffer
    var upgradeError by remember { mutableStateOf<String?>(null) }

    val marketChips = listOf(
        "S&P 500" to "+29%",
        "Nifty 50" to "+12%",
        "Bitcoin" to "+92%"
    )

    val liveNews = gameViewModel.currentWeekNews()
    val recs = gameViewModel.researchRecommendations
    val risks = gameViewModel.positionRisks
    val upgradeCost = gameViewModel.researchUpgradeCostUsd()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Persistent Office Header
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = offer?.officeName ?: "Family Office",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF171A20))
                    .border(1.dp, Color(0xFF282D36), CircleShape)
                    .clickable(onClick = onExitToOffers)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = "Exit to job offers",
                    tint = TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = gameViewModel.currentFullDateLabel(),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                val isLowConf = gameViewModel.boardConfidence < 50
                Text(
                    text = buildAnnotatedString {
                        append("Board confidence ")
                        withStyle(
                            SpanStyle(
                                color = if (isLowConf) ErrorRed else AmberWarning,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("${gameViewModel.boardConfidence}/100")
                        }
                        if (isLowConf) {
                            withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.SemiBold)) {
                                append(" · Low confidence")
                            }
                        }
                    },
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
            Button(
                onClick = { gameViewModel.advanceOneWeek() },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGreen,
                    contentColor = GreenOnPrimary
                )
            ) {
                Text(
                    text = "Next",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = DarkDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(18.dp))

        // 1. Recommendations Section
        Text(
            text = "Recommendations",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (recs.isEmpty()) {
            Text(
                text = "All recommendations for this turn have been acted on. Advance to next week for fresh insights.",
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        var selectedRecommendation by remember { mutableStateOf<ResearchRecommendation?>(null) }
        recs.forEach { rec ->
            val verb = when (rec.tradeType) {
                TradeType.BUY -> "Buy"
                TradeType.SELL -> "Sell"
                TradeType.SHORT -> "Short"
            }
            val btnBg = when (rec.tradeType) {
                TradeType.BUY -> BrandGreen
                TradeType.SELL -> ErrorRed
                TradeType.SHORT -> Color(0xFFA855F7)
            }
            val btnFg = if (rec.tradeType == TradeType.BUY) GreenOnPrimary else Color.White

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRecommendation = rec }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = rec.headerTag,
                    color = BrandGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RegionBadge(country = rec.instrument.country, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (rec.instrument.assetClass == AssetClassType.PROPERTY) {
                                "$verb • ${rec.instrument.name}"
                            } else {
                                String.format(
                                    Locale.US,
                                    "%s %,d units • %s",
                                    verb,
                                    rec.suggestedUnits,
                                    rec.instrument.name
                                )
                            },
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Confidence ${rec.confidencePct}%",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(btnBg)
                            .clickable {
                                onRecommendationAction(rec.instrument, rec.tradeType, rec.suggestedUnits)
                            }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = verb,
                            color = btnFg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = rec.rationale,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = rec.riskNote,
                    color = AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${rec.theoryTitle} • Tap to read forecast",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
        }

        val detailRec = selectedRecommendation
        if (detailRec != null) {
            RecommendationTheoryModal(
                rec = detailRec,
                onDismiss = { selectedRecommendation = null },
                onAction = {
                    selectedRecommendation = null
                    onRecommendationAction(detailRec.instrument, detailRec.tradeType, detailRec.suggestedUnits)
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 2. Risk Team Flagged Positions & Calculations
        Text(
            text = "Risk team",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RiskMetricMiniCard(
                label = "6m fall",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", gameViewModel.currentDrawdown6mPct(), offer?.maxFall6mPct ?: 8.0),
                modifier = Modifier.weight(1f)
            )
            RiskMetricMiniCard(
                label = "Max holding",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", gameViewModel.largestHoldingWeightPct(), offer?.maxSingleHoldingPct ?: 15.0),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RiskMetricMiniCard(
                label = "Safe assets",
                value = String.format(Locale.US, "%.0f%% / min %.0f%%", gameViewModel.safeAssetsWeightPct(), offer?.minSafeAssetsPct ?: 30.0),
                modifier = Modifier.weight(1f)
            )
            RiskMetricMiniCard(
                label = "Crypto",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", gameViewModel.cryptoWeightPct(), offer?.maxCryptoPct ?: 2.0),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (risks.isEmpty()) {
            Text(
                text = "No open positions to flag yet. All capital is in USD Cash (Green).",
                color = TextSecondary,
                fontSize = 13.sp
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                risks.forEach { r ->
                    val flagColor = colorForRiskFlag(r.flag)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, flagColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = r.holdingName,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = r.reason,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(flagColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = r.flag.label,
                                color = flagColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 3. News Section
        Text(
            text = "News",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            marketChips.forEach { (name, pct) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0C0E12))
                        .border(1.dp, Color(0xFF282E38), RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)) {
                                append("$name ")
                            }
                            withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
                                append(pct)
                            }
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "2019 market returns",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        liveNews.forEachIndexed { idx, item ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text(
                    text = "${item.country} • ${item.category} • ${item.monthLabel}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.headline,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Watch: ${item.watch}",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            if (idx < liveNews.lastIndex) {
                HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 4. Research Team Level + Upgrade Card (0.1% of fund size)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "Research team • Level ${gameViewModel.researchLevel} / 5",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val lookahead = gameViewModel.lookaheadWeeksForLevel()
                val levelDesc = "AI lookahead: $lookahead ${if (lookahead == 1) "week" else "weeks"} • Level ${gameViewModel.researchLevel} of 5"
                Text(
                    text = levelDesc,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                if (gameViewModel.researchLevel < 5) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BrandGreen)
                            .clickable {
                                upgradeError = gameViewModel.upgradeResearch()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Upgrade ${GameViewModel.formatCurrency(upgradeCost)}",
                            color = GreenOnPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (upgradeError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = upgradeError ?: "", color = ErrorRed, fontSize = 12.sp)
            } else if (gameViewModel.researchMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = gameViewModel.researchMessage ?: "", color = BrandGreen, fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun RiskMetricMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0D1014))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecommendationTheoryModal(
    rec: ResearchRecommendation,
    onDismiss: () -> Unit,
    onAction: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val verb = when (rec.tradeType) {
        TradeType.BUY -> "Buy"
        TradeType.SELL -> "Sell"
        TradeType.SHORT -> "Short"
    }
    val btnBg = when (rec.tradeType) {
        TradeType.BUY -> BrandGreen
        TradeType.SELL -> ErrorRed
        TradeType.SHORT -> Color(0xFFA855F7)
    }
    val btnFg = if (rec.tradeType == TradeType.BUY) GreenOnPrimary else Color.White

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111317),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RegionBadge(country = rec.instrument.country, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rec.headerTag,
                        color = BrandGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = rec.instrument.name,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = rec.theoryTitle,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = rec.detailedExplanation.ifBlank { rec.rationale },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Forecast confidence: ${rec.confidencePct}%",
                    color = BrandGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = rec.riskNote,
                    color = AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnFg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Place $verb order",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Close",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
