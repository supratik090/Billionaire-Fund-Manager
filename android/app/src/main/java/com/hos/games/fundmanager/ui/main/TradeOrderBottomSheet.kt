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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeOrderBottomSheet(
    instrument: MarketInstrument,
    tradeType: TradeType,
    gameViewModel: GameViewModel,
    editingOrder: PendingOrder? = null,
    suggestedUnits: Long? = null,
    onDismiss: () -> Unit,
    onOrderExecuted: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isProperty = instrument.assetClass == AssetClassType.PROPERTY
    var selectedType by remember(tradeType, editingOrder, isProperty) {
        val initial = editingOrder?.type ?: tradeType
        mutableStateOf(if (isProperty && initial == TradeType.SHORT) TradeType.BUY else initial)
    }
    val heldUnits = gameViewModel.holdingFor(instrument.id)?.units ?: 0L
    val currentPrice = gameViewModel.currentPriceFor(instrument.id)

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
    var errorText by remember { mutableStateOf<String?>(null) }

    val units = if (isProperty) 1L else (quantityText.toLongOrNull() ?: 0L)
    val estimatedTotal = units * currentPrice
    val (preCheckPassed, preCheckMessage) = gameViewModel.preTradeCheck(instrument, selectedType, units)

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

            // Buy / Sell / Short selector (no Short for outright Property)
            if (editingOrder == null) {
                val options = if (isProperty) {
                    listOf(
                        TradeType.BUY to "Buy outright",
                        TradeType.SELL to "Sell outright"
                    )
                } else {
                    listOf(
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
                Text(
                    text = "Quantity (units)",
                    color = TextSecondary,
                    fontSize = 14.sp
                )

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
                            text = "0",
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
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preCheckMessage,
                    color = if (preCheckPassed) BrandGreen else AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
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

            Button(
                onClick = {
                    val err = if (editingOrder != null) {
                        gameViewModel.updatePendingOrder(editingOrder.id, units)
                    } else {
                        gameViewModel.queueOrder(instrument, selectedType, units)
                    }
                    if (err != null) {
                        errorText = err
                    } else {
                        onOrderExecuted()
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
            ) {
                Text(
                    text = "Review order",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
