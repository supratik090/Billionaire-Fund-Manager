package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun BoardLayoffModalSheet(
    state: BoardLayoffModalState,
    onConfirmLayoffs: (List<String>) -> Unit
) {
    val activeEmployees = remember(state.employees) {
        state.employees.filter { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
    }
    val required = state.requiredCount.coerceAtMost(activeEmployees.size)
    var selectedIds by remember(state) { mutableStateOf<Set<String>>(emptySet()) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF111317))
                .border(1.dp, ErrorRed.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Board Layoff Mandate",
                color = ErrorRed,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.reason,
                color = TextPrimary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Select $required ${if (required == 1) "employee" else "employees"} to terminate (${selectedIds.size}/$required selected).",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeEmployees.forEach { emp ->
                    val isSelected = emp.id in selectedIds
                    val severanceUsd = emp.annualSalaryUsd * 0.25
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ErrorRed.copy(alpha = 0.14f) else Color(0xFF0D1014))
                            .border(
                                1.dp,
                                if (isSelected) ErrorRed else Color(0xFF1E232A),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedIds = if (isSelected) {
                                    selectedIds - emp.id
                                } else if (selectedIds.size < required) {
                                    selectedIds + emp.id
                                } else {
                                    selectedIds
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = emp.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val tradeMetric = "${emp.advisedTradesCount} ${if (emp.advisedTradesCount == 1) "trade" else "trades"} • ${emp.itFailuresCount} failed"
                            Text(
                                text = "${emp.team.label} • Skill ${emp.skill} • $tradeMetric",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Severance: ${GameViewModel.formatCurrency(severanceUsd)} · 3w notice",
                                color = if (isSelected) ErrorRed else TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = if (isSelected) "Selected" else "Select",
                            color = if (isSelected) ErrorRed else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                enabled = selectedIds.size == required,
                onClick = { onConfirmLayoffs(selectedIds.toList()) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF242830),
                    disabledContentColor = TextSecondary
                )
            ) {
                Text(
                    text = "Confirm Layoff (${selectedIds.size}/$required)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
