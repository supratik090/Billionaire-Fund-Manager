package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailBottomSheet(
    instrument: MarketInstrument,
    gameViewModel: GameViewModel,
    onDismiss: () -> Unit,
    onTradeClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val holding = gameViewModel.holdingFor(instrument.id)
    val currentPrice = gameViewModel.currentPriceFor(instrument.id)
    val trades = gameViewModel.tradesFor(instrument.id)
    val series = gameViewModel.priceSeriesFor(instrument.id)

    val displayValue = holding?.currentValueUsd ?: currentPrice
    val openPnl = holding?.openPnlUsd ?: 0.0
    val realizedPnl = holding?.realizedPnlUsd ?: trades.sumOf { it.realizedPnlUsd }
    val totalPnl = openPnl + realizedPnl
    val openPct = holding?.openPnlPct ?: 0.0

    val headlineColor = when {
        openPnl > 0.0 -> BrandGreen
        openPnl < 0.0 -> ErrorRed
        else -> TextSecondary
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Header
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = instrument.name,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${instrument.country.lowercase().replaceFirstChar { it.uppercase() }} • ${instrument.ticker}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF23272F))
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Value + Return
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (holding != null) GameViewModel.formatMillions(displayValue)
                    else String.format(Locale.US, "$%,.2f", currentPrice),
                    color = TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                if (holding != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = formatSignedPnlWithPct(openPnl, openPct),
                        color = headlineColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3-Column P&L Row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                PnlStatColumn(label = "Open P&L", valueUsd = openPnl)
                PnlStatColumn(label = "Realised P&L", valueUsd = realizedPnl)
                PnlStatColumn(label = "Total P&L", valueUsd = totalPnl)
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Price Chart with Buy (Green) and Sell (Red) dots
            AssetTradeChart(
                series = series,
                trades = trades,
                lineColor = if (openPnl < 0.0) ErrorRed else BrandGreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val firstLabel = series.firstOrNull()?.first?.takeLast(5) ?: ""
                val midLabel = series.getOrNull(series.size / 2)?.first?.takeLast(5) ?: ""
                val lastLabel = series.lastOrNull()?.first?.takeLast(5) ?: ""
                Text(text = firstLabel, color = TextSecondary, fontSize = 11.sp)
                Text(text = midLabel, color = TextSecondary, fontSize = 11.sp)
                Text(text = lastLabel, color = TextSecondary, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Green dot: buy. Red dot: sell.",
                color = TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Research Price Forecast Table (2, 5, 10, 15 weeks)
            val outageActive = gameViewModel.isResearchAndRiskOutageActive()
            val forecastAvailable = gameViewModel.isResearchForecastAvailableFor(instrument.id)
            val forecasts = gameViewModel.researchPriceForecastsFor(instrument.id)
            Text(
                text = "Research price forecast",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (outageActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Research & Risk systems are currently offline due to an active outage.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else if (!forecastAvailable) {
                val covPct = gameViewModel.researchCoveragePctForLevel()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Research forecast is unavailable for this asset at Level ${gameViewModel.researchLevel} ($covPct% market coverage). Upgrade Research to expand coverage.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "Horizon",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Est. price",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Change",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    forecasts.forEachIndexed { idx, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "${item.weeksAhead} weeks",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.isUnlocked && item.projectedPriceUsd != null && item.projectedChangePct != null) {
                                val chg = item.projectedChangePct
                                val chgColor = when {
                                    chg > 0.0 -> BrandGreen
                                    chg < 0.0 -> ErrorRed
                                    else -> TextSecondary
                                }
                                Text(
                                    text = String.format(Locale.US, "$%,.2f", item.projectedPriceUsd),
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.1f%%", chg),
                                    color = chgColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = "Locked",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Lv ${item.requiredLevel}+",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (idx < forecasts.lastIndex) {
                            HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Forecasts are research estimates and may not be accurate.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Risk information row
            val (riskFlag, riskReason) = gameViewModel.riskInfoForDetail(instrument)
            val riskColor = colorForRiskFlag(riskFlag)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, riskColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Risk information",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = riskReason,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(riskColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = riskFlag.label,
                        color = riskColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Your trades
            Text(
                text = "Your trades",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            val queuedForAsset = gameViewModel.pendingOrders.filter { it.instrument.id == instrument.id }
            if (trades.isEmpty() && queuedForAsset.isEmpty()) {
                Text(
                    text = "No trades yet for ${instrument.name}.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                trades.reversed().take(4).forEach { trade ->
                    val isBuy = trade.type == TradeType.BUY
                    val labelColor = when (trade.type) {
                        TradeType.BUY -> BrandGreen
                        TradeType.SELL -> ErrorRed
                        TradeType.SHORT -> Color(0xFFB378FF)
                    }
                    val verb = when (trade.type) {
                        TradeType.BUY -> "Buy"
                        TradeType.SELL -> "Sell"
                        TradeType.SHORT -> "Short"
                    }
                    val pnlVal = when (trade.type) {
                        TradeType.BUY -> (currentPrice - trade.priceUsd) * trade.units
                        TradeType.SHORT -> (trade.priceUsd - currentPrice) * trade.units
                        TradeType.SELL -> trade.realizedPnlUsd
                    }
                    val pnlColor = if (pnlVal >= 0.0) BrandGreen else ErrorRed
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "$verb • ${trade.dateLabel}",
                                    color = labelColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%,d units at $%,.2f",
                                        trade.units,
                                        trade.priceUsd
                                    ),
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatSignedUsd(pnlVal),
                                    color = pnlColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (trade.type == TradeType.SELL) "realised" else "price move since",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    }
                }
                queuedForAsset.forEach { q ->
                    val qColor = when (q.type) {
                        TradeType.BUY -> BrandGreen
                        TradeType.SELL -> ErrorRed
                        TradeType.SHORT -> Color(0xFFB378FF)
                    }
                    val qVerb = when (q.type) {
                        TradeType.BUY -> "Buy"
                        TradeType.SELL -> "Sell"
                        TradeType.SHORT -> "Short"
                    }
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "$qVerb • Queued",
                                    color = qColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%,d units, about %s",
                                        q.units,
                                        GameViewModel.formatCurrency(q.units * q.estimatedPriceUsd)
                                    ),
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "runs next week",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "You hold %,d units. Price now $%,.2f",
                    holding?.units ?: 0L,
                    currentPrice
                ),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Single Trade Button
            Button(
                onClick = onTradeClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGreen,
                    contentColor = GreenOnPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(text = "Trade", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PnlStatColumn(label: String, valueUsd: Double) {
    val color = when {
        valueUsd > 0.0 -> BrandGreen
        valueUsd < 0.0 -> ErrorRed
        else -> TextPrimary
    }
    Column {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatSignedUsd(valueUsd),
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AssetTradeChart(
    series: List<Pair<String, Double>>,
    trades: List<TradeRecord>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (series.isEmpty()) return@Canvas
        val values = series.map { it.second.toFloat() }
        val minVal = values.minOrNull() ?: 0f
        val maxVal = values.maxOrNull() ?: 1f
        val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f

        val count = values.size
        val path = Path().apply {
            values.forEachIndexed { idx, v ->
                val x = if (count == 1) size.width / 2f else (idx.toFloat() / (count - 1)) * size.width
                val y = if (maxVal == minVal) size.height / 2f else size.height - ((v - minVal) / span) * (size.height * 0.85f) - (size.height * 0.08f)
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Draw trade dots on matching points
        val dateToIdx = series.mapIndexed { idx, pair -> pair.first to idx }.toMap()
        trades.forEach { t ->
            val idx = dateToIdx.values.lastOrNull() ?: (count - 1)
            val x = if (count == 1) size.width / 2f else (idx.toFloat() / (count - 1)) * size.width
            val v = values[idx]
            val y = if (maxVal == minVal) size.height / 2f else size.height - ((v - minVal) / span) * (size.height * 0.85f) - (size.height * 0.08f)
            drawCircle(
                color = if (t.type == TradeType.BUY) BrandGreen else ErrorRed,
                radius = 5.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

private fun formatSignedUsd(usd: Double): String {
    val sign = if (usd > 0.0) "+" else if (usd < 0.0) "-" else ""
    val a = abs(usd)
    return when {
        a >= 1_000_000_000.0 -> String.format(Locale.US, "%s$%.2fB", sign, a / 1_000_000_000.0)
        a >= 1_000_000.0 -> String.format(Locale.US, "%s$%.2fM", sign, a / 1_000_000.0)
        else -> String.format(Locale.US, "%s$%,.0f", sign, a)
    }
}

private fun formatSignedPnlWithPct(usd: Double, pct: Double): String {
    val sign = if (usd >= 0.0) "+" else "-"
    val a = abs(usd)
    val valText = when {
        a >= 1_000_000_000.0 -> String.format(Locale.US, "%s$%.2fB", sign, a / 1_000_000_000.0)
        a >= 1_000_000.0 -> String.format(Locale.US, "%s$%.2fM", sign, a / 1_000_000.0)
        else -> String.format(Locale.US, "%s$%,.0f", sign, a)
    }
    return String.format(Locale.US, "%s (%s%.1f%%)", valText, sign, abs(pct))
}
