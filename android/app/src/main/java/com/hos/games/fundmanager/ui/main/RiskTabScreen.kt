package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

private val RiskYellow = Color(0xFFFFD166)

private data class RiskMetricGuideInfo(
    val title: String,
    val valueText: String,
    val statusColor: Color,
    val meaning: String,
    val howToFix: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskTabScreen(
    gameViewModel: GameViewModel,
    onAssetClick: (MarketInstrument) -> Unit,
    onRiskTradeClick: (MarketInstrument, String?) -> Unit,
    onManageTeam: () -> Unit
) {
    val offer = gameViewModel.activeOffer
    val risks = remember(gameViewModel.positionRisks) {
        gameViewModel.positionRisks.sortedBy {
            when (it.flag) {
                RiskFlag.RED -> 0
                RiskFlag.ORANGE -> 1
                RiskFlag.YELLOW -> 2
                RiskFlag.GREEN -> 3
            }
        }
    }
    var selectedSeverityFilter by remember { mutableStateOf<RiskFlag?>(null) }
    var selectedMetricGuide by remember { mutableStateOf<RiskMetricGuideInfo?>(null) }

    val dd = gameViewModel.currentDrawdown6mPct()
    val ddLimit = offer?.maxFall6mPct ?: 8.0
    val ddColor = when {
        dd > ddLimit -> ErrorRed
        dd >= ddLimit * 0.7 -> RiskYellow
        else -> BrandGreen
    }

    val maxHold = gameViewModel.largestHoldingWeightPct()
    val maxHoldLimit = offer?.maxSingleHoldingPct ?: 15.0
    val maxHoldColor = when {
        maxHold > maxHoldLimit -> ErrorRed
        maxHold >= maxHoldLimit * 0.8 -> RiskYellow
        else -> BrandGreen
    }

    val safePct = gameViewModel.safeAssetsWeightPct()
    val minSafe = offer?.minSafeAssetsPct ?: 30.0
    val safeColor = when {
        safePct < minSafe -> ErrorRed
        safePct < minSafe * 1.15 -> RiskYellow
        else -> BrandGreen
    }

    val cryptoPct = gameViewModel.cryptoWeightPct()
    val maxCrypto = offer?.maxCryptoPct ?: 2.0
    val cryptoColor = when {
        cryptoPct > maxCrypto -> ErrorRed
        maxCrypto > 0.0 && cryptoPct >= maxCrypto * 0.75 -> RiskYellow
        else -> BrandGreen
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        val overallRisk = gameViewModel.overallPortfolioRiskFlag()
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Risk",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colorForRiskFlag(overallRisk).copy(alpha = 0.15f))
                        .border(1.dp, colorForRiskFlag(overallRisk).copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = overallRisk.label,
                        color = colorForRiskFlag(overallRisk),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            TeamRatingStars(level = gameViewModel.riskLevel)
        }
        Text(
            text = "${gameViewModel.riskCoveragePctForLevel()}% coverage",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizonSelectorRow(
            horizons = gameViewModel.availableHorizonsForLevel(gameViewModel.riskLevel),
            selectedWeeks = gameViewModel.selectedRiskHorizonWeeks,
            onSelect = { gameViewModel.setRiskHorizonWeeks(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RiskMetricMiniCard(
                label = "6m fall",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", dd, ddLimit),
                statusColor = ddColor,
                onClick = {
                    selectedMetricGuide = RiskMetricGuideInfo(
                        title = "6-Month Fall (Drawdown)",
                        valueText = String.format(Locale.US, "%.1f%% / %.0f%% limit", dd, ddLimit),
                        statusColor = ddColor,
                        meaning = "Measures the largest drop of your deployed investments from their cost basis. Breaching the ${ddLimit.toInt()}% limit triggers weekly confidence penalties and board warnings.",
                        howToFix = "Exit or trim losing positions and shift capital into USD Cash or Bonds so deployed drawdown stays below ${String.format(Locale.US, "%.1f%%", ddLimit * 0.7)} (Green)."
                    )
                },
                modifier = Modifier.weight(1f)
            )
            RiskMetricMiniCard(
                label = "Max holding",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", maxHold, maxHoldLimit),
                statusColor = maxHoldColor,
                onClick = {
                    selectedMetricGuide = RiskMetricGuideInfo(
                        title = "Max Single Holding",
                        valueText = String.format(Locale.US, "%.1f%% / %.0f%% cap", maxHold, maxHoldLimit),
                        statusColor = maxHoldColor,
                        meaning = "Shows the weight of your largest single position as a % of total fund value. Concentration above ${maxHoldLimit.toInt()}% breaches your mandate.",
                        howToFix = "Sell or cover part of your largest holding until every position is below ${String.format(Locale.US, "%.1f%%", maxHoldLimit * 0.8)} of the fund (Green)."
                    )
                },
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
                value = String.format(Locale.US, "%.0f%% / min %.0f%%", safePct, minSafe),
                statusColor = safeColor,
                onClick = {
                    selectedMetricGuide = RiskMetricGuideInfo(
                        title = "Safe Assets Minimum",
                        valueText = String.format(Locale.US, "%.0f%% / min %.0f%%", safePct, minSafe),
                        statusColor = safeColor,
                        meaning = "Percentage of the fund held in USD Cash, Bonds, and stable FX or Property (within ±5% 2-week fluctuation).",
                        howToFix = "Sell volatile Shares, Crypto, or Commodities to raise Cash, or buy Bonds / stable FX & Property until Safe Assets reach at least ${String.format(Locale.US, "%.0f%%", minSafe * 1.15)} (Green)."
                    )
                },
                modifier = Modifier.weight(1f)
            )
            RiskMetricMiniCard(
                label = "Crypto",
                value = String.format(Locale.US, "%.1f%% / %.0f%%", cryptoPct, maxCrypto),
                statusColor = cryptoColor,
                onClick = {
                    selectedMetricGuide = RiskMetricGuideInfo(
                        title = "Crypto Exposure Cap",
                        valueText = String.format(Locale.US, "%.1f%% / %.0f%% cap", cryptoPct, maxCrypto),
                        statusColor = cryptoColor,
                        meaning = "Total share of the fund invested in Crypto assets. Exceeding ${maxCrypto.toInt()}% violates the office's risk mandate.",
                        howToFix = if (maxCrypto <= 0.0) {
                            "This office prohibits Crypto. Sell all Crypto positions to bring exposure to 0% (Green)."
                        } else {
                            "Trim or sell Crypto holdings until total Crypto weight is below ${String.format(Locale.US, "%.1f%%", maxCrypto * 0.75)} of the fund (Green)."
                        }
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (risks.isEmpty()) {
            Text(
                text = "No open positions to flag yet. All capital is in USD Cash (Green).",
                color = TextSecondary,
                fontSize = 13.sp
            )
        } else {
            val severityOrder = listOf(RiskFlag.RED, RiskFlag.ORANGE, RiskFlag.YELLOW, RiskFlag.GREEN)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                val allSelected = selectedSeverityFilter == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (allSelected) BrandGreen else Color(0xFF15181E))
                        .border(1.dp, if (allSelected) BrandGreen else Color(0xFF282E38), RoundedCornerShape(50))
                        .clickable { selectedSeverityFilter = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "All (${risks.size})",
                        color = if (allSelected) GreenOnPrimary else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                severityOrder.forEach { flag ->
                    val count = risks.count { it.flag == flag }
                    if (count > 0) {
                        val isSel = selectedSeverityFilter == flag
                        val chipColor = colorForRiskFlag(flag)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isSel) chipColor.copy(alpha = 0.22f) else Color(0xFF15181E))
                                .border(1.dp, if (isSel) chipColor else Color(0xFF282E38), RoundedCornerShape(50))
                                .clickable { selectedSeverityFilter = if (isSel) null else flag }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${flag.label} ($count)",
                                color = if (isSel) chipColor else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            val displayedRisks = if (selectedSeverityFilter == null) {
                risks
            } else {
                risks.filter { it.flag == selectedSeverityFilter }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                displayedRisks.forEach { r ->
                    val flagColor = colorForRiskFlag(r.flag)
                    val riskInst = gameViewModel.resolveHoldingInstrument(r.holdingId)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, flagColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .then(
                                if (riskInst != null) {
                                    Modifier.clickable { onAssetClick(riskInst) }
                                } else {
                                    Modifier
                                }
                            )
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!r.advisorInitials.isNullOrBlank()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF171C24))
                                        .border(1.dp, Color(0xFF2B323E), RoundedCornerShape(50))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = r.advisorInitials,
                                        color = TextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(flagColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = r.flag.label,
                                    color = flagColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (riskInst != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(BrandGreen)
                                        .clickable { onRiskTradeClick(riskInst, r.advisorEmployeeId) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Trade",
                                        color = GreenOnPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(22.dp))

        // Risk Team Level + Upgrade Card (0.1% of fund size)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Risk team • Level ${gameViewModel.riskLevel} / 5",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                TeamRatingStars(level = gameViewModel.riskLevel)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val lookahead = gameViewModel.lookaheadWeeksForLevel(gameViewModel.riskLevel)
                val levelDesc = "Max lookahead: ${lookahead}w • Level ${gameViewModel.riskLevel} of 5"
                Text(
                    text = levelDesc,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BrandGreen)
                        .clickable { onManageTeam() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Manage team →",
                        color = GreenOnPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Spacer(modifier = Modifier.height(20.dp))
    }

    if (selectedMetricGuide != null) {
        val guide = selectedMetricGuide!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedMetricGuide = null },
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
                Text(
                    text = guide.title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = guide.valueText,
                    color = guide.statusColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "What this means",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = guide.meaning,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (guide.statusColor == ErrorRed) "How to bring to Green" else "Target for Green",
                    color = if (guide.statusColor == ErrorRed) ErrorRed else BrandGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = guide.howToFix,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { selectedMetricGuide = null },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = "Got it", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun HorizonSelectorRow(
    horizons: List<Int>,
    selectedWeeks: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        horizons.forEach { weeks ->
            val selected = weeks == selectedWeeks
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Color.White else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (selected) Color.White else Color(0xFF2C313A),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelect(weeks) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "${weeks}W",
                    color = if (selected) PureBlack else TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun TeamRatingStars(level: Int, maxLevel: Int = 5) {
    val clamped = level.coerceIn(0, maxLevel)
    val gold = Color(0xFFF5B700)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..maxLevel) {
            Text(
                text = if (i <= clamped) "★" else "☆",
                color = if (i <= clamped) gold else gold.copy(alpha = 0.65f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RiskMetricMiniCard(
    label: String,
    value: String,
    statusColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0D1014))
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(text = label, color = TextSecondary, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = statusColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
