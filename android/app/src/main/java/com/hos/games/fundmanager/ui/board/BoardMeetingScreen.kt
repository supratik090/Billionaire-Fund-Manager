package com.hos.games.fundmanager.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.main.BoardMeetingState
import com.hos.games.fundmanager.ui.main.BoardVerdict
import com.hos.games.fundmanager.ui.main.ShareCardGenerator
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun BoardMeetingScreen(
    state: BoardMeetingState,
    playerName: String = "",
    onContinue: () -> Unit,
    onExitToJobOffers: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var vibrationEnabled by remember { mutableStateOf(HapticsHelper.isVibrationPrefOn(context)) }
    var skipped by remember(state) { mutableStateOf(reducedMotion) }
    var stage by remember(state) { mutableIntStateOf(if (reducedMotion) 10 else 0) }
    var visibleObjectivesCount by remember(state) {
        mutableIntStateOf(if (reducedMotion) state.nextObjectives.size else 0)
    }
    var showFooter by remember(state) { mutableStateOf(reducedMotion) }

    val targetFraction = (state.boardConfidence / 100f).coerceIn(0f, 1f)
    val scoreScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.4f) }
    val barFraction = remember(state) { Animatable(if (reducedMotion) targetFraction else 0f) }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (skipped) {
            stage = 10
            visibleObjectivesCount = state.nextObjectives.size
            showFooter = true
            scoreScale.snapTo(1f)
            barFraction.snapTo(targetFraction)
            return@LaunchedEffect
        }

        delay(350)
        stage = 1
        HapticsHelper.vibrateOneShot(context, 30)

        delay(850)
        stage = 2
        when (state.verdict) {
            BoardVerdict.HAPPY -> HapticsHelper.vibrateWaveform(context, longArrayOf(0, 40, 80, 40))
            BoardVerdict.NEUTRAL -> HapticsHelper.vibrateOneShot(context, 40)
            BoardVerdict.WARNING -> HapticsHelper.vibrateWaveform(context, longArrayOf(0, 150, 100, 150))
            BoardVerdict.FIRED -> HapticsHelper.vibrateOneShot(context, 500)
        }
        launch {
            scoreScale.animateTo(1.15f, tween(380, easing = FastOutSlowInEasing))
            scoreScale.animateTo(1.0f, tween(280, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            barFraction.animateTo(targetFraction, tween(900, easing = FastOutSlowInEasing))
        }

        if (state.verdict == BoardVerdict.FIRED) {
            delay(1300)
            stage = 4
            showFooter = true
        } else {
            delay(1250)
            stage = 3
            for (i in 1..state.nextObjectives.size) {
                visibleObjectivesCount = i
                delay(280)
            }
            delay(300)
            stage = 4
            showFooter = true
        }
    }

    val accentColor = when (state.verdict) {
        BoardVerdict.HAPPY -> BrandGreen
        BoardVerdict.NEUTRAL -> Color(0xFF4C8DFF)
        BoardVerdict.WARNING -> AmberWarning
        BoardVerdict.FIRED -> ErrorRed
    }
    val badgeLabel = when (state.verdict) {
        BoardVerdict.HAPPY -> "Happy"
        BoardVerdict.NEUTRAL -> "Neutral"
        BoardVerdict.WARNING -> if (state.isEmergency) "Emergency" else "Warning"
        BoardVerdict.FIRED -> "Fired"
    }
    val badgeTextColor = when (state.verdict) {
        BoardVerdict.HAPPY, BoardVerdict.WARNING, BoardVerdict.FIRED -> PureBlack
        BoardVerdict.NEUTRAL -> Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .then(
                if (!showFooter) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        HapticsHelper.cancel(context)
                        skipped = true
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top bar: "Board meeting" + vibration toggle + date pill
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Board meeting",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (vibrationEnabled) Color(0xFF0E1B12) else Color(0xFF171A20))
                                .border(
                                    1.dp,
                                    if (vibrationEnabled) BrandGreen.copy(alpha = 0.6f) else Color(0xFF2D333B),
                                    RoundedCornerShape(50)
                                )
                                .clickable {
                                    vibrationEnabled = !vibrationEnabled
                                    HapticsHelper.setVibrationPref(context, vibrationEnabled)
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Vibration,
                                contentDescription = "Toggle vibration",
                                tint = if (vibrationEnabled) BrandGreen else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Color(0xFF2D333B), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = state.dateLabel,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Chair Card
                StagedRevealCard(visible = stage >= 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0D10))
                            .border(1.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                            .padding(18.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = state.chairName,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Board chair",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accentColor)
                                    .padding(horizontal = 14.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = badgeTextColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = state.message,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                        if (state.penaltyNotes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            state.penaltyNotes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    color = if (state.verdict == BoardVerdict.HAPPY) BrandGreen else accentColor,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Board confidence Card
                StagedRevealCard(visible = stage >= 2) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "Board confidence",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold, fontSize = 48.sp)) {
                                    append("${state.boardConfidence}")
                                }
                                withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Medium, fontSize = 24.sp)) {
                                    append("/100")
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                scaleX = scoreScale.value
                                scaleY = scoreScale.value
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val delta = state.confidenceDeltaSinceLastMeeting
                        val deltaLine = when {
                            delta > 0 -> "▲ $delta points since ${state.lastMeetingMonthLabel}"
                            delta < 0 -> "▼ ${abs(delta)} points since ${state.lastMeetingMonthLabel}"
                            else -> "No change since ${state.lastMeetingMonthLabel}"
                        }
                        Text(
                            text = deltaLine,
                            color = TextPrimary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF232830))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barFraction.value.coerceIn(0f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(accentColor)
                            )
                        }
                    }
                }

                // Next 3 months Card (hidden when Fired)
                if (state.verdict != BoardVerdict.FIRED && state.nextObjectives.isNotEmpty()) {
                    StagedRevealCard(visible = stage >= 3) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0D1014))
                                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                                .padding(18.dp)
                        ) {
                            Text(
                                text = if (state.isEmergency) "Active objectives" else "Next 3 months",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.nextDueDateLabel.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Due ${state.nextDueDateLabel}",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                            if (state.nextQuarterSoftTargetLabel.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${state.nextQuarterSoftTargetLabel} · -4 confidence if missed",
                                    color = AmberWarning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (state.profitWithdrawalMandateLabel.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = state.profitWithdrawalMandateLabel,
                                    color = ErrorRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            state.nextObjectives.forEachIndexed { idx, item ->
                                StagedRevealCard(visible = idx < visibleObjectivesCount) {
                                    Column {
                                        if (idx > 0) {
                                            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                color = TextPrimary,
                                                fontSize = 15.sp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp)
                                            )
                                            if (item.isNew) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(BrandGreen)
                                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "New",
                                                        color = GreenOnPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .border(1.dp, Color(0xFF3A414A), RoundedCornerShape(50))
                                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "Retained",
                                                        color = TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Footer sign-off + CTA
            if (!showFooter) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "Tap anywhere to skip",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            } else {
                StagedRevealCard(visible = true) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text(
                            text = if (state.verdict == BoardVerdict.FIRED) "We wish you well." else "Best of luck.",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.chairName,
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = if (state.verdict == BoardVerdict.FIRED) onExitToJobOffers else onContinue,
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
                                text = if (state.verdict == BoardVerdict.FIRED) "Exit" else "Continue",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val (badge, verdictHeadline, accentHex) = when (state.verdict) {
                                    BoardVerdict.HAPPY -> Triple("Board Review Passed", "Aced the Quarterly Board Review", 0xFF00D676.toInt())
                                    BoardVerdict.FIRED -> Triple("Terminated", "Dismissed by the Board", 0xFFFF5C5C.toInt())
                                    else -> Triple("Board Review", "Survived the Board Review", 0xFFFFB020.toInt())
                                }
                                val deltaStr = if (state.confidenceDeltaSinceLastMeeting >= 0) {
                                    "+${state.confidenceDeltaSinceLastMeeting}"
                                } else {
                                    "${state.confidenceDeltaSinceLastMeeting}"
                                }
                                ShareCardGenerator.shareResultCard(
                                    context = context,
                                    playerName = playerName,
                                    badge = badge,
                                    headline = verdictHeadline,
                                    heroValue = "${state.boardConfidence} / 100",
                                    stats = listOf(
                                        "Review date" to state.dateLabel,
                                        "Confidence change" to "$deltaStr pts",
                                        "Board chair" to state.chairName
                                    ),
                                    accentHex = accentHex,
                                    shareText = "$verdictHeadline! Board confidence: ${state.boardConfidence}/100 (${state.dateLabel})."
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFF2B313B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = "Share result",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
