package com.hos.games.fundmanager.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.main.GameViewModel
import com.hos.games.fundmanager.ui.main.QuarterlyReportState
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun QuarterlyReportScreen(
    state: QuarterlyReportState,
    onContinueToBoardMeeting: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var vibrationEnabled by remember { mutableStateOf(HapticsHelper.isVibrationPrefOn(context)) }
    var skipped by remember(state) { mutableStateOf(reducedMotion) }
    var stage by remember(state) { mutableIntStateOf(if (reducedMotion) 6 else 0) }
    val sparklineProgress = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val scrollState = rememberScrollState()

    val cardBg = Color(0xFF0D1014)
    val cardBorder = Color(0xFF1F242B)
    val isGain = state.investmentPnlUsd >= 0.0
    val heroColor = if (isGain) BrandGreen else ErrorRed

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (skipped) {
            stage = 6
            sparklineProgress.snapTo(1f)
            return@LaunchedEffect
        }

        delay(450)
        stage = 1
        sparklineProgress.animateTo(1f, tween(durationMillis = 1400, easing = FastOutSlowInEasing))

        stage = 2
        if (state.maxDrawdownPct > state.maxDrawdownLimitPct) {
            HapticsHelper.vibrateOneShot(context, 40)
        }

        delay(550)
        stage = 3
        delay(350)
        stage = 4
        delay(350)
        stage = 5
        if (state.eventsThisQuarter.any { it.amountUsd < 0.0 }) {
            HapticsHelper.vibrateOneShot(context, 30)
        }

        delay(550)
        stage = 6
    }

    // Gently auto-scroll as lower cards reveal unless user manually scrolled
    LaunchedEffect(stage) {
        if (!skipped && !scrollState.isScrollInProgress && stage >= 4) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .then(
                if (stage < 6) {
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Header Row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Quarterly report",
                    color = TextPrimary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (vibrationEnabled) Color(0xFF0E1B12) else Color(0xFF171A20))
                            .border(
                                1.dp,
                                if (vibrationEnabled) BrandGreen.copy(alpha = 0.6f) else DarkDivider,
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                vibrationEnabled = !vibrationEnabled
                                HapticsHelper.setVibrationPref(context, vibrationEnabled)
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = "Toggle vibration",
                            tint = if (vibrationEnabled) BrandGreen else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, DarkDivider, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.quarterLabel,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = state.officeAndPeriod,
                color = TextSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Card: Investment profit / loss + animated sparkline + summary rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "Investment profit / loss",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    val pnlSign = if (isGain) "+" else "-"
                    Text(
                        text = "$pnlSign${GameViewModel.formatMillions(kotlin.math.abs(state.investmentPnlUsd))}",
                        color = heroColor,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = String.format(Locale.US, "%+.1f%%", state.investmentPnlPct),
                        color = heroColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                QuarterSparkline(
                    points = state.weeklyValues,
                    color = heroColor,
                    progress = sparklineProgress.value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)

                QuarterSummaryRow("Start of fund", GameViewModel.formatMillions(state.startValueUsd))
                val pnlStr = (if (isGain) "+" else "-") + GameViewModel.formatMillions(kotlin.math.abs(state.investmentPnlUsd))
                QuarterSummaryRow("Investment profit / loss", pnlStr, valueColor = heroColor)
                val cashSign = when {
                    state.moneyAddedAndWithdrawnUsd > 0.0 -> "+"
                    state.moneyAddedAndWithdrawnUsd < 0.0 -> "-"
                    else -> ""
                }
                QuarterSummaryRow(
                    "Money added and withdrawn",
                    "$cashSign${GameViewModel.formatMillions(kotlin.math.abs(state.moneyAddedAndWithdrawnUsd))}"
                )
                QuarterSummaryRow("End of fund", GameViewModel.formatMillions(state.endValueUsd))
                val envColor = when (state.marketEnvironmentLabel.lowercase()) {
                    "hard" -> ErrorRed
                    "medium" -> AmberWarning
                    else -> BrandGreen
                }
                QuarterSummaryRow("Market env", state.marketEnvironmentLabel, valueColor = envColor)
                QuarterSummaryRow(
                    "Quarter growth",
                    String.format(Locale.US, "%+.1f%%", state.investmentPnlPct),
                    valueColor = heroColor,
                    showDivider = false
                )
            }

            // 2-Column Mini Cards: Max drawdown & Board target
            StagedRevealCard(visible = stage >= 2) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(text = "Max drawdown", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        val ddColor = when {
                            state.maxDrawdownPct > state.maxDrawdownLimitPct -> ErrorRed
                            state.maxDrawdownPct > state.maxDrawdownLimitPct * 0.6 -> AmberWarning
                            else -> BrandGreen
                        }
                        Text(
                            text = String.format(Locale.US, "-%.1f%%", state.maxDrawdownPct),
                            color = ddColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(Locale.US, "Limit %.0f%%", state.maxDrawdownLimitPct),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(text = "Board target", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.metQuarterTarget) "On track" else "Behind",
                            color = if (state.metQuarterTarget) BrandGreen else AmberWarning,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(
                                Locale.US,
                                "%+.1f%% vs %.1f%%",
                                state.investmentPnlPct,
                                state.targetDuePct
                            ),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Highlights + Performers
            StagedRevealCard(visible = stage >= 3) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Highlights",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        state.highlights.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Performers",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val top = state.topPerformer
                        if (top != null) {
                            QuarterlyPerformerRow(prefix = "Top", item = top)
                        }
                        val worst = state.worstPerformer
                        if (worst != null) {
                            QuarterlyPerformerRow(prefix = "Worst", item = worst)
                        }
                        if (top == null && worst == null) {
                            Text(text = "No open positions this quarter.", color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            // P&L by source
            StagedRevealCard(visible = stage >= 4) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "P&L by source",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.pnlBySource.forEachIndexed { idx, (label, valUsd) ->
                        val color = when {
                            valUsd > 1000.0 -> BrandGreen
                            valUsd < -1000.0 -> ErrorRed
                            else -> TextPrimary
                        }
                        val sign = when {
                            valUsd > 1000.0 -> "+"
                            valUsd < -1000.0 -> "-"
                            else -> ""
                        }
                        QuarterSummaryRow(
                            label = label,
                            value = "$sign${GameViewModel.formatMillions(kotlin.math.abs(valUsd))}",
                            valueColor = color,
                            showDivider = idx < state.pnlBySource.lastIndex
                        )
                    }
                }
            }

            // Random events this quarter
            StagedRevealCard(visible = stage >= 5) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Random events this quarter",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.eventsThisQuarter.isEmpty()) {
                        Text(
                            text = "No random events occurred this quarter.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    } else {
                        state.eventsThisQuarter.forEachIndexed { idx, ev ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = ev.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(text = ev.subtitle, color = TextSecondary, fontSize = 12.sp)
                                }
                                if (kotlin.math.abs(ev.amountUsd) >= 1.0) {
                                    val sign = if (ev.amountUsd >= 0.0) "+" else "-"
                                    Text(
                                        text = "$sign${GameViewModel.formatMillions(kotlin.math.abs(ev.amountUsd))}",
                                        color = if (ev.amountUsd >= 0.0) BrandGreen else ErrorRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (idx < state.eventsThisQuarter.lastIndex) {
                                HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (stage < 6) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "Tap anywhere to skip",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            } else {
                StagedRevealCard(visible = true) {
                    Button(
                        onClick = onContinueToBoardMeeting,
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
                            text = "Continue to board meeting",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuarterSummaryRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp)
        ) {
            Text(text = label, color = TextSecondary, fontSize = 13.sp)
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (showDivider) {
            HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
        }
    }
}

@Composable
private fun QuarterlyPerformerRow(
    prefix: String,
    item: com.hos.games.fundmanager.ui.main.QuarterlyPerformerItem
) {
    val s = if (item.pnlUsd >= 0.0) "+" else "-"
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = "$prefix: ${item.name}",
            color = TextPrimary,
            fontSize = 13.sp,
            maxLines = 2,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = String.format(Locale.US, "%s%s · %+.1f%%", s, GameViewModel.formatMillions(kotlin.math.abs(item.pnlUsd)), item.pnlPct),
            color = if (item.pnlUsd >= 0.0) BrandGreen else ErrorRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            softWrap = false,
            maxLines = 1
        )
    }
}

@Composable
private fun QuarterSparkline(
    points: List<Float>,
    color: Color,
    progress: Float = 1f,
    modifier: Modifier = Modifier
) {
    val safePoints = if (points.size >= 2) points else listOf(1f, 1f)
    Canvas(modifier = modifier) {
        val minVal = safePoints.minOrNull() ?: 0f
        val maxVal = safePoints.maxOrNull() ?: 1f
        val range = (maxVal - minVal).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (safePoints.size - 1).coerceAtLeast(1)
        val fullPath = Path()
        safePoints.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minVal) / range) * (size.height * 0.8f) - size.height * 0.1f
            if (i == 0) fullPath.moveTo(x, y) else fullPath.lineTo(x, y)
        }
        val pm = PathMeasure()
        pm.setPath(fullPath, false)
        val len = pm.length
        val partialPath = Path()
        val clamped = progress.coerceIn(0f, 1f)
        pm.getSegment(0f, len * clamped, partialPath, true)
        drawPath(
            path = partialPath,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        if (clamped > 0.02f) {
            val pos = pm.getPosition(len * clamped)
            drawCircle(color = color, radius = 4.dp.toPx(), center = pos)
        }
    }
}
