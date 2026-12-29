package com.hos.games.fundmanager.ui.offers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.ui.board.HapticsHelper
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.components.PrimaryGreenButton
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun JobOfferDetailScreen(
    offer: JobOfferEntity,
    playerStars: Int,
    onBack: () -> Unit,
    onAcceptOffer: (JobOfferEntity) -> Unit
) {
    val isUnlocked = playerStars >= offer.unlockStarsRequired
    val riskColor = difficultyColorFor(offer.difficulty)
    val riskSegments = difficultySegmentsFor(offer.difficulty)

    val yearOneExampleBonusUsd = (offer.fundSizeUsd * 0.04 * (offer.bonusRatePct / 100.0)).toLong()
    val bonusExampleText = if (yearOneExampleBonusUsd >= 1_000_000L) {
        "$${String.format("%.1f", yearOneExampleBonusUsd / 1_000_000.0)}M"
    } else {
        "$${yearOneExampleBonusUsd / 1_000L}K"
    }

    var showHiredSequence by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        GreenTextLink(text = "Back to offers", onClick = onBack)

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = offer.officeName,
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = offer.inviteNote,
            color = TextSecondary,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 2x2 Summary Grid
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MetricCard(
                label = "Investment",
                value = formatFundSize(offer.fundSizeUsd),
                valueColor = BrandGreen,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Target a year",
                value = "${offer.targetAnnualReturnPct.toInt()}%",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MetricCard(
                label = "Term",
                value = "${offer.termYears} yrs",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Salary a year",
                value = formatSalaryShort(offer.salaryAnnualUsd),
                valueColor = BrandGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Risk Appetite Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101318))
                .border(1.dp, DarkDivider, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "Difficulty: ${difficultyLabelFor(offer.difficulty)}",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            RiskSegmentBar(activeSegments = riskSegments, activeColor = riskColor, maxSegments = 3)

            Spacer(modifier = Modifier.height(16.dp))
            LimitProgressRow(
                label = "Largest 6-month fall",
                pct = offer.maxFall6mPct,
                barFraction = (offer.maxFall6mPct / 30.0).toFloat().coerceIn(0f, 1f),
                barColor = riskColor
            )
            Spacer(modifier = Modifier.height(14.dp))
            LimitProgressRow(
                label = "Crypto limit",
                pct = offer.maxCryptoPct,
                barFraction = (offer.maxCryptoPct / 20.0).toFloat().coerceIn(0f, 1f),
                barColor = AmberWarning
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bonus Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101318))
                .border(1.dp, DarkDivider, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "Bonus: ${offer.bonusRatePct.toInt()}% of profit above target",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = buildAnnotatedString {
                    append("Beat ${offer.targetAnnualReturnPct.toInt()}% by 4 points in year one and earn ")
                    withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.SemiBold)) {
                        append(bonusExampleText)
                    }
                    append(".")
                },
                color = TextSecondary,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Board review every 3 months. Unfinished orders can end your contract.",
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(24.dp))

        if (isUnlocked) {
            PrimaryGreenButton(
                text = "Accept offer",
                isLoading = false,
                onClick = { showHiredSequence = true }
            )
        } else {
            Button(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = Color(0xFF1D222B),
                    disabledContentColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "Locked: needs ${offer.unlockStarsRequired} stars",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showHiredSequence) {
        HiredCelebrationOverlay(
            offer = offer,
            onContinueToBoardMeeting = { onAcceptOffer(offer) }
        )
    }
    }
}

@Composable
private fun HiredCelebrationOverlay(
    offer: JobOfferEntity,
    onContinueToBoardMeeting: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var skipped by remember { mutableStateOf(false) }
    var buttonEnabled by remember { mutableStateOf(false) }

    val bgAlpha = remember { Animatable(0f) }
    val cardScale = remember { Animatable(if (reducedMotion) 1f else 1.05f) }
    val signProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val stampAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val stampScale = remember { Animatable(if (reducedMotion) 1f else 1.6f) }
    val officeAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val officeOffsetY = remember { Animatable(if (reducedMotion) 0f else with(density) { 16.dp.toPx() }) }
    val fundProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val buttonAlpha = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(skipped) {
        if (reducedMotion) {
            bgAlpha.animateTo(1f, tween(150, easing = LinearEasing))
            buttonAlpha.animateTo(1f, tween(150, easing = LinearEasing))
            buttonEnabled = true
            return@LaunchedEffect
        }
        if (skipped) {
            bgAlpha.snapTo(1f)
            cardScale.snapTo(1f)
            signProgress.snapTo(1f)
            stampAlpha.snapTo(1f)
            stampScale.snapTo(1f)
            officeAlpha.snapTo(1f)
            officeOffsetY.snapTo(0f)
            fundProgress.snapTo(1f)
            buttonAlpha.snapTo(1f)
            buttonEnabled = true
            return@LaunchedEffect
        }

        launch { bgAlpha.animateTo(1f, tween(250, easing = LinearEasing)) }
        launch { cardScale.animateTo(1f, tween(250, easing = FastOutSlowInEasing)) }

        launch {
            delay(250)
            signProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }

        launch {
            delay(850)
            stampAlpha.snapTo(1f)
            HapticsHelper.vibrateOneShot(context, 40)
            stampScale.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        }

        launch {
            delay(1100)
            launch { officeAlpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
            launch { officeOffsetY.animateTo(0f, tween(500, easing = FastOutSlowInEasing)) }
            launch { fundProgress.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        }

        delay(1600)
        buttonAlpha.animateTo(1f, tween(200, easing = LinearEasing))
        buttonEnabled = true
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = bgAlpha.value }
            .background(PureBlack.copy(alpha = 0.96f))
            .then(
                if (!buttonEnabled) {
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
            .padding(horizontal = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                }
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, BrandGreen.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 26.dp)
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = stampAlpha.value
                        scaleX = stampScale.value
                        scaleY = stampScale.value
                        rotationZ = -6f
                    }
                    .border(2.dp, BrandGreen, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "HIRED",
                    color = BrandGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = officeAlpha.value
                    translationY = officeOffsetY.value
                }
            ) {
                Text(
                    text = offer.officeName,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${offer.city}, ${offer.country}",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Capital under management",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val displayedFund = (offer.fundSizeUsd * fundProgress.value).toLong()
                Text(
                    text = formatFundSize(displayedFund),
                    color = BrandGreen,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Employment agreement signed",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                val fullPath = Path().apply {
                    moveTo(size.width * 0.1f, size.height * 0.72f)
                    cubicTo(
                        size.width * 0.25f, size.height * 0.1f,
                        size.width * 0.38f, size.height * 0.9f,
                        size.width * 0.52f, size.height * 0.45f
                    )
                    cubicTo(
                        size.width * 0.65f, size.height * 0.1f,
                        size.width * 0.78f, size.height * 0.85f,
                        size.width * 0.9f, size.height * 0.4f
                    )
                }
                val pm = PathMeasure()
                pm.setPath(fullPath, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * signProgress.value, seg, true)
                drawPath(
                    path = seg,
                    color = BrandGreen,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(modifier = Modifier.graphicsLayer { alpha = buttonAlpha.value }) {
                PrimaryGreenButton(
                    text = "Board meeting",
                    isLoading = false,
                    onClick = { if (buttonEnabled) onContinueToBoardMeeting() }
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF101318))
            .border(1.dp, DarkDivider, RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LimitProgressRow(
    label: String,
    pct: Double,
    barFraction: Float,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, color = TextSecondary, fontSize = 14.sp)
            Text(
                text = "${pct.toInt()}%",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF232933))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}
