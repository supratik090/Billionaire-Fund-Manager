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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.data.local.ObjectiveEntity
import com.hos.games.fundmanager.ui.components.PrimaryGreenButton
import com.hos.games.fundmanager.ui.offers.formatFundSize
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstBoardMeetingScreen(
    offer: JobOfferEntity,
    objectives: List<ObjectiveEntity>,
    startMonthYearLabel: String = "Jan 2020",
    onDeployCapital: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    var vibrationEnabled by remember { mutableStateOf(HapticsHelper.isVibrationPrefOn(context)) }
    var skipped by remember(offer.id) { mutableStateOf(reducedMotion) }
    var stage by remember(offer.id) { mutableIntStateOf(if (reducedMotion) 10 else 0) }
    var visibleObjectivesCount by remember(offer.id) {
        mutableIntStateOf(if (reducedMotion) objectives.size else 0)
    }
    var showFooter by remember(offer.id) { mutableStateOf(reducedMotion) }
    val scrollState = rememberScrollState()

    val barProgress = remember(offer.id) { Animatable(if (reducedMotion) 1f else 0f) }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(offer.id, skipped) {
        if (skipped) {
            stage = 10
            visibleObjectivesCount = objectives.size
            showFooter = true
            barProgress.snapTo(1f)
            return@LaunchedEffect
        }

        delay(350)
        stage = 1
        HapticsHelper.vibrateOneShot(context, 30)

        delay(750)
        stage = 2
        HapticsHelper.vibrateOneShot(context, 40)

        delay(700)
        stage = 3
        for (i in 1..objectives.size) {
            visibleObjectivesCount = i
            delay(260)
        }

        delay(450)
        stage = 4

        delay(600)
        stage = 5
        barProgress.animateTo(1f, tween(800, easing = FastOutSlowInEasing))

        delay(350)
        stage = 6
        showFooter = true
        HapticsHelper.vibrateWaveform(context, longArrayOf(0, 40, 80, 40))
    }

    LaunchedEffect(stage, visibleObjectivesCount) {
        if (!skipped && stage >= 3) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val cardBg = Color(0xFF0D1014)
    val cardBorder = Color(0xFF1F242B)
    val assetClasses = listOf(
        "Shares", "Bonds", "Commodities", "Crypto",
        "FX", "Property", "Business", "Startups"
    )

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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Header row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "First board meeting",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, DarkDivider, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = startMonthYearLabel,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (vibrationEnabled) Color(0xFF1A221D) else Color(0xFF171A20))
                            .border(
                                1.dp,
                                if (vibrationEnabled) BrandGreen.copy(alpha = 0.5f) else Color(0xFF282D36),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                val next = !vibrationEnabled
                                vibrationEnabled = next
                                HapticsHelper.setVibrationPref(context, next)
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = "Toggle vibration",
                            tint = if (vibrationEnabled) BrandGreen else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stage 1: Board Chair Welcome Card
            StagedRevealCard(visible = stage >= 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BrandGreen)
                        ) {
                            Text(
                                text = offer.chairInitials,
                                color = GreenOnPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = offer.chairName,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Board chair • $startMonthYearLabel",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = offer.firstMeetingWelcome,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stage 2: Capital to deploy + Target a year
            StagedRevealCard(visible = stage >= 2) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(text = "Capital to deploy", color = TextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatFundSize(offer.fundSizeUsd),
                            color = BrandGreen,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(text = "Target a year", color = TextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${offer.targetAnnualReturnPct.toInt()}%",
                            color = TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stage 3: Your 5 board objectives (revealed one by one)
            StagedRevealCard(visible = stage >= 3) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Your ${objectives.size} board objectives",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Due at next quarterly review",
                        color = AmberWarning,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    objectives.forEachIndexed { idx, obj ->
                        StagedRevealCard(
                            visible = idx < visibleObjectivesCount
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, TextSecondary, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = obj.title,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                                if (idx < objectives.lastIndex) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stage 4: Where you can invest
            StagedRevealCard(visible = stage >= 4) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Where you can invest",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        assetClasses.forEach { label ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, Color(0xFF2B313B), RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "7 markets, all in USD",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stage 5: Risk limits
            StagedRevealCard(visible = stage >= 5) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Risk limits",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    BoardLimitBar("Fall in 6 months", offer.maxFall6mPct, 30.0, barProgress.value)
                    Spacer(modifier = Modifier.height(12.dp))
                    BoardLimitBar("Single holding", offer.maxSingleHoldingPct, 35.0, barProgress.value)
                    Spacer(modifier = Modifier.height(12.dp))
                    BoardLimitBar("Crypto", offer.maxCryptoPct, 25.0, barProgress.value)
                    Spacer(modifier = Modifier.height(12.dp))
                    BoardLimitBar("Startups", offer.maxStartupsPct, 25.0, barProgress.value)
                    Spacer(modifier = Modifier.height(12.dp))
                    BoardLimitBar("Minimum safe assets", offer.minSafeAssetsPct, 35.0, barProgress.value)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stage 6: Footer & Deploy capital button
            StagedRevealCard(visible = showFooter) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tap anywhere to skip • Quarterly reviews every 3 months",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryGreenButton(
                        text = "Deploy capital",
                        isLoading = false,
                        onClick = onDeployCapital
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (!showFooter) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Tap anywhere to skip",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BoardLimitBar(
    label: String,
    pct: Double,
    scaleMax: Double,
    progress: Float
) {
    val fraction = ((pct / scaleMax).toFloat().coerceIn(0f, 1f)) * progress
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
                .background(Color(0xFF1F242B))
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(BrandGreen)
                )
            }
        }
    }
}
