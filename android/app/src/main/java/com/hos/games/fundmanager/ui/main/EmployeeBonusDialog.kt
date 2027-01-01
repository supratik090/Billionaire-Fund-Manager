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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlin.math.roundToLong

@Composable
fun EmployeeBonusDialog(
    state: EmployeeBonusModalState,
    onAllocate: (Map<String, Double>, Map<String, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeEmployees = remember(state.employees) {
        state.employees.filter { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
    }
    var allocations by remember(state) {
        mutableStateOf<Map<String, Double>>(
            if (activeEmployees.isEmpty()) emptyMap()
            else {
                val perPerson = (state.totalPoolUsd / activeEmployees.size).roundToLong().toDouble()
                activeEmployees.associate { it.id to perPerson }
            }
        )
    }
    var hikesPct by remember(state) {
        mutableStateOf<Map<String, Int>>(
            activeEmployees.associate { it.id to 5 }
        )
    }

    val allocatedTotal = allocations.values.sum()
    val remaining = state.totalPoolUsd - allocatedTotal
    val isOverBudget = remaining < -1.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF111317))
                .border(1.dp, Color(0xFF232830), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "${state.completedYear} Employee Bonus Pool",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Board approved 1% of ${state.completedYear} fund growth (${GameViewModel.formatCurrency(state.fundGrowthUsd)}).",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF1E232A), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total pool",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = GameViewModel.formatCurrency(state.totalPoolUsd),
                        color = BrandGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Remaining",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = GameViewModel.formatCurrency(remaining),
                        color = if (isOverBudget) ErrorRed else TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1B2028))
                        .border(1.dp, Color(0xFF2D333D), RoundedCornerShape(50))
                        .clickable {
                            if (activeEmployees.isNotEmpty()) {
                                val totalSkill = activeEmployees.sumOf { it.skill }.coerceAtLeast(1)
                                allocations = activeEmployees.associate { emp ->
                                    val share = (state.totalPoolUsd * emp.skill / totalSkill).roundToLong().toDouble()
                                    emp.id to share
                                }
                                hikesPct = activeEmployees.associate { emp ->
                                    val autoHike = when {
                                        emp.skill >= 85 -> 10
                                        emp.skill >= 70 -> 7
                                        else -> 5
                                    }
                                    emp.id to autoHike
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Auto allocate",
                        color = BrandGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeEmployees.isEmpty()) {
                    Text(
                        text = "No active employees eligible for bonus.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    activeEmployees.forEach { emp ->
                        val amount = allocations[emp.id] ?: 0.0
                        val maxForSlider = state.totalPoolUsd.coerceAtLeast(1.0).toFloat()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0D1014))
                                .border(1.dp, Color(0xFF1E232A), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SkillRingBadge(skill = emp.skill, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = emp.name,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val monthsWorked = (emp.weeksWorked / 4).coerceAtLeast(0)
                                    val monthsLabel = when (monthsWorked) {
                                        0 -> "<1 mo"
                                        1 -> "1 mo"
                                        else -> "$monthsWorked mos"
                                    }
                                    Text(
                                        text = "${emp.team.label} team · $monthsLabel",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "${emp.advisedTradesCount} ${if (emp.advisedTradesCount == 1) "trade" else "trades"} · ${emp.itFailuresCount} failed · ${emp.warningsCount} warn",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = GameViewModel.formatCurrency(amount),
                                    color = BrandGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = amount.toFloat().coerceIn(0f, maxForSlider),
                                onValueChange = { newVal ->
                                    allocations = allocations.toMutableMap().apply {
                                        put(emp.id, newVal.toDouble().roundToLong().toDouble())
                                    }
                                },
                                valueRange = 0f..maxForSlider,
                                colors = SliderDefaults.colors(
                                    thumbColor = BrandGreen,
                                    activeTrackColor = BrandGreen,
                                    inactiveTrackColor = Color(0xFF262B34)
                                )
                            )
                            val hikePct = hikesPct[emp.id] ?: 5
                            val newSalaryUsd = ((emp.annualSalaryUsd * (1.0 + hikePct / 100.0)) / 1000.0).roundToLong() * 1000.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Next-year hike",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "+$hikePct% (${GameViewModel.formatCurrency(newSalaryUsd)}/yr)",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = hikePct.toFloat().coerceIn(0f, 15f),
                                onValueChange = { newVal ->
                                    hikesPct = hikesPct.toMutableMap().apply {
                                        put(emp.id, newVal.toInt().coerceIn(0, 15))
                                    }
                                },
                                valueRange = 0f..15f,
                                steps = 14,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF4C8DFF),
                                    activeTrackColor = Color(0xFF4C8DFF),
                                    inactiveTrackColor = Color(0xFF262B34)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = "Skip", color = TextSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isOverBudget,
                    onClick = { onAllocate(allocations, hikesPct) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary,
                        disabledContainerColor = Color(0xFF242830),
                        disabledContentColor = TextSecondary
                    )
                ) {
                    Text(text = "Confirm bonuses", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
