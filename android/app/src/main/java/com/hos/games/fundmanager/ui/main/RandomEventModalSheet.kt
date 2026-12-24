package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomEventModalSheet(
    state: RandomEventModalState,
    onAccept: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tmpl = state.template

    val accentColor = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
        RandomEventKind.GOOD_NEWS_CASH -> BrandGreen
        RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> ErrorRed
        RandomEventKind.TECH_FAILURE, RandomEventKind.FUNDING_CALL -> AmberWarning
    }
    val iconGlyph = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> "⏸"
        RandomEventKind.GOOD_NEWS_CASH -> "+"
        RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> "!"
        RandomEventKind.TECH_FAILURE -> "▲"
        RandomEventKind.FUNDING_CALL -> "$"
    }
    val iconTextColor = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> AmberWarning
        else -> PureBlack
    }

    ModalBottomSheet(
        onDismissRequest = onAccept,
        sheetState = sheetState,
        containerColor = Color(0xFF0D1014),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                ) {
                    Text(
                        text = iconGlyph,
                        color = iconTextColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = tmpl.categoryLabel,
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = tmpl.title,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tmpl.description,
                color = TextSecondary,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            when (tmpl.kind) {
                RandomEventKind.TRADING_FREEZE -> {
                    EventDetailRow("Blocked", "Buy, sell, short, cover")
                    EventDivider()
                    EventDetailRow("Lasts", tmpl.durationLabel)
                }
                RandomEventKind.TECH_FAILURE -> {
                    EventDetailRow("Blocked", "All trading")
                    EventDivider()
                    EventDetailRow("Pending orders", "Held until systems return")
                    EventDivider()
                    EventDetailRow("Lasts", tmpl.durationLabel)
                }
                RandomEventKind.GOOD_NEWS_CASH -> {
                    EventDetailRow("Cash added", "+${GameViewModel.formatMillions(tmpl.cashDeltaUsd)}")
                    EventDivider()
                    EventDetailRow("Cash before", GameViewModel.formatMillions(state.cashBeforeUsd))
                    EventDivider()
                    EventDetailRow("Cash now", GameViewModel.formatMillions(state.cashAfterUsd))
                }
                RandomEventKind.REGULATOR_FINE,
                RandomEventKind.CYBER_ATTACK,
                RandomEventKind.FUNDING_CALL -> {
                    val firstLabel = when (tmpl.kind) {
                        RandomEventKind.REGULATOR_FINE -> "Fine"
                        RandomEventKind.CYBER_ATTACK -> "Demand"
                        else -> "Amount to pay"
                    }
                    val shortfall = (tmpl.requiredCashUsd - state.cashAfterUsd).coerceAtLeast(0.0)
                    EventDetailRow(firstLabel, GameViewModel.formatMillions(tmpl.requiredCashUsd))
                    EventDivider()
                    EventDetailRow("Due in", tmpl.durationLabel)
                    EventDivider()
                    EventDetailRow("Cash now", GameViewModel.formatMillions(state.cashAfterUsd))
                    EventDivider()
                    if (shortfall > 0.0) {
                        EventDetailRow(
                            label = "Shortfall",
                            value = GameViewModel.formatMillions(shortfall),
                            valueColor = ErrorRed
                        )
                    } else {
                        EventDetailRow("Status", "Covered, keep it aside")
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onAccept,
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
                    text = "Accept",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EventDetailRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 14.sp)
        Text(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EventDivider() {
    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
}
