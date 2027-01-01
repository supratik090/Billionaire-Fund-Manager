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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun RcaModalSheet(
    state: RcaModalState,
    managerWarningsCount: Int,
    onAssignWarning: (targetEmployeeId: String?) -> Unit
) {
    val defaultTargetId: String? = state.researchEmployee?.id ?: state.riskEmployee?.id
    var selectedTargetId by remember(state) { mutableStateOf(defaultTargetId) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            color = Color(0xFF111317),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .border(1.dp, ErrorRed.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ErrorRed.copy(alpha = 0.16f))
                        .border(1.dp, ErrorRed.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "ROOT CAUSE ANALYSIS · -%.1f%% FUND LOSS", state.fundLossPct),
                        color = ErrorRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (state.isShort) "${state.instrumentName} (Short)" else state.instrumentName,
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0C0F))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RcaDetailRow("Units closed", String.format(Locale.US, "%,d", state.units))
                    RcaDetailRow("Entry / Exit", String.format(Locale.US, "$%,.2f → $%,.2f", state.entryPriceUsd, state.exitPriceUsd))
                    RcaDetailRow(
                        "Realized loss",
                        "-${GameViewModel.formatCurrency(state.realizedLossUsd)}",
                        valueColor = ErrorRed
                    )
                    HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                    RcaDetailRow(
                        "Research lead",
                        state.researchEmployee?.name ?: "None assigned"
                    )
                    RcaDetailRow(
                        "Risk lead",
                        state.riskEmployee?.name ?: "None assigned"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Assign formal warning",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose who bears accountability for this loss (>3 warnings for staff triggers year-end dismissal; manager warnings reduce year-end bonus).",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RcaCandidateRow(
                        title = "You (Fund Manager)",
                        subtitle = "Impacts year-end manager bonus only",
                        warnings = managerWarningsCount,
                        selected = selectedTargetId == null,
                        onClick = { selectedTargetId = null }
                    )
                    state.activeCandidates.forEach { emp ->
                        RcaCandidateRow(
                            title = emp.name,
                            subtitle = "${emp.team.label} · Skill ${emp.skill}",
                            warnings = emp.warningsCount,
                            selected = selectedTargetId == emp.id,
                            onClick = { selectedTargetId = emp.id }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onAssignWarning(selectedTargetId) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Issue Warning & Continue",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RcaDetailRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RcaCandidateRow(
    title: String,
    subtitle: String,
    warnings: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val warnColor = when {
        warnings > 3 -> ErrorRed
        warnings >= 1 -> AmberWarning
        else -> TextSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFF151A22) else Color(0xFF0D1014))
            .border(
                1.dp,
                if (selected) BrandGreen.copy(alpha = 0.7f) else Color(0xFF1E232A),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = BrandGreen,
                unselectedColor = TextSecondary
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = TextSecondary, fontSize = 11.sp)
        }
        Text(
            text = "$warnings warn",
            color = warnColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
