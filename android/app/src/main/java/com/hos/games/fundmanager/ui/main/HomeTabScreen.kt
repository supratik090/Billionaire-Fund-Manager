package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.offers.riskColorFor
import com.hos.games.fundmanager.ui.offers.riskLabelFor
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeTabScreen(
    gameViewModel: GameViewModel,
    onNavigateToResearch: () -> Unit,
    onAssetClick: (String) -> Unit,
    onTradeClick: () -> Unit,
    onExitToOffers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offer = gameViewModel.activeOffer
    val fundValue = gameViewModel.totalFundValueUsd()
    val returnUsd = gameViewModel.totalReturnUsd()
    val returnPct = gameViewModel.totalReturnPct()
    val targetUsd = gameViewModel.currentYearTargetValueUsd()
    val toGoUsd = (targetUsd - fundValue).coerceAtLeast(0.0)
    val allocations = gameViewModel.allocationByClass()
    val holdings = gameViewModel.holdings

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Header: Office name + Exit icon + Date + Board confidence + Advance 1 week pill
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

        HomeTickerBar(gameViewModel = gameViewModel)

        HorizontalDivider(color = DarkDivider, thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        // Fund Value Hero
        Text(
            text = "Fund value",
            color = TextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = GameViewModel.formatMillions(fundValue),
            color = TextPrimary,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))

        val returnColor = when {
            returnUsd > 0.0 -> BrandGreen
            returnUsd < 0.0 -> ErrorRed
            else -> TextSecondary
        }
        val arrow = when {
            returnUsd > 0.0 -> "▲"
            returnUsd < 0.0 -> "▼"
            else -> "—"
        }
        val sign = if (returnUsd > 0.0) "+" else if (returnUsd < 0.0) "-" else ""
        val absM = abs(returnUsd) / 1_000_000.0
        val absPct = abs(returnPct)
        Text(
            text = String.format(Locale.US, "%s $%.2fM (%s%.1f%%) annual return", arrow, absM, sign, absPct),
            color = returnColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(text = "Cash", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = GameViewModel.formatMillions(gameViewModel.cashUsd),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(text = "Profit / loss", color = TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                val plSign = if (returnUsd > 0.0) "+" else if (returnUsd < 0.0) "-" else ""
                Text(
                    text = String.format(Locale.US, "%s$%.2fM", plSign, absM),
                    color = returnColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = gameViewModel.currentYearTargetLabel(),
                color = TextPrimary,
                fontSize = 14.sp
            )
            Text(
                text = "${GameViewModel.formatMillions(toGoUsd)} to go",
                color = TextSecondary,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Asset Classes Donut + Legend
        Text(
            text = "Asset classes",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AssetAllocationDonut(
                allocations = allocations,
                modifier = Modifier.size(138.dp)
            )
            Spacer(modifier = Modifier.width(24.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                val displayClasses = listOf(
                    AssetClassType.SHARES,
                    AssetClassType.BONDS,
                    AssetClassType.PROPERTY,
                    AssetClassType.COMMODITIES,
                    AssetClassType.CRYPTO,
                    AssetClassType.FX,
                    AssetClassType.BUSINESS,
                    AssetClassType.CASH
                )
                displayClasses.forEach { cls ->
                    val pct = allocations[cls] ?: 0.0
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colorForAssetClass(cls))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cls.label,
                                color = if (pct > 0.0) TextPrimary else TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = if (pct == 0.0) "0%" else String.format(Locale.US, "%.1f%%", pct),
                            color = if (pct > 0.0) TextPrimary else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Your Assets Section + Overall Risk Flag
        val overallRisk = gameViewModel.overallPortfolioRiskFlag()
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Your assets",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colorForRiskFlag(overallRisk).copy(alpha = 0.15f))
                    .border(1.dp, colorForRiskFlag(overallRisk).copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Risk: ${overallRisk.label}",
                    color = colorForRiskFlag(overallRisk),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (holdings.isNotEmpty()) {
            val totalVal = fundValue.coerceAtLeast(1.0)
            val regionExposure = holdings
                .groupBy { it.country }
                .mapValues { (_, list) -> (list.sumOf { it.currentValueUsd } / totalVal) * 100.0 }
                .entries
                .sortedByDescending { it.value }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                regionExposure.forEach { (country, pct) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%s %.1f%%", country, pct),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (holdings.isEmpty()) {
            EmptyAssetsCard(
                cashUsd = gameViewModel.cashUsd,
                onBrowseMarkets = onNavigateToResearch
            )
        } else {
            val grouped = holdings.groupBy { it.assetClass }
            grouped.forEach { (cls, items) ->
                val groupSum = items.sumOf { it.currentValueUsd }
                val groupPct = allocations[cls] ?: 0.0
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colorForAssetClass(cls))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cls.label,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%", groupPct),
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = GameViewModel.formatMillions(groupSum),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items.forEach { holding ->
                    HoldingRow(
                        holding = holding,
                        riskFlag = gameViewModel.riskFlagFor(holding.id),
                        onClick = { onAssetClick(holding.id) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        // Board objectives & Job Offer Risk Appetite
        val offer = gameViewModel.activeOffer
        val objectiveStatuses = gameViewModel.evaluateObjectives()
        var showObjectivesGuideModal by remember { mutableStateOf(false) }

        if (showObjectivesGuideModal) {
            YourObjectivesModalSheet(
                objectives = objectiveStatuses,
                reviewDateLabel = gameViewModel.nextBoardMeetingShortDateLabel(),
                onDismiss = { showObjectivesGuideModal = false }
            )
        }

        if (offer != null || objectiveStatuses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Board objectives",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF171A20))
                            .border(1.dp, Color(0xFF343B46), CircleShape)
                            .clickable { showObjectivesGuideModal = true }
                    ) {
                        Text(
                            text = "?",
                            color = BrandGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (offer != null) {
                    val rColor = riskColorFor(offer.riskAppetite)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(rColor.copy(alpha = 0.15f))
                            .border(1.dp, rColor.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = riskLabelFor(offer.riskAppetite),
                            color = rColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .clickable { showObjectivesGuideModal = true }
                    .padding(14.dp)
            ) {
                if (offer != null) {
                    Text(
                        text = "Mandate limits: Max 6M fall ${offer.maxFall6mPct.toInt()}% · Max holding ${offer.maxSingleHoldingPct.toInt()}% · Safe min ${offer.minSafeAssetsPct.toInt()}%",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    if (objectiveStatuses.isNotEmpty() || gameViewModel.activeRandomEvents.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
                if (gameViewModel.activeRandomEvents.isNotEmpty()) {
                    val pulseTransition = rememberInfiniteTransition(label = "eventFlash")
                    val pulseAlpha = pulseTransition.animateFloat(
                        initialValue = 0.28f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 650),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "eventAlpha"
                    ).value
                    gameViewModel.activeRandomEvents.forEach { activeEvt ->
                        val tmpl = activeEvt.template
                        val evtColor = when (tmpl.kind) {
                            RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
                            RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> ErrorRed
                            RandomEventKind.TECH_FAILURE, RandomEventKind.FUNDING_CALL -> AmberWarning
                            RandomEventKind.GOOD_NEWS_CASH -> BrandGreen
                        }
                        val statusText = if (tmpl.requiredCashUsd > 0.0) {
                            val shortfall = (tmpl.requiredCashUsd - gameViewModel.cashUsd).coerceAtLeast(0.0)
                            if (shortfall > 0.0) "Need ${GameViewModel.formatMillions(shortfall)}" else "Covered"
                        } else {
                            "${activeEvt.remainingWeeks}w left"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(evtColor.copy(alpha = 0.10f * pulseAlpha + 0.05f))
                                .border(1.dp, evtColor.copy(alpha = pulseAlpha), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(evtColor.copy(alpha = pulseAlpha))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tmpl.title,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${activeEvt.remainingWeeks}w remaining · -10 pt penalty if missed",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = statusText,
                                color = evtColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                objectiveStatuses.forEachIndexed { idx, obj ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = obj.title,
                            color = if (obj.isMet) TextPrimary else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (obj.isMet) "✓" else "✗",
                            color = if (obj.isMet) BrandGreen else ErrorRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (idx < objectiveStatuses.lastIndex) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Personal Earnings & Bonus Target Card (resets annual baseline on Jan 1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(text = "Personal earnings", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.US, "$%,.0f", gameViewModel.totalCareerEarningsUsd()),
                    color = BrandGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Salary $%,.0f • Bonus $%,.0f",
                        gameViewModel.salaryEarnedUsd,
                        gameViewModel.bonusEarnedUsd
                    ),
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "${gameViewModel.currentCalendarYear} bonus target",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = GameViewModel.formatMillions(targetUsd),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Est. bonus: $%,.0f",
                        gameViewModel.projectedYearBonusUsd()
                    ),
                    color = if (gameViewModel.projectedYearBonusUsd() > 0.0) BrandGreen else TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onTradeClick,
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
                text = "Trade",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YourObjectivesModalSheet(
    objectives: List<ObjectiveStatusItem>,
    reviewDateLabel: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0D1014),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Text(
                text = "Your objectives",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
                        append("✓ ")
                    }
                    withStyle(SpanStyle(color = TextSecondary)) {
                        append("met now   ")
                    }
                    withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)) {
                        append("✗ ")
                    }
                    withStyle(SpanStyle(color = TextSecondary)) {
                        append("not met yet. The board judges them on $reviewDateLabel.")
                    }
                },
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            objectives.forEachIndexed { idx, obj ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = obj.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (obj.isMet) "✓" else "✗",
                        color = if (obj.isMet) BrandGreen else ErrorRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (obj.hint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = obj.hint,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                if (idx < objectives.lastIndex) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onDismiss,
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
                    text = "Got it",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomeTickerBar(gameViewModel: GameViewModel) {
    val activeEvents = gameViewModel.activeRandomEvents
    val pendingObjs = gameViewModel.evaluateObjectives().filter { !it.isMet }
    val newsItems = gameViewModel.currentWeekNews()
    val weeksToBoard = 26 - (gameViewModel.currentWeekIndex % 26)
    val targetGap = (gameViewModel.currentYearTargetValueUsd() - gameViewModel.totalFundValueUsd()).coerceAtLeast(0.0)

    val tickerText = buildAnnotatedString {
        var hasItem = false
        fun appendSeparator() {
            if (hasItem) {
                withStyle(SpanStyle(color = TextSecondary)) {
                    append("   •   ")
                }
            }
            hasItem = true
        }

        // 1. Active random events
        activeEvents.forEach { evt ->
            appendSeparator()
            val tagColor = when (evt.template.kind) {
                RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> ErrorRed
                RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
                else -> AmberWarning
            }
            withStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.Bold)) {
                append("EVENT ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("${evt.template.title} (${evt.remainingWeeks}w left)")
            }
        }

        // 2. Milestones
        appendSeparator()
        withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
            append("MILESTONE ")
        }
        withStyle(SpanStyle(color = TextPrimary)) {
            if (targetGap <= 0.0) {
                append("${gameViewModel.currentCalendarYear} target met! · Next board meeting in ${weeksToBoard}w")
            } else {
                append("Board meeting in ${weeksToBoard}w · ${GameViewModel.formatMillions(targetGap)} to ${gameViewModel.currentCalendarYear} target")
            }
        }

        if (gameViewModel.boardConfidence < 50) {
            appendSeparator()
            withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)) {
                append("WARNING ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("Low confidence (${gameViewModel.boardConfidence}/100) — fired below 35")
            }
        }

        val portRisk = gameViewModel.overallPortfolioRiskFlag()
        val riskyPct = gameViewModel.riskyAssetsWeightPct().toInt()
        if (portRisk == RiskFlag.RED || portRisk == RiskFlag.ORANGE) {
            appendSeparator()
            val rColor = if (portRisk == RiskFlag.RED) ErrorRed else Color(0xFFFF8A33)
            withStyle(SpanStyle(color = rColor, fontWeight = FontWeight.Bold)) {
                append("RISK ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                if (portRisk == RiskFlag.RED) {
                    val streak = gameViewModel.consecutiveRedRiskWeeks
                    append("Portfolio is RED ($riskyPct% in risky assets · ${streak}/6w before -2 confidence)")
                } else {
                    append("Portfolio is ORANGE ($riskyPct% in risky assets)")
                }
            }
        }

        // 3. Pending objectives
        if (pendingObjs.isNotEmpty()) {
            appendSeparator()
            withStyle(SpanStyle(color = AmberWarning, fontWeight = FontWeight.Bold)) {
                append("OBJECTIVE ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("${pendingObjs.size} pending: ${pendingObjs.take(2).joinToString(", ") { it.title }}")
            }
        }

        // 4. Latest news
        newsItems.take(3).forEach { news ->
            appendSeparator()
            withStyle(SpanStyle(color = Color(0xFF4C8DFF), fontWeight = FontWeight.Bold)) {
                append("NEWS ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append(news.headline)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0D11))
            .padding(vertical = 9.dp)
    ) {
        Text(
            text = tickerText,
            fontSize = 13.sp,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(iterations = Int.MAX_VALUE)
        )
    }
}

@Composable
private fun EmptyAssetsCard(
    cashUsd: Double,
    onBrowseMarkets: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0D1014))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
            .clickable(onClick = onBrowseMarkets)
            .padding(18.dp)
    ) {
        Text(
            text = "No investments deployed yet",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "100% of your capital (${GameViewModel.formatMillions(cashUsd)}) is currently in USD Cash. Open Research to browse markets and deploy capital.",
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        GreenTextLink(
            text = "Browse markets →",
            onClick = onBrowseMarkets
        )
    }
}

@Composable
private fun HoldingRow(holding: HoldingItem, riskFlag: RiskFlag, onClick: () -> Unit) {
    val isGain = holding.openPnlUsd >= 0.0
    val accent = if (isGain) BrandGreen else ErrorRed
    val sign = if (isGain) "+" else "-"
    val changeM = abs(holding.openPnlUsd) / 1_000_000.0

    Column(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            RegionBadge(country = holding.country, size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1.2f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colorForRiskFlag(riskFlag))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = holding.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            MiniSparkline(
                points = holding.sparkline,
                color = accent,
                modifier = Modifier
                    .width(72.dp)
                    .height(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = GameViewModel.formatMillions(holding.currentValueUsd),
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = String.format(Locale.US, "%s$%.2fM", sign, changeM),
                    color = accent,
                    fontSize = 12.sp
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
    }
}

@Composable
private fun MiniSparkline(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f
        val path = Path().apply {
            points.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (points.size - 1)) * size.width
                val y = size.height - ((v - minVal) / span) * size.height
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun AssetAllocationDonut(
    allocations: Map<AssetClassType, Double>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 22.dp.toPx()
        val entries = allocations.entries.filter { it.value > 0.0 }
        if (entries.isEmpty()) {
            drawArc(
                color = colorForAssetClass(AssetClassType.CASH),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            return@Canvas
        }
        var startAngle = -90f
        entries.forEach { (cls, pct) ->
            val sweep = (pct.toFloat() / 100f) * 360f
            drawArc(
                color = colorForAssetClass(cls),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            startAngle += sweep
        }
    }
}

private fun colorForAssetClass(cls: AssetClassType): Color = when (cls) {
    AssetClassType.SHARES -> BrandGreen
    AssetClassType.BONDS -> Color(0xFF4C7EFF)
    AssetClassType.PROPERTY -> Color(0xFFB378FF)
    AssetClassType.COMMODITIES -> Color(0xFFFFCA3A)
    AssetClassType.CRYPTO -> Color(0xFFFF8C2B)
    AssetClassType.FX -> Color(0xFF2EC4B6)
    AssetClassType.BUSINESS -> Color(0xFFFF6EA9)
    AssetClassType.STARTUPS -> Color(0xFF38BDF8)
    AssetClassType.CASH -> Color(0xFF6E737B)
}

internal fun colorForRiskFlag(flag: RiskFlag): Color = when (flag) {
    RiskFlag.GREEN -> BrandGreen
    RiskFlag.YELLOW -> Color(0xFFFFD166)
    RiskFlag.ORANGE -> Color(0xFFFF8C2B)
    RiskFlag.RED -> ErrorRed
}
