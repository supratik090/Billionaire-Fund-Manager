package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.board.HapticsHelper
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RandomEventModalSheet(
    state: RandomEventModalState,
    requiredCashUsd: Double = state.template.requiredCashUsd,
    onAccept: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reducedMotion = remember { HapticsHelper.isReducedMotionEnabled(context) }
    val tmpl = state.template

    var skipped by remember(state) { mutableStateOf(false) }
    var acceptEnabled by remember(state) { mutableStateOf(false) }
    var isExiting by remember(state) { mutableStateOf(false) }
    var sheetHeightPx by remember { mutableStateOf(with(density) { 520.dp.toPx() }) }

    // Shared entrance animatables (transform + alpha only)
    val backdropAlpha = remember(state) { Animatable(0f) }
    val sheetOffsetFraction = remember(state) { Animatable(if (reducedMotion) 0f else 1f) }
    val sheetFadeAlpha = remember(state) { Animatable(if (reducedMotion) 0f else 1f) }
    val iconScale = remember(state) { Animatable(if (reducedMotion) 1f else 0.4f) }
    val iconAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val headerAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val headerOffsetPx = remember(state) { Animatable(if (reducedMotion) 0f else with(density) { 12.dp.toPx() }) }

    val rowCount = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE, RandomEventKind.CONFIDENCE_EVENT, RandomEventKind.GOOD_NEWS_UPGRADE, RandomEventKind.WAIVE_RISK_LIMIT, RandomEventKind.WAIVE_BOARD_OBJECTIVES, RandomEventKind.KEY_PERSON_DEPARTURE, RandomEventKind.MACRO_SHOCK, RandomEventKind.DIFFICULTY_SURGE -> 2
        RandomEventKind.TECH_FAILURE, RandomEventKind.RESEARCH_RISK_OUTAGE, RandomEventKind.GOOD_NEWS_CASH -> 3
        RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK, RandomEventKind.FUNDING_CALL -> 4
    }
    val rowAlphas = remember(state) { List(rowCount) { Animatable(if (reducedMotion) 1f else 0f) } }
    val rowOffsets = remember(state) {
        val startPx = with(density) { 12.dp.toPx() }
        List(rowCount) { Animatable(if (reducedMotion) 0f else startPx) }
    }
    val acceptAlpha = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val acceptScale = remember(state) { Animatable(1f) }

    // Per-event effect animatables
    val sheetShakeX = remember(state) { Animatable(0f) }
    val titleJitterX = remember(state) { Animatable(0f) }
    val stampScale = remember(state) { Animatable(if (tmpl.kind == RandomEventKind.REGULATOR_FINE && reducedMotion) 1f else 1.6f) }
    val stampAlpha = remember(state) { Animatable(if (tmpl.kind == RandomEventKind.REGULATOR_FINE && reducedMotion) 1f else 0f) }
    val redGlowAlpha = remember(state) { Animatable(0f) }
    val frostAlpha = remember(state) { Animatable(if (tmpl.kind == RandomEventKind.TRADING_FREEZE && reducedMotion) 0.25f else 0f) }
    val lockScale = remember(state) { Animatable(if (tmpl.kind == RandomEventKind.TRADING_FREEZE && reducedMotion) 1f else 0f) }
    val shortfallPulseScale = remember(state) { Animatable(1f) }
    val cashProgress = remember(state) { Animatable(if (reducedMotion) 1f else 0f) }
    val coinsProgress = remember(state) { Animatable(0f) }
    val coinsAlpha = remember(state) { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { HapticsHelper.cancel(context) }
    }

    LaunchedEffect(state, skipped) {
        if (reducedMotion) {
            launch { backdropAlpha.animateTo(0.75f, tween(150, easing = LinearEasing)) }
            launch { sheetFadeAlpha.animateTo(1f, tween(150, easing = LinearEasing)) }
            delay(150)
            acceptEnabled = true
            return@LaunchedEffect
        }

        if (skipped) {
            backdropAlpha.snapTo(0.75f)
            sheetOffsetFraction.snapTo(0f)
            sheetFadeAlpha.snapTo(1f)
            iconScale.snapTo(1f)
            iconAlpha.snapTo(1f)
            headerAlpha.snapTo(1f)
            headerOffsetPx.snapTo(0f)
            rowAlphas.forEach { it.snapTo(1f) }
            rowOffsets.forEach { it.snapTo(0f) }
            acceptAlpha.snapTo(1f)
            sheetShakeX.snapTo(0f)
            titleJitterX.snapTo(0f)
            redGlowAlpha.snapTo(0f)
            coinsAlpha.snapTo(0f)
            shortfallPulseScale.snapTo(1f)
            cashProgress.snapTo(1f)
            if (tmpl.kind == RandomEventKind.REGULATOR_FINE) {
                stampScale.snapTo(1f)
                stampAlpha.snapTo(1f)
            }
            if (tmpl.kind == RandomEventKind.TRADING_FREEZE) {
                frostAlpha.snapTo(0.25f)
                lockScale.snapTo(1f)
            }
            acceptEnabled = true
            return@LaunchedEffect
        }

        // 0ms: Backdrop 200ms linear, Sheet 350ms cubic-bezier(0.2, 0.8, 0.2, 1)
        launch { backdropAlpha.animateTo(0.75f, tween(200, easing = LinearEasing)) }
        launch {
            sheetOffsetFraction.animateTo(
                0f,
                tween(350, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))
            )
        }

        // 250ms: Icon circle scale 0.4 -> 1.15 -> 1 over 400ms
        launch {
            delay(250)
            iconAlpha.snapTo(1f)
            iconScale.animateTo(
                1f,
                keyframes {
                    durationMillis = 400
                    0.4f at 0 using FastOutSlowInEasing
                    1.15f at 240 using FastOutSlowInEasing
                    1.0f at 400
                }
            )
        }

        // 350ms: Tag and title opacity 0 -> 1, translateY 12 -> 0 over 250ms
        launch {
            delay(350)
            launch { headerAlpha.animateTo(1f, tween(250, easing = FastOutSlowInEasing)) }
            launch { headerOffsetPx.animateTo(0f, tween(250, easing = FastOutSlowInEasing)) }
        }

        // 500ms, then every 80ms: Detail rows 200ms each
        rowAlphas.indices.forEach { i ->
            launch {
                delay(500L + i * 80L)
                launch { rowAlphas[i].animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
                launch { rowOffsets[i].animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
            }
        }

        // 650ms: Event-specific effect
        launch {
            delay(650)
            when (tmpl.kind) {
                RandomEventKind.FUNDING_CALL -> {
                    cashProgress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
                    shortfallPulseScale.animateTo(
                        1f,
                        keyframes {
                            durationMillis = 260
                            1f at 0
                            1.08f at 120
                            1f at 260
                        }
                    )
                }
                RandomEventKind.GOOD_NEWS_CASH -> {
                    coinsAlpha.snapTo(1f)
                    launch { coinsProgress.animateTo(1f, tween(900, easing = LinearEasing)) }
                    launch { cashProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
                    delay(900)
                    coinsAlpha.animateTo(0f, tween(150))
                }
                RandomEventKind.REGULATOR_FINE -> {
                    stampAlpha.animateTo(1f, tween(60))
                    stampScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
                    HapticsHelper.vibrateOneShot(context, 100)
                    val px = with(density) { 1.dp.toPx() }
                    sheetShakeX.animateTo(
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
                RandomEventKind.CYBER_ATTACK -> {
                    launch {
                        redGlowAlpha.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 800
                                0f at 0
                                0.55f at 320
                                0f at 800
                            }
                        )
                    }
                    // Flicker twice (<= 3 flashes/s)
                    iconAlpha.animateTo(
                        1f,
                        keyframes {
                            durationMillis = 520
                            1f at 0
                            0.2f at 130
                            1f at 260
                            0.2f at 390
                            1f at 520
                        }
                    )
                    HapticsHelper.vibrateWaveform(context, longArrayOf(0, 120, 80, 120))
                    val px = with(density) { 1.dp.toPx() }
                    sheetShakeX.animateTo(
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
                RandomEventKind.TRADING_FREEZE -> {
                    launch { frostAlpha.animateTo(0.25f, tween(500, easing = FastOutSlowInEasing)) }
                    lockScale.animateTo(
                        1f,
                        keyframes {
                            durationMillis = 120
                            0.6f at 0
                            1.12f at 70
                            1f at 120
                        }
                    )
                }
                RandomEventKind.CONFIDENCE_EVENT -> {
                    if (tmpl.confidenceDelta < 0) {
                        HapticsHelper.vibrateOneShot(context, 100)
                        val px = with(density) { 1.dp.toPx() }
                        sheetShakeX.animateTo(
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
                    } else {
                        HapticsHelper.vibrateOneShot(context, 35)
                    }
                }
                RandomEventKind.GOOD_NEWS_UPGRADE, RandomEventKind.WAIVE_RISK_LIMIT, RandomEventKind.WAIVE_BOARD_OBJECTIVES -> {
                    HapticsHelper.vibrateOneShot(context, 35)
                }
                RandomEventKind.KEY_PERSON_DEPARTURE, RandomEventKind.MACRO_SHOCK, RandomEventKind.DIFFICULTY_SURGE -> {
                    HapticsHelper.vibrateOneShot(context, 100)
                    val px = with(density) { 1.dp.toPx() }
                    sheetShakeX.animateTo(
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
                RandomEventKind.TECH_FAILURE, RandomEventKind.RESEARCH_RISK_OUTAGE -> {
                    val px = with(density) { 1.dp.toPx() }
                    titleJitterX.animateTo(
                        0f,
                        keyframes {
                            durationMillis = 250
                            0f at 0
                            (3f * px) at 50
                            (-3f * px) at 100
                            (3f * px) at 150
                            (-3f * px) at 200
                            0f at 250
                        }
                    )
                }
            }
        }

        // 850ms: Accept button opacity 0 -> 1 over 200ms
        delay(850)
        acceptAlpha.animateTo(1f, tween(200, easing = LinearEasing))
        acceptEnabled = true
    }

    fun triggerExit() {
        if (!acceptEnabled || isExiting) return
        isExiting = true
        scope.launch {
            if (reducedMotion) {
                launch { sheetFadeAlpha.animateTo(0f, tween(150, easing = LinearEasing)) }
                launch { backdropAlpha.animateTo(0f, tween(150, easing = LinearEasing)) }
                delay(150)
                onAccept()
                return@launch
            }
            // 1. Button scales to 0.96 over 80ms
            acceptScale.animateTo(0.96f, tween(80, easing = FastOutLinearInEasing))
            // 2. Sheet moves to translateY 100% over 250ms ease-in
            // 3. Backdrop fades out over 200ms
            launch { sheetOffsetFraction.animateTo(1f, tween(250, easing = FastOutLinearInEasing)) }
            launch { backdropAlpha.animateTo(0f, tween(200, easing = LinearEasing)) }
            delay(250)
            onAccept()
        }
    }

    val accentColor = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
        RandomEventKind.GOOD_NEWS_CASH, RandomEventKind.GOOD_NEWS_UPGRADE, RandomEventKind.WAIVE_RISK_LIMIT, RandomEventKind.WAIVE_BOARD_OBJECTIVES -> BrandGreen
        RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK, RandomEventKind.KEY_PERSON_DEPARTURE, RandomEventKind.MACRO_SHOCK -> ErrorRed
        RandomEventKind.TECH_FAILURE, RandomEventKind.RESEARCH_RISK_OUTAGE, RandomEventKind.FUNDING_CALL, RandomEventKind.DIFFICULTY_SURGE -> AmberWarning
        RandomEventKind.CONFIDENCE_EVENT -> if (tmpl.confidenceDelta >= 0) BrandGreen else ErrorRed
    }
    val iconGlyph = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> "⏸"
        RandomEventKind.GOOD_NEWS_CASH -> "+"
        RandomEventKind.GOOD_NEWS_UPGRADE -> "↑"
        RandomEventKind.KEY_PERSON_DEPARTURE -> "↓"
        RandomEventKind.WAIVE_RISK_LIMIT, RandomEventKind.WAIVE_BOARD_OBJECTIVES -> "✓"
        RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> "!"
        RandomEventKind.TECH_FAILURE, RandomEventKind.RESEARCH_RISK_OUTAGE -> "▲"
        RandomEventKind.MACRO_SHOCK -> "⚡"
        RandomEventKind.DIFFICULTY_SURGE -> "▲"
        RandomEventKind.FUNDING_CALL -> "$"
        RandomEventKind.CONFIDENCE_EVENT -> if (tmpl.confidenceDelta >= 0) "★" else "!"
    }
    val iconTextColor = when (tmpl.kind) {
        RandomEventKind.TRADING_FREEZE -> AmberWarning
        else -> PureBlack
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!acceptEnabled) skipped = true
                }
        )

        // Bottom sheet
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .graphicsLayer {
                    translationY = sheetOffsetFraction.value * sheetHeightPx
                    translationX = sheetShakeX.value
                    alpha = sheetFadeAlpha.value
                }
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF0D1014))
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!acceptEnabled) skipped = true
                }
        ) {
            // Frost overlay (TRADING_FREEZE)
            if (tmpl.kind == RandomEventKind.TRADING_FREEZE) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = frostAlpha.value }
                        .background(Color(0xFFB8E1FF))
                )
            }

            // Red edge glow overlay (CYBER_ATTACK)
            if (tmpl.kind == RandomEventKind.CYBER_ATTACK) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = redGlowAlpha.value }
                        .border(
                            width = 6.dp,
                            color = ErrorRed,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                // Header row (Icon + Category + optional Fine stamp / Freeze lock)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = iconScale.value
                                    scaleY = iconScale.value
                                    alpha = iconAlpha.value
                                }
                                .clip(CircleShape)
                                .background(accentColor)
                        ) {
                            Text(
                                text = iconGlyph,
                                color = iconTextColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tmpl.categoryLabel,
                            color = accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer {
                                alpha = headerAlpha.value
                                translationY = headerOffsetPx.value
                            }
                        )
                    }

                    if (tmpl.kind == RandomEventKind.REGULATOR_FINE) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = stampScale.value
                                    scaleY = stampScale.value
                                    alpha = stampAlpha.value
                                    rotationZ = -8f
                                }
                                .border(2.dp, ErrorRed, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "FINED",
                                color = ErrorRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    } else if (tmpl.kind == RandomEventKind.TRADING_FREEZE) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = lockScale.value
                                    scaleY = lockScale.value
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1A2638))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LOCKED",
                                color = Color(0xFF8CC8FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title + description
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = headerAlpha.value
                        translationY = headerOffsetPx.value
                    }
                ) {
                    Text(
                        text = tmpl.title,
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.graphicsLayer {
                            translationX = titleJitterX.value
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val dynamicDesc = if (requiredCashUsd > 0.0 && tmpl.requiredCashUsd > 0.0) {
                        val formattedAmt = GameViewModel.formatMillions(requiredCashUsd)
                        tmpl.description.replace(Regex("\\$[0-9]+(?:\\.[0-9]+)?M"), formattedAmt)
                    } else {
                        tmpl.description
                    }
                    Text(
                        text = dynamicDesc,
                        color = TextSecondary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Detail rows + falling coins overlay for GOOD_NEWS_CASH
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        when (tmpl.kind) {
                            RandomEventKind.TRADING_FREEZE -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Blocked", "Buy, sell, short, cover")
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Lasts", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.TECH_FAILURE -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Blocked", "All trading")
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Pending orders", "Held until systems return")
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[2].value, rowOffsets[2].value) {
                                    EventDetailRow("Lasts", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.RESEARCH_RISK_OUTAGE -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Locked tabs", "Risk & Research")
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Impact", "Forecasts & risk alerts offline")
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[2].value, rowOffsets[2].value) {
                                    EventDetailRow("Lasts", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.CONFIDENCE_EVENT -> {
                                val deltaStr = if (tmpl.confidenceDelta >= 0) {
                                    "+${tmpl.confidenceDelta} points"
                                } else {
                                    "${tmpl.confidenceDelta} points"
                                }
                                val deltaColor = if (tmpl.confidenceDelta >= 0) BrandGreen else ErrorRed
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Board confidence", deltaStr, deltaColor)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Timing", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.GOOD_NEWS_UPGRADE -> {
                                val targetName = if (tmpl.upgradeTarget == "RISK") "Risk Team" else "Research Team"
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Free upgrade", "+1 level ($targetName)", BrandGreen)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Cost", "$0 (complimentary)", BrandGreen)
                                }
                            }
                            RandomEventKind.WAIVE_RISK_LIMIT -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Waiver", "1 risk objective waived", BrandGreen)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Lasts", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.WAIVE_BOARD_OBJECTIVES -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Waiver", "2 board objectives waived", BrandGreen)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Lasts", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.KEY_PERSON_DEPARTURE, RandomEventKind.MACRO_SHOCK, RandomEventKind.DIFFICULTY_SURGE -> {
                                val teamLabel = if (tmpl.upgradeTarget == "RISK") "Risk Team" else "Research Team"
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Team affected", "$teamLabel (downgraded)", ErrorRed)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("New hire cooldown", tmpl.durationLabel)
                                }
                            }
                            RandomEventKind.MACRO_SHOCK -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Regime", tmpl.title, ErrorRed)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Duration", tmpl.durationLabel, AmberWarning)
                                }
                            }
                            RandomEventKind.DIFFICULTY_SURGE -> {
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Market condition", "Stepped up +1 tier", AmberWarning)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Duration", tmpl.durationLabel, AmberWarning)
                                }
                            }
                            RandomEventKind.GOOD_NEWS_CASH -> {
                                val displayedCashNow = state.cashBeforeUsd +
                                    (state.cashAfterUsd - state.cashBeforeUsd) * cashProgress.value
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow("Cash added", "+${GameViewModel.formatMillions(tmpl.cashDeltaUsd)}", BrandGreen)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Cash before", GameViewModel.formatMillions(state.cashBeforeUsd))
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[2].value, rowOffsets[2].value) {
                                    EventDetailRow("Cash now", GameViewModel.formatMillions(displayedCashNow), BrandGreen)
                                }
                            }
                            RandomEventKind.REGULATOR_FINE,
                            RandomEventKind.CYBER_ATTACK,
                            RandomEventKind.FUNDING_CALL -> {
                                val firstLabel = when (tmpl.kind) {
                                    RandomEventKind.REGULATOR_FINE -> "Fine"
                                    RandomEventKind.CYBER_ATTACK -> "Demand"
                                    else -> "Amount to pay"
                                }
                                val shortfall = (requiredCashUsd - state.cashAfterUsd).coerceAtLeast(0.0)
                                val displayedCash = if (tmpl.kind == RandomEventKind.FUNDING_CALL) {
                                    val targetAfter = (state.cashAfterUsd - requiredCashUsd).coerceAtLeast(0.0)
                                    state.cashAfterUsd + (targetAfter - state.cashAfterUsd) * cashProgress.value
                                } else {
                                    state.cashAfterUsd
                                }
                                AnimatedEventRow(rowAlphas[0].value, rowOffsets[0].value) {
                                    EventDetailRow(firstLabel, GameViewModel.formatMillions(requiredCashUsd))
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[1].value, rowOffsets[1].value) {
                                    EventDetailRow("Due in", tmpl.durationLabel)
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[2].value, rowOffsets[2].value) {
                                    EventDetailRow("Cash now", GameViewModel.formatMillions(displayedCash))
                                }
                                EventDivider()
                                AnimatedEventRow(rowAlphas[3].value, rowOffsets[3].value) {
                                    if (shortfall > 0.0) {
                                        Box(
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = shortfallPulseScale.value
                                                scaleY = shortfallPulseScale.value
                                            }
                                        ) {
                                            EventDetailRow(
                                                label = "Shortfall",
                                                value = GameViewModel.formatMillions(shortfall),
                                                valueColor = ErrorRed
                                            )
                                        }
                                    } else {
                                        EventDetailRow("Status", "Covered, keep it aside", BrandGreen)
                                    }
                                }
                            }
                        }
                    }

                    // 12 falling coins for Money Added (transform + alpha only)
                    if (tmpl.kind == RandomEventKind.GOOD_NEWS_CASH && coinsAlpha.value > 0.01f) {
                        val dropHeightPx = with(density) { 120.dp.toPx() }
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = coinsAlpha.value }
                        ) {
                            for (i in 0 until 12) {
                                val stagger = (i * 0.05f)
                                val localP = ((coinsProgress.value - stagger) / 0.45f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .graphicsLayer {
                                            translationY = localP * dropHeightPx
                                            alpha = if (localP in 0.02f..0.95f) 1f else 0f
                                        }
                                        .clip(CircleShape)
                                        .background(BrandGreen)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = { triggerExit() },
                    enabled = acceptEnabled && !isExiting,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary,
                        disabledContainerColor = BrandGreen.copy(alpha = 0.4f),
                        disabledContentColor = GreenOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .graphicsLayer {
                            alpha = acceptAlpha.value
                            scaleX = acceptScale.value
                            scaleY = acceptScale.value
                        }
                ) {
                    Text(
                        text = "Accept",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedEventRow(
    alphaVal: Float,
    offsetY: Float,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = alphaVal
                translationY = offsetY
            }
    ) {
        content()
    }
}

@Composable
private fun EventDetailRow(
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
        Text(text = label, color = TextSecondary, fontSize = 14.sp)
        Text(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EventDivider() {
    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
}
