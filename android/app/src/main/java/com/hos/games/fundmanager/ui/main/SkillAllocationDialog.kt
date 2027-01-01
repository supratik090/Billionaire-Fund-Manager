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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun SkillAllocationDialog(
    state: SkillAllocationModalState,
    onAllocate: (Map<String, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeEmployees = remember(state.employees) {
        state.employees.filter { it.noticeWeeksRemaining == null && it.joiningWeeksRemaining == null }
    }
    var allocations by remember(state) {
        mutableStateOf<Map<String, Int>>(
            activeEmployees.associate { it.id to 0 }
        )
    }

    val usedPoints = allocations.values.sum()
    val remaining = (state.totalSkillPoints - usedPoints).coerceAtLeast(0)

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
                text = "Team Skill Training",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The board approved ${state.totalSkillPoints} skill points after this meeting. Allocate them across your team.",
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
                    Text(text = "Available pool", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = "${state.totalSkillPoints} pts",
                        color = BrandGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Remaining", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = "$remaining pts",
                        color = if (remaining > 0) TextPrimary else BrandGreen,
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
                                val map = activeEmployees.associate { it.id to 0 }.toMutableMap()
                                var ptsLeft = state.totalSkillPoints
                                val sorted = activeEmployees.sortedByDescending { it.advisedTradesCount }
                                var safety = 0
                                while (ptsLeft > 0 && safety < 50) {
                                    var gaveAny = false
                                    for (emp in sorted) {
                                        if (ptsLeft <= 0) break
                                        val cur = map[emp.id] ?: 0
                                        if (applyTrainingPointsToSkill(emp.skillProgress, cur).toInt() < 100) {
                                            map[emp.id] = cur + 1
                                            ptsLeft -= 1
                                            gaveAny = true
                                        }
                                    }
                                    if (!gaveAny) break
                                    safety += 1
                                }
                                allocations = map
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
                        text = "No active employees available for training.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    activeEmployees.forEach { emp ->
                        val pts = allocations[emp.id] ?: 0
                        val projectedProgress = applyTrainingPointsToSkill(emp.skillProgress, pts)
                        val projectedSkill = projectedProgress.toInt().coerceIn(1, 100)
                        val gainedSkill = (projectedProgress - emp.skillProgress).coerceAtLeast(0.0)
                        val ptCost = trainingPointCostPerSkill(emp.skill)
                        val canAdd = remaining > 0 && projectedSkill < 100
                        val canSub = pts > 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0D1014))
                                .border(1.dp, Color(0xFF1E232A), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                SkillRingBadge(skill = projectedSkill, size = 42.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = emp.name,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val tradeMetric = "${emp.advisedTradesCount} ${if (emp.advisedTradesCount == 1) "trade" else "trades"} · ${emp.itFailuresCount} failed"
                                    Text(
                                        text = "${emp.team.label} · $tradeMetric",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    val rateText = if (pts > 0) {
                                        java.lang.String.format(java.util.Locale.US, "+%.2f skill (%d pt = +1)", gainedSkill, ptCost)
                                    } else {
                                        "$ptCost pt${if (ptCost > 1) "s" else ""} per +1 skill"
                                    }
                                    Text(
                                        text = rateText,
                                        color = if (pts > 0) BrandGreen else TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .alpha(if (canSub) 1f else 0.35f)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1D222B))
                                        .clickable(enabled = canSub) {
                                            allocations = allocations.toMutableMap().apply {
                                                put(emp.id, (pts - 1).coerceAtLeast(0))
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "−",
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "+$pts",
                                    color = if (pts > 0) BrandGreen else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .alpha(if (canAdd) 1f else 0.35f)
                                        .clip(CircleShape)
                                        .background(BrandGreen)
                                        .clickable(enabled = canAdd) {
                                            allocations = allocations.toMutableMap().apply {
                                                put(emp.id, pts + 1)
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "+",
                                        color = GreenOnPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                    onClick = { onAllocate(allocations) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    )
                ) {
                    Text(text = "Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
