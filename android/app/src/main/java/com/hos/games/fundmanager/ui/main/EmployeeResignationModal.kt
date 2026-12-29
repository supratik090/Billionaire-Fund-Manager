package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlin.math.round

@Composable
fun EmployeeResignationModal(
    state: EmployeeResignationModalState,
    onRetain: (String) -> Unit,
    onAcceptNotice: (String) -> Unit
) {
    val proposedSalary = round(state.currentSalaryUsd * (1.0 + state.raisePct / 100.0))

    AlertDialog(
        onDismissRequest = { onAcceptNotice(state.employeeId) },
        containerColor = Color(0xFF111317),
        titleContentColor = AmberWarning,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = "Employee Resignation Notice",
                color = AmberWarning,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${state.name} (${state.teamLabel} • Skill ${state.skill}) has received a competing offer from a rival fund.",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0C0F))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Current salary", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${GameViewModel.formatCurrency(state.currentSalaryUsd.toDouble())}/yr",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Retention ask (+${state.raisePct}%)", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${GameViewModel.formatCurrency(proposedSalary)}/yr",
                            color = BrandGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Notice period", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${state.noticeWeeks} weeks",
                            color = AmberWarning,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "If they leave, board confidence drops by -2 and any unfilled slot costs -1 confidence per week. You can hire a replacement right away.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onRetain(state.employeeId) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGreen,
                    contentColor = GreenOnPrimary
                )
            ) {
                Text(text = "Retain (+${state.raisePct}%)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { onAcceptNotice(state.employeeId) }) {
                Text(text = "Accept notice", color = ErrorRed, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
