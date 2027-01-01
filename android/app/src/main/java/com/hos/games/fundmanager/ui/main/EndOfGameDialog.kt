package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hos.games.fundmanager.R
import com.hos.games.fundmanager.ui.board.HapticsHelper
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val ChairmanGold = Color(0xFFE5C158)

@Composable
fun EndOfGameDialog(
    state: GameEndState,
    playerName: String = "",
    onReturnToJobOffers: () -> Unit,
    onViewFinalPortfolio: () -> Unit,
    onExtendTenYears: (() -> Unit)? = null
) {
    if (!state.isFired) {
        ChairmanEndOfGameDialog(
            state = state,
            playerName = playerName,
            onNavigateToJobOffers = onReturnToJobOffers,
            onExtendTenYears = onExtendTenYears
        )
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var skipped by remember(state) { mutableStateOf(false) }
    var controlsEnabled by remember(state) { mutableStateOf(false) }

    val backdropAlpha = remember(state) { Animatable(0f) }
    val stampAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val stampScale = remember(state) { Animatable(if (reducedMotion) 1f else 2f) }
    val shakeX = remember(state) { Animatable(0f) }
    val cardAlpha = remember(state) { Animatable(if (reducedMotion) 0f else 0f) }
    val cardSlideY = remember(state) { Animatable(if (reducedMotion) 0f else with(density) { 28.dp.toPx() }) }
    val footerAlpha = remember(state) { Animatable(if (reducedMotion) 0f else 0f) }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (reducedMotion) {
            launch { backdropAlpha.animateTo(0.85f, tween(150, easing = LinearEasing)) }
            launch { cardAlpha.animateTo(1f, tween(150, easing = LinearEasing)) }
            launch { footerAlpha.animateTo(1f, tween(150, easing = LinearEasing)) }
            delay(150)
            controlsEnabled = true
            return@LaunchedEffect
        }

        if (skipped) {
            backdropAlpha.snapTo(0.85f)
            stampAlpha.snapTo(1f)
            stampScale.snapTo(1f)
            shakeX.snapTo(0f)
            cardAlpha.snapTo(1f)
            cardSlideY.snapTo(0f)
            footerAlpha.snapTo(1f)
            controlsEnabled = true
            return@LaunchedEffect
        }

        // 0ms: Screen dims and turns grey over 600ms
        launch { backdropAlpha.animateTo(0.85f, tween(600, easing = LinearEasing)) }

        // 500ms: Red "Terminated" stamp scales 2 -> 1 rotated -12 deg over 180ms + 500ms buzz
        launch {
            delay(500)
            stampAlpha.snapTo(1f)
            HapticsHelper.vibrateOneShot(context, 500)
            stampScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }

        // 680ms: Screen shakes once over 360ms
        launch {
            delay(680)
            val px = with(density) { 1.dp.toPx() }
            shakeX.animateTo(
                0f,
                keyframes {
                    durationMillis = 360
                    0f at 0
                    (-10f * px) at 72
                    (8f * px) at 144
                    (-6f * px) at 216
                    (4f * px) at 288
                    0f at 360
                }
            )
        }

        // 1100ms: Card slides up with months lasted over 400ms
        launch {
            delay(1100)
            launch { cardAlpha.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
            launch { cardSlideY.animateTo(0f, tween(400, easing = FastOutSlowInEasing)) }
        }

        // 1500ms: Earnings and buttons fade in over 500ms
        delay(1500)
        footerAlpha.animateTo(1f, tween(500, easing = LinearEasing))
        controlsEnabled = true
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF14161A).copy(alpha = backdropAlpha.value))
                .then(
                    if (!controlsEnabled) {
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
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer { translationX = shakeX.value }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF121417))
                    .border(1.dp, ErrorRed.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 22.dp, vertical = 26.dp)
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = stampAlpha.value
                            scaleX = stampScale.value
                            scaleY = stampScale.value
                            rotationZ = -12f
                        }
                        .border(2.5.dp, ErrorRed, RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "TERMINATED",
                        color = ErrorRed,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = cardAlpha.value
                        translationY = cardSlideY.value
                    }
                ) {
                    Text(
                        text = "You're fired",
                        color = TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.reason,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    EndSummaryRow(label = "You lasted", value = "${state.monthsServed} months")
                    EndSummaryRow(label = "Period", value = state.periodLabel)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { alpha = footerAlpha.value }
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Total personal earnings",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "$%,.0f", state.totalPersonalEarningsUsd),
                        color = BrandGreen,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)

                    EndSummaryRow(
                        label = "Salary earned",
                        value = String.format(Locale.US, "$%,.0f", state.salaryEarnedUsd)
                    )
                    EndSummaryRow(
                        label = "Bonus earned",
                        value = String.format(Locale.US, "$%,.0f", state.bonusEarnedUsd)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onReturnToJobOffers,
                        enabled = controlsEnabled,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandGreen,
                            contentColor = GreenOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Exit and move to job openings",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onViewFinalPortfolio,
                        enabled = controlsEnabled,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "View final portfolio",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val msg = String.format(
                                Locale.US,
                                "Terminated after %d months (%s)! Total career earnings: $%,.0f.",
                                state.monthsServed,
                                state.periodLabel,
                                state.totalCareerEarningsUsd
                            )
                            ShareCardGenerator.shareResultCard(
                                context = context,
                                playerName = playerName,
                                badge = "Contract Terminated",
                                headline = "Board Ended Tenure",
                                heroValue = String.format(Locale.US, "$%,.0f", state.totalCareerEarningsUsd),
                                stats = listOf(
                                    "Tenure" to "${state.monthsServed} months",
                                    "Period" to state.periodLabel,
                                    "Career stars" to "${state.stars}★"
                                ),
                                accentHex = 0xFFFF5C5C.toInt(),
                                shareText = msg
                            )
                        },
                        enabled = controlsEnabled,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Share career result",
                            color = BrandGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChairmanEndOfGameDialog(
    state: GameEndState,
    playerName: String = "",
    onNavigateToJobOffers: () -> Unit,
    onExtendTenYears: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var showCareerTab by remember { mutableStateOf(false) }
    var skipped by remember(state) { mutableStateOf(false) }
    var buttonEnabled by remember(state) { mutableStateOf(false) }

    val screenAlpha = remember(state) { Animatable(0f) }
    val bullAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val bullScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.75f) }
    val titleScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.6f) }
    val titleAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val confettiProgress = remember(state) { Animatable(0f) }
    val earningsProgress = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val buttonAlpha = remember(state) { Animatable(if (reducedMotion) 0f else 0f) }

    val confettiParticles = remember(state) {
        val rng = Random(2026)
        List(80) {
            Triple(
                rng.nextFloat() * 360f,         // angle deg
                0.35f + rng.nextFloat() * 0.65f, // speed factor
                4f + rng.nextFloat() * 5f        // size dp
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (reducedMotion) {
            screenAlpha.animateTo(1f, tween(150, easing = LinearEasing))
            buttonAlpha.animateTo(1f, tween(150, easing = LinearEasing))
            buttonEnabled = true
            return@LaunchedEffect
        }
        if (skipped) {
            screenAlpha.snapTo(1f)
            bullAlpha.snapTo(1f)
            bullScale.snapTo(1f)
            titleScale.snapTo(1f)
            titleAlpha.snapTo(1f)
            confettiProgress.snapTo(1f)
            earningsProgress.snapTo(1f)
            buttonAlpha.snapTo(1f)
            buttonEnabled = true
            return@LaunchedEffect
        }

        // 0ms: Screen fades to black over 400ms
        launch { screenAlpha.animateTo(1f, tween(400, easing = LinearEasing)) }

        // 400ms: Bull draws/fills gold over 700ms
        launch {
            delay(400)
            launch { bullAlpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
            launch { bullScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        }

        // 1100ms: "Chairman" scales 0.6 -> 1.1 -> 1 over 400ms + haptic pattern
        launch {
            delay(1100)
            titleAlpha.snapTo(1f)
            HapticsHelper.vibrateWaveform(context, longArrayOf(0, 40, 80, 40, 80, 120))
            titleScale.animateTo(
                1f,
                keyframes {
                    durationMillis = 400
                    0.6f at 0 using FastOutSlowInEasing
                    1.1f at 240 using FastOutSlowInEasing
                    1.0f at 400
                }
            )
        }

        // 1200ms: Burst of 80 gold confetti pieces over 1800ms
        launch {
            delay(1200)
            confettiProgress.animateTo(1f, tween(1800, easing = FastOutSlowInEasing))
        }

        // 1800ms: Total earnings count up over 800ms
        launch {
            delay(1800)
            earningsProgress.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        }

        // 2600ms: Achievements button fades in over 300ms
        delay(2600)
        buttonAlpha.animateTo(1f, tween(300, easing = LinearEasing))
        buttonEnabled = true
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = screenAlpha.value }
                .background(Color.Black.copy(alpha = 0.92f))
                .then(
                    if (!buttonEnabled && !showCareerTab) {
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
            if (!showCareerTab && !reducedMotion && confettiProgress.value > 0f && confettiProgress.value < 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.35f
                    val p = confettiProgress.value
                    val fade = (1f - p).coerceIn(0f, 1f)
                    confettiParticles.forEach { (deg, speed, sz) ->
                        val rad = Math.toRadians(deg.toDouble())
                        val dist = p * size.minDimension * 0.75f * speed
                        val x = cx + (cos(rad) * dist).toFloat()
                        val y = cy + (sin(rad) * dist).toFloat() + (p * p * 180f)
                        drawRect(
                            color = ChairmanGold.copy(alpha = fade),
                            topLeft = Offset(x, y),
                            size = Size(sz.dp.toPx(), (sz * 0.6f).dp.toPx())
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111417))
                    .border(1.dp, ChairmanGold.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 28.dp)
            ) {
                if (!showCareerTab) {
                    Image(
                        painter = painterResource(id = R.drawable.bull_logo),
                        contentDescription = "Chairman",
                        colorFilter = ColorFilter.tint(ChairmanGold),
                        modifier = Modifier
                            .size(66.dp)
                            .graphicsLayer {
                                alpha = bullAlpha.value
                                scaleX = bullScale.value
                                scaleY = bullScale.value
                            }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "December 2026",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            alpha = titleAlpha.value
                            scaleX = titleScale.value
                            scaleY = titleScale.value
                        }
                    ) {
                        Text(
                            text = "Congratulations,",
                            color = TextPrimary,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Chairman!",
                            color = ChairmanGold,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "You have now been promoted to Chairman of the fund.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    val displayedEarnings = state.totalPersonalEarningsUsd * earningsProgress.value
                    Text(
                        text = "Total personal earnings",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
                    )
                    Text(
                        text = String.format(Locale.US, "$%,.0f", displayedEarnings),
                        color = BrandGreen,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Column(modifier = Modifier.graphicsLayer { alpha = buttonAlpha.value }) {
                        if (state.canExtendTenYears && onExtendTenYears != null) {
                            Button(
                                onClick = onExtendTenYears,
                                enabled = buttonEnabled,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandGreen,
                                    contentColor = GreenOnPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Extend 10 Years (2027–2037)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        Button(
                            onClick = { showCareerTab = true },
                            enabled = buttonEnabled,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandGreen,
                                contentColor = GreenOnPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "View achievements and earnings",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                val msg = String.format(
                                    Locale.US,
                                    "Promoted to Chairman! %d months · %d★ · Career earnings: $%,.0f.",
                                    state.totalTimeServedMonths,
                                    state.stars,
                                    state.totalCareerEarningsUsd
                                )
                                ShareCardGenerator.shareResultCard(
                                    context = context,
                                    playerName = playerName,
                                    badge = "Promoted to Chairman",
                                    headline = "Family Office Career Complete",
                                    heroValue = String.format(Locale.US, "$%,.0f", state.totalCareerEarningsUsd),
                                    stats = listOf(
                                        "Time served" to "${state.totalTimeServedMonths} months",
                                        "Stars earned" to "${state.stars}★",
                                        "Jobs completed" to "${state.jobsCompletedCount}"
                                    ),
                                    accentHex = 0xFFE5C158.toInt(),
                                    shareText = msg
                                )
                            },
                            enabled = buttonEnabled,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(
                                text = "Share Chairman milestone",
                                color = ChairmanGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        TextButton(
                            onClick = onNavigateToJobOffers,
                            enabled = buttonEnabled,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (state.canExtendTenYears) "Retire as Chairman" else "Play again",
                                color = TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
            } else {
                Text(
                    text = "Your career",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Total personal earnings",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.US, "$%,.0f", state.totalCareerEarningsUsd),
                    color = BrandGreen,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)

                EndSummaryRow(
                    label = "Salary",
                    value = String.format(Locale.US, "$%,.0f", state.salaryEarnedUsd)
                )
                EndSummaryRow(
                    label = "Bonuses",
                    value = String.format(Locale.US, "$%,.0f", state.bonusEarnedUsd)
                )
                EndSummaryRow(
                    label = "Time served",
                    value = "${state.totalTimeServedMonths} months"
                )
                EndSummaryRow(
                    label = "Jobs completed",
                    value = "${state.jobsCompletedCount}"
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Text(text = "Star rating", color = TextSecondary, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        val starCount = state.stars.coerceIn(1, 5)
                        repeat(starCount) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)

                Spacer(modifier = Modifier.height(16.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Achievements",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🏆 Completed ${state.jobsCompletedCount} family office ${if (state.jobsCompletedCount == 1) "contract" else "contracts"}",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                    if (state.neverFired) {
                        Text(
                            text = "🛡️ Never fired by a board",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "👔 Promoted to Chairman",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedButton(
                    onClick = { showCareerTab = false },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Back",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onNavigateToJobOffers) {
                    Text(
                        text = "Play again",
                        color = TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun EndSummaryRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            Text(text = label, color = TextSecondary, fontSize = 14.sp)
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
    }
}
