package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun TeamTabScreen(
    gameViewModel: GameViewModel,
    initialDepartment: TeamDepartment = TeamDepartment.RISK
) {
    var selectedDept by remember(initialDepartment) { mutableStateOf(initialDepartment) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var confirmFireEmployee by remember { mutableStateOf<HiredEmployee?>(null) }

    val notifications = gameViewModel.teamNotifications
    val members = gameViewModel.teamMembersFor(selectedDept)
    val deptLevel = gameViewModel.teamLevelFor(selectedDept)
    val combinedSkill = gameViewModel.teamCombinedSkill(selectedDept)
    val applicants = gameViewModel.teamApplicants.filter { it.team == selectedDept }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Header + Expense YTD
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Team",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            val mgrWarn = gameViewModel.managerWarningsCount
            val mgrWarnColor = when {
                mgrWarn > 5 -> ErrorRed
                mgrWarn >= 3 -> AmberWarning
                else -> TextSecondary
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Manager",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${GameViewModel.formatCurrency(gameViewModel.currentManagerSalaryAnnualUsd().toDouble())}/yr · $mgrWarn warn",
                        color = mgrWarnColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Expense YTD",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = GameViewModel.formatCurrency(gameViewModel.teamExpenseYtdUsd),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        // Notifications Card
        if (notifications.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Notifications (${notifications.size})",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))
                notifications.forEachIndexed { idx, notif ->
                    Text(
                        text = notif.message,
                        color = AmberWarning,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    if (notif.isPoachOffer && notif.employeeId != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(BrandGreen)
                                    .clickable {
                                        actionError = gameViewModel.retainEmployeeWithRaise(notif.employeeId)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Retain (+${notif.raisePct}%)",
                                    color = GreenOnPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF23272F))
                                    .clickable {
                                        gameViewModel.acceptEmployeeResignation(notif.employeeId)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Accept notice",
                                    color = ErrorRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (idx < notifications.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Department Selector (Risk / Research / IT)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TeamDepartment.entries.forEach { dept ->
                val sel = selectedDept == dept
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) BrandGreen else Color(0xFF171A20))
                        .clickable { selectedDept = dept }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = dept.label,
                        color = if (sel) GreenOnPrimary else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        // Team Level & Stars Summary Card
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "${selectedDept.label} team",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val activeCount = members.count { it.joiningWeeksRemaining == null }
                val joiningCount = members.count { it.joiningWeeksRemaining != null }
                Text(
                    text = buildString {
                        append("$activeCount of 2 active • Skill $combinedSkill")
                        if (joiningCount > 0) append(" • $joiningCount joining")
                    },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            TeamRatingStars(level = deptLevel)
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (actionError != null) {
            Text(
                text = actionError ?: "",
                color = ErrorRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        // Hired Members
        if (members.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "No ${selectedDept.label} members hired. Hire from Applicants below.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                members.forEach { emp ->
                    val isWarningState = emp.noticeWeeksRemaining != null || emp.joiningWeeksRemaining != null
                    val cardBorder = if (isWarningState) AmberWarning.copy(alpha = 0.7f) else Color(0xFF1F242B)
                    val canFire = !isWarningState
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SkillRingBadge(skill = emp.skill, size = 48.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                                            append(emp.name)
                                        }
                                        withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Normal, fontSize = 13.sp)) {
                                            append("  ${emp.gender}")
                                        }
                                    },
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${emp.tier} · ${GameViewModel.formatCurrency(emp.annualSalaryUsd.toDouble())} a year",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val statusDotColor = if (isWarningState) AmberWarning else BrandGreen
                                val statusText = when {
                                    emp.joiningWeeksRemaining != null ->
                                        "● Joining in ${emp.joiningWeeksRemaining} ${if (emp.joiningWeeksRemaining == 1) "week" else "weeks"}"
                                    emp.noticeWeeksRemaining != null ->
                                        "● Leaving in ${emp.noticeWeeksRemaining} ${if (emp.noticeWeeksRemaining == 1) "week" else "weeks"}"
                                    else -> "● Active"
                                }
                                Text(
                                    text = statusText,
                                    color = statusDotColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (canFire) Color(0xFF171215) else Color(0xFF1A1D24))
                                    .border(
                                        1.dp,
                                        if (canFire) ErrorRed.copy(alpha = 0.38f) else Color(0xFF282D36),
                                        RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = canFire) {
                                        confirmFireEmployee = emp
                                    }
                                    .padding(horizontal = 20.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = when {
                                        emp.joiningWeeksRemaining != null -> "Joining"
                                        emp.noticeWeeksRemaining != null -> "Notice"
                                        else -> "Fire"
                                    },
                                    color = if (canFire) ErrorRed else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                                        append("${emp.advisedTradesCount}")
                                    }
                                    withStyle(SpanStyle(color = TextSecondary)) {
                                        append(if (emp.advisedTradesCount == 1) " trade" else " trades")
                                    }
                                },
                                fontSize = 13.sp
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = if (emp.itFailuresCount > 0) ErrorRed else TextPrimary, fontWeight = FontWeight.Bold)) {
                                        append("${emp.itFailuresCount}")
                                    }
                                    withStyle(SpanStyle(color = TextSecondary)) {
                                        append(" failed")
                                    }
                                },
                                fontSize = 13.sp
                            )
                            val warnColor = when {
                                emp.warningsCount > 3 -> ErrorRed
                                emp.warningsCount >= 1 -> AmberWarning
                                else -> TextPrimary
                            }
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = warnColor, fontWeight = FontWeight.Bold)) {
                                        append("${emp.warningsCount}")
                                    }
                                    withStyle(SpanStyle(color = TextSecondary)) {
                                        append(if (emp.warningsCount == 1) " warning" else " warnings")
                                    }
                                },
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Applicants Pool (filtered by selected team)
        Text(
            text = "${selectedDept.label} applicants (${applicants.size})",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (applicants.isEmpty()) {
            Text(
                text = "No applicants available right now. Advance a week for new candidates.",
                color = TextSecondary,
                fontSize = 13.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                applicants.forEach { app ->
                    val deptFull = gameViewModel.teamMembersFor(app.team).count { it.noticeWeeksRemaining == null } >= 2
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        SkillRingBadge(skill = app.skill, size = 46.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                                        append(app.name)
                                    }
                                    withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Normal, fontSize = 13.sp)) {
                                        append("  ${app.gender}")
                                    }
                                },
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${app.tier} · ${GameViewModel.formatCurrency(app.annualSalaryUsd.toDouble())} a year",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "● Available ${app.weeksRemaining} ${if (app.weeksRemaining == 1) "week" else "weeks"}",
                                color = BrandGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (deptFull) Color(0xFF23272F) else BrandGreen)
                                .clickable(enabled = !deptFull) {
                                    actionError = gameViewModel.hireApplicant(app.id)
                                }
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = if (deptFull) "Full" else "Hire",
                                color = if (deptFull) TextSecondary else GreenOnPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }

    val toFire = confirmFireEmployee
    if (toFire != null) {
        val severanceUsd = toFire.annualSalaryUsd * 0.25
        AlertDialog(
            onDismissRequest = { confirmFireEmployee = null },
            containerColor = Color(0xFF14171D),
            title = {
                Text(
                    text = "Fire ${toFire.name}?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Firing requires a 3-month severance package (${GameViewModel.formatCurrency(severanceUsd)}) paid immediately from the fund, and ${toFire.name} will remain on a 3-week notice period.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        actionError = gameViewModel.fireEmployee(toFire.id)
                        confirmFireEmployee = null
                    }
                ) {
                    Text(text = "Confirm fire", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFireEmployee = null }) {
                    Text(text = "Cancel", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
internal fun SkillRingBadge(
    skill: Int,
    size: Dp = 46.dp
) {
    val clamped = skill.coerceIn(0, 100)
    val ringColor = when {
        clamped >= 75 -> BrandGreen
        clamped >= 55 -> AmberWarning
        else -> ErrorRed
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 4.dp.toPx()
            drawArc(
                color = Color(0xFF282D36),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (clamped / 100f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$clamped",
            color = TextPrimary,
            fontSize = if (size >= 46.dp) 15.sp else 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
