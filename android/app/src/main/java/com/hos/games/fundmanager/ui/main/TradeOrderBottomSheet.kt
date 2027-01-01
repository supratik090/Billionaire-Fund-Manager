package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.board.HapticsHelper
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeOrderBottomSheet(
    instrument: MarketInstrument,
    tradeType: TradeType,
    gameViewModel: GameViewModel,
    editingOrder: PendingOrder? = null,
    suggestedUnits: Long? = null,
    advisorEmployeeId: String? = null,
    onDismiss: () -> Unit,
    onOrderExecuted: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isProperty = instrument.assetClass == AssetClassType.PROPERTY
    val isOption = instrument.assetClass == AssetClassType.OPTIONS
    var selectedType by remember(tradeType, editingOrder, isProperty) {
        val initial = editingOrder?.type ?: tradeType
        mutableStateOf(if (isProperty && initial == TradeType.SHORT) TradeType.BUY else initial)
    }
    val heldUnits = gameViewModel.holdingFor(instrument.id)?.units ?: 0L
    val currentPrice = gameViewModel.currentPriceFor(instrument.id)

    var inputInDollars by remember(editingOrder, isProperty) {
        mutableStateOf(false)
    }
    var quantityText by remember(editingOrder, suggestedUnits, isProperty) {
        mutableStateOf(
            when {
                isProperty -> "1"
                editingOrder != null -> editingOrder.units.toString()
                suggestedUnits != null -> suggestedUnits.toString()
                selectedType == TradeType.SELL && heldUnits > 0L -> heldUnits.toString()
                else -> ""
            }
        )
    }
    var autoExitEnabled by remember(editingOrder) {
        mutableStateOf(editingOrder?.autoExitEnabled ?: false)
    }
    var selectedExitWeeks by remember(editingOrder) {
        mutableStateOf(editingOrder?.exitTimelineWeeks ?: 10)
    }
    var isCustomExitWeeks by remember(editingOrder) {
        val w = editingOrder?.exitTimelineWeeks
        mutableStateOf(w != null && w !in listOf(5, 10, 15, 20))
    }
    var customExitText by remember(editingOrder) {
        val w = editingOrder?.exitTimelineWeeks
        mutableStateOf(if (w != null && w !in listOf(5, 10, 15, 20)) w.toString() else "12")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val rawInput = quantityText.toLongOrNull() ?: 0L
    val units = when {
        isProperty -> 1L
        inputInDollars -> if (currentPrice > 0.0) kotlin.math.floor(rawInput.toDouble() / currentPrice).toLong().coerceAtLeast(0L) else 0L
        else -> rawInput
    }
    val effectiveExitWeeks = if (selectedType != TradeType.SELL && !isOption && autoExitEnabled) {
        if (isCustomExitWeeks) {
            (customExitText.toIntOrNull() ?: 0).coerceIn(1, 104)
        } else {
            (selectedExitWeeks ?: 10).coerceIn(1, 104)
        }
    } else {
        null
    }
    val estimatedTotal = units * currentPrice
    val preCheck = gameViewModel.preTradeCheck(instrument, selectedType, units, editingOrder?.id)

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
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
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
                        text = "${instrument.country.lowercase().replaceFirstChar { it.uppercase() }} • Market ${String.format(Locale.US, "$%,.2f", currentPrice)}",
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

            Spacer(modifier = Modifier.height(16.dp))

            val preventSheetDismissNestedScroll = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset = available.copy(x = 0f)

                    override suspend fun onPostFling(
                        consumed: Velocity,
                        available: Velocity
                    ): Velocity = available.copy(x = 0f)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .nestedScroll(preventSheetDismissNestedScroll)
                    .verticalScroll(rememberScrollState())
            ) {
            // Buy / Sell / Short selector (no Short for outright Property or Options)
            if (editingOrder == null) {
                val options = when {
                    isProperty -> listOf(
                        TradeType.BUY to "Buy outright",
                        TradeType.SELL to "Sell outright"
                    )
                    instrument.assetClass == AssetClassType.OPTIONS -> listOf(
                        TradeType.BUY to "Buy option",
                        TradeType.SELL to "Close option"
                    )
                    else -> listOf(
                        TradeType.BUY to "Buy",
                        TradeType.SELL to "Sell",
                        TradeType.SHORT to "Short"
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    options.forEach { (type, label) ->
                        val active = selectedType == type
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) BrandGreen else Color(0xFF23272F))
                                .clickable {
                                    selectedType = type
                                    errorText = null
                                    if (type == TradeType.SELL && heldUnits > 0L && quantityText.isEmpty()) {
                                        quantityText = heldUnits.toString()
                                    }
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (active) GreenOnPrimary else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            if (isProperty) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0C0F))
                        .border(1.dp, Color(0xFF2C2C2E), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (selectedType == TradeType.BUY) {
                            "Outright purchase (whole property)"
                        } else {
                            "Outright sale (whole property)"
                        },
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${instrument.sector} • Value ${GameViewModel.formatCurrency(currentPrice)}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Annual rent: ${GameViewModel.formatCurrency(instrument.annualRentUsd)}/yr (${GameViewModel.formatCurrency(instrument.annualRentUsd / 12.0)}/mo)",
                        color = BrandGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (selectedType) {
                            TradeType.BUY -> "Buy in"
                            TradeType.SELL -> "Sell in"
                            TradeType.SHORT -> "Short in"
                        },
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to "Units", true to "Dollars").forEach { (isDollars, label) ->
                            val active = inputInDollars == isDollars
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) BrandGreen else Color(0xFF23272F))
                                    .clickable {
                                        if (inputInDollars != isDollars) {
                                            val curUnits = units
                                            inputInDollars = isDollars
                                            quantityText = if (curUnits > 0L && currentPrice > 0.0) {
                                                if (isDollars) {
                                                    kotlin.math.round(curUnits * currentPrice).toLong().toString()
                                                } else {
                                                    curUnits.toString()
                                                }
                                            } else {
                                                ""
                                            }
                                            errorText = null
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) GreenOnPrimary else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0C0F))
                        .border(1.dp, Color(0xFF2C2C2E), RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp)
                ) {
                    if (quantityText.isEmpty()) {
                        Text(
                            text = if (inputInDollars) "$0" else "0",
                            color = TextSecondary.copy(alpha = 0.5f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    BasicTextField(
                        value = quantityText,
                        onValueChange = { raw ->
                            quantityText = raw.filter { it.isDigit() }
                            errorText = null
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(BrandGreen),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (inputInDollars) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "= ${String.format(Locale.US, "%,d", units)} units (@ ${String.format(Locale.US, "$%,.2f", currentPrice)})",
                        color = BrandGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            val helperText = when {
                isProperty && selectedType == TradeType.BUY -> if (heldUnits > 0L) {
                    "You already own this property outright."
                } else {
                    "Cash available: ${GameViewModel.formatMillions(gameViewModel.availableMarginCashUsd())}."
                }
                isProperty && selectedType == TradeType.SELL -> if (heldUnits > 0L) {
                    "You own this property outright."
                } else {
                    "You do not own this property."
                }
                selectedType == TradeType.BUY -> "Cash available: ${GameViewModel.formatMillions(gameViewModel.availableMarginCashUsd())}. Market rate ${String.format(Locale.US, "$%,.2f", currentPrice)}."
                selectedType == TradeType.SELL -> "You hold ${String.format(Locale.US, "%,d", heldUnits)} units. Market rate ${String.format(Locale.US, "$%,.2f", currentPrice)}."
                else -> "Cash available as margin: ${GameViewModel.formatMillions(gameViewModel.availableMarginCashUsd())}. You profit if the price falls."
            }
            Text(
                text = helperText,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            val estLabel = if (units > 0L) {
                "${GameViewModel.formatCurrency(estimatedTotal)} (@ ${String.format(Locale.US, "$%,.2f", currentPrice)})"
            } else {
                "—"
            }
            Text(
                text = "Estimate: $estLabel",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (selectedType == TradeType.SELL) {
                val exitLoadPct = gameViewModel.exitLoadPctFor(instrument.assetClass)
                if (exitLoadPct > 0.0) {
                    val exitLoadUsd = estimatedTotal * (exitLoadPct / 100.0)
                    val netUsd = (estimatedTotal - exitLoadUsd).coerceAtLeast(0.0)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (units > 0L) {
                            String.format(
                                Locale.US,
                                "Exit load (%.1f%%): -%s · Net %s",
                                exitLoadPct,
                                GameViewModel.formatCurrency(exitLoadUsd),
                                GameViewModel.formatCurrency(netUsd)
                            )
                        } else {
                            String.format(Locale.US, "Exit load: %.1f%% on sale", exitLoadPct)
                        },
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    if (gameViewModel.isIlliquidAssetClass(instrument.assetClass)) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Settlement: 6–12 weeks (stays in pending orders)",
                            color = AmberWarning,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (selectedType != TradeType.SELL && !isOption) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF262B34), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoExitEnabled = !autoExitEnabled }
                    ) {
                        Checkbox(
                            checked = autoExitEnabled,
                            onCheckedChange = { autoExitEnabled = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = BrandGreen,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = GreenOnPrimary
                            )
                        )
                        Text(
                            text = "Auto exit this trade",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (autoExitEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Exit in (weeks)",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(5, 10, 15, 20).forEach { w ->
                                val active = !isCustomExitWeeks && selectedExitWeeks == w
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) BrandGreen else Color(0xFF171A20))
                                        .border(
                                            width = 1.dp,
                                            color = if (active) BrandGreen else Color(0xFF282D36),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            isCustomExitWeeks = false
                                            selectedExitWeeks = w
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${w}w",
                                        color = if (active) GreenOnPrimary else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCustomExitWeeks) BrandGreen else Color(0xFF171A20))
                                    .border(
                                        width = 1.dp,
                                        color = if (isCustomExitWeeks) BrandGreen else Color(0xFF282D36),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { isCustomExitWeeks = true }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Custom",
                                    color = if (isCustomExitWeeks) GreenOnPrimary else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isCustomExitWeeks) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                        if (isCustomExitWeeks) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Exit in how many weeks? (1 to 104)",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0C0F))
                                    .border(1.dp, Color(0xFF2C2C2E), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp)
                            ) {
                                BasicTextField(
                                    value = customExitText,
                                    onValueChange = { raw ->
                                        customExitText = raw.filter { it.isDigit() }.take(3)
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    cursorBrush = SolidColor(BrandGreen),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        val exitW = effectiveExitWeeks ?: 10
                        val targetWeek = gameViewModel.currentWeekIndex + exitW + 1
                        val targetDate = gameViewModel.fullDateForWeek(targetWeek)
                        val exitVerb = if (selectedType == TradeType.SHORT) "cover" else "sell"
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "System will $exitVerb ${String.format(Locale.US, "%,d", units)} units in week $targetWeek ($targetDate).",
                            color = BrandGreen,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pre-trade check box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF262B34), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Pre-trade check",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preCheck.limitMessage,
                    color = if (preCheck.limitPassed) BrandGreen else AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preCheck.cashMessage,
                    color = when {
                        units <= 0L -> TextSecondary
                        preCheck.cashPassed -> BrandGreen
                        else -> AmberWarning
                    },
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                if (!preCheck.liquidityMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = preCheck.liquidityMessage,
                        color = if (preCheck.liquidityPassed) AmberWarning else ErrorRed,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val cashAfter = preCheck.cashAfterTradeUsd
                val cashAfterFormatted = if (cashAfter < 0.0) {
                    "-${GameViewModel.formatCurrency(-cashAfter)}"
                } else {
                    GameViewModel.formatCurrency(cashAfter)
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cash balance after trade",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = cashAfterFormatted,
                        color = when {
                            cashAfter < 0.0 -> ErrorRed
                            units > 0L -> TextPrimary
                            else -> TextSecondary
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText ?: "",
                    color = ErrorRed,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            val context = LocalContext.current
            val density = LocalDensity.current
            val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
            var orderPlacedAnimating by remember { mutableStateOf(false) }
            var skippedOrderAnim by remember { mutableStateOf(false) }

            val btnScale = remember { Animatable(1f) }
            val tickProgress = remember { Animatable(0f) }
            val chipFlight = remember { Animatable(0f) }

            DisposableEffect(Unit) {
                onDispose { HapticsHelper.cancel(context) }
            }

            LaunchedEffect(orderPlacedAnimating, skippedOrderAnim) {
                if (!orderPlacedAnimating) return@LaunchedEffect
                if (reducedMotion || skippedOrderAnim) {
                    delay(if (reducedMotion) 150 else 0)
                    onOrderExecuted()
                    return@LaunchedEffect
                }
                // 0ms: Confirm button presses to 0.96 over 80ms + 20ms tap
                HapticsHelper.vibrateOneShot(context, 20)
                btnScale.animateTo(0.96f, tween(80, easing = FastOutLinearInEasing))

                // 80ms: Green tick draws inside a circle over 300ms
                tickProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))

                // 450ms: Small order chip flies in a curve to the Orders tab over 450ms
                delay(70)
                chipFlight.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                onOrderExecuted()
            }

            if (!orderPlacedAnimating) {
                Button(
                    onClick = {
                        val err = if (editingOrder != null) {
                            gameViewModel.updatePendingOrder(editingOrder.id, units, effectiveExitWeeks, autoExitEnabled && !isOption)
                        } else {
                            gameViewModel.queueOrder(instrument, selectedType, units, effectiveExitWeeks, advisorEmployeeId, autoExitEnabled && !isOption)
                        }
                        if (err != null) {
                            errorText = err
                        } else {
                            orderPlacedAnimating = true
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .graphicsLayer {
                            scaleX = btnScale.value
                            scaleY = btnScale.value
                        }
                ) {
                    Text(
                        text = "Review order",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            HapticsHelper.cancel(context)
                            skippedOrderAnim = true
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BrandGreen.copy(alpha = 0.16f))
                                .border(1.5.dp, BrandGreen, CircleShape)
                        ) {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                val path = Path().apply {
                                    moveTo(size.width * 0.2f, size.height * 0.52f)
                                    lineTo(size.width * 0.42f, size.height * 0.74f)
                                    lineTo(size.width * 0.82f, size.height * 0.28f)
                                }
                                val pm = PathMeasure()
                                pm.setPath(path, false)
                                val seg = Path()
                                pm.getSegment(0f, pm.length * tickProgress.value, seg, true)
                                drawPath(
                                    path = seg,
                                    color = BrandGreen,
                                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        Text(
                            text = "Order queued",
                            color = BrandGreen,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Flying order chip curving toward Orders tab
                    if (chipFlight.value > 0f) {
                        val t = chipFlight.value
                        val dx = with(density) { (-95).dp.toPx() } * t
                        val dy = with(density) { (-65).dp.toPx() } * (t * (1f - t) * 4f) +
                            with(density) { 120.dp.toPx() } * t
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = dx
                                    translationY = dy
                                    scaleX = 1f - 0.35f * t
                                    scaleY = 1f - 0.35f * t
                                    alpha = (1f - t * 0.8f).coerceIn(0f, 1f)
                                }
                                .clip(RoundedCornerShape(50))
                                .background(BrandGreen)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = instrument.ticker,
                                color = PureBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
