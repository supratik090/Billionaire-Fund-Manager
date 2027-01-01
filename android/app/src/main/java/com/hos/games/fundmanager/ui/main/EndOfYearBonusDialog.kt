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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class YearBonusConfetti(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val rotSpeed: Float
)

@Composable
fun EndOfYearBonusDialog(
    state: YearEndBonusState,
    playerName: String = "",
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var skipped by remember(state) { mutableStateOf(false) }

    val hasBonus = state.bonusEarnedUsd >= 1.0
    val cardAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val logoScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.5f) }
    val bonusScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.6f) }
    val bonusCountProgress = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val confettiProgress = remember(state) { Animatable(if (reducedMotion || !hasBonus) 1f else 0f) }
    val detailsAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }

    val confettiPieces = remember(state) {
        val colors = listOf(BrandGreen, Color(0xFFF2C94C), Color(0xFFFFD166), Color(0xFF4ADE80), Color.White)
        val rng = Random(state.completedYear * 7919)
        List(70) {
            YearBonusConfetti(
                angleRad = (rng.nextFloat() * Math.PI * 2.0).toFloat(),
                speed = 0.35f + rng.nextFloat() * 0.75f,
                sizeDp = 5f + rng.nextFloat() * 5f,
                color = colors[rng.nextInt(colors.size)],
                rotSpeed = (rng.nextFloat() - 0.5f) * 360f
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (reducedMotion || skipped) {
            cardAlpha.snapTo(1f)
            logoScale.snapTo(1f)
            bonusScale.snapTo(1f)
            bonusCountProgress.snapTo(1f)
            confettiProgress.snapTo(1f)
            detailsAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        cardAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        logoScale.animateTo(
            1f,
            keyframes {
                durationMillis = 450
                0.5f at 0
                1.12f at 290
                1f at 450
            }
        )
        if (hasBonus) {
            HapticsHelper.vibrateWaveform(context, longArrayOf(0, 40, 70, 50, 70, 90))
            launch { confettiProgress.animateTo(1f, tween(1600, easing = LinearEasing)) }
        } else {
            HapticsHelper.vibrateOneShot(context, 35)
        }
        launch {
            bonusScale.animateTo(
                1f,
                keyframes {
                    durationMillis = 380
                    0.6f at 0
                    1.1f at 240
                    1f at 380
                }
            )
        }
        bonusCountProgress.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        delay(100)
        detailsAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }

    Dialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack.copy(alpha = 0.92f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    HapticsHelper.cancel(context)
                    skipped = true
                }
                .padding(horizontal = 20.dp)
        ) {
            if (hasBonus && !reducedMotion && confettiProgress.value < 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = confettiProgress.value
                    val cx = size.width / 2f
                    val cy = size.height * 0.38f
                    val maxR = size.minDimension * 0.58f
                    val alpha = (1f - (p - 0.72f).coerceAtLeast(0f) / 0.28f).coerceIn(0f, 1f)
                    confettiPieces.forEach { piece ->
                        val dist = maxR * piece.speed * p
                        val x = cx + cos(piece.angleRad) * dist
                        val y = cy + sin(piece.angleRad) * dist + 140f * p * p
                        val sz = piece.sizeDp.dp.toPx()
                        rotate(degrees = piece.rotSpeed * p, pivot = Offset(x, y)) {
                            drawRect(
                                color = piece.color.copy(alpha = alpha),
                                topLeft = Offset(x - sz / 2f, y - sz / 2f),
                                size = Size(sz, sz * 0.6f)
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = cardAlpha.value }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0D1014))
                    .border(
                        width = 1.dp,
                        color = if (hasBonus) BrandGreen.copy(alpha = 0.65f) else Color(0xFF282D36),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bull_logo),
                    contentDescription = "Billionaire Fund logo",
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${state.completedYear} Year-End Review",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hasBonus) "Congratulations! Bonus Declared" else "Year ${state.completedYear} Complete",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.officeName,
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Personal finance bonus",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val displayedBonus = state.bonusEarnedUsd * bonusCountProgress.value
                Text(
                    text = String.format(Locale.US, "+$%,.0f", displayedBonus),
                    color = if (hasBonus) BrandGreen else TextSecondary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.graphicsLayer {
                        scaleX = bonusScale.value
                        scaleY = bonusScale.value
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = detailsAlpha.value }
                ) {
                    val retColor = if (state.actualReturnPct >= state.targetReturnPct) BrandGreen else ErrorRed
                    YearBonusRow(
                        label = "${state.completedYear} fund return",
                        value = String.format(Locale.US, "%+.1f%% (target %.0f%%)", state.actualReturnPct, state.targetReturnPct),
                        valueColor = retColor
                    )
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    YearBonusRow(
                        label = "Excess above target",
                        value = GameViewModel.formatMillions(state.excessProfitUsd),
                        valueColor = if (state.excessProfitUsd > 0.0) BrandGreen else TextSecondary
                    )
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    YearBonusRow(
                        label = "Bonus rate",
                        value = String.format(Locale.US, "%.1f%% of excess", state.bonusRatePct)
                    )
                    if (state.managerWarnings > 0) {
                        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                        val warnCol = when {
                            state.bonusMultiplierPct == 0 -> ErrorRed
                            state.bonusMultiplierPct < 100 -> Color(0xFFFFB020)
                            else -> TextPrimary
                        }
                        YearBonusRow(
                            label = "Warnings (${state.managerWarnings})",
                            value = "${state.bonusMultiplierPct}% bonus payout",
                            valueColor = warnCol
                        )
                    }
                    if (state.newManagerSalaryUsd > state.previousManagerSalaryUsd && state.newManagerSalaryUsd > 0L) {
                        HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                        YearBonusRow(
                            label = "Base salary raised",
                            value = "${GameViewModel.formatCurrency(state.newManagerSalaryUsd.toDouble())}/yr (200% team floor)",
                            valueColor = BrandGreen
                        )
                    }
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    YearBonusRow(
                        label = "Total career earnings",
                        value = String.format(Locale.US, "$%,.0f", state.totalCareerEarningsUsd),
                        valueColor = BrandGreen
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onContinue,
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
                        text = "Continue",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val accentHex = if (state.actualReturnPct >= state.targetReturnPct) 0xFF00D676.toInt() else 0xFFFFB020.toInt()
                        val msg = String.format(
                            Locale.US,
                            "Closed %d at %s with %+.1f%% return (%s AUM) and +$%,.0f year-end bonus!",
                            state.completedYear,
                            state.officeName,
                            state.actualReturnPct,
                            GameViewModel.formatMillions(state.endFundValueUsd),
                            state.bonusEarnedUsd
                        )
                        ShareCardGenerator.shareResultCard(
                            context = context,
                            playerName = playerName,
                            badge = "${state.completedYear} Year-End Review",
                            headline = state.officeName,
                            heroValue = String.format(Locale.US, "%+.1f%% Return", state.actualReturnPct),
                            stats = listOf(
                                "Closing AUM" to GameViewModel.formatMillions(state.endFundValueUsd),
                                "Target" to String.format(Locale.US, "%.0f%%", state.targetReturnPct),
                                "Year-end bonus" to String.format(Locale.US, "+$%,.0f", state.bonusEarnedUsd),
                                "Career earnings" to String.format(Locale.US, "$%,.0f", state.totalCareerEarningsUsd)
                            ),
                            accentHex = accentHex,
                            shareText = msg
                        )
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFF2B313B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Share year-end result",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun YearBonusRow(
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
        Text(text = label, color = TextSecondary, fontSize = 13.sp)
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
