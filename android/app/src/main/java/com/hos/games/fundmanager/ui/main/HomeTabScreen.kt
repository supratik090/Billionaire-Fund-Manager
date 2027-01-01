package com.hos.games.fundmanager.ui.main

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.offers.difficultyColorFor
import com.hos.games.fundmanager.ui.offers.difficultyLabelFor
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private class HomeAnimationController(
    val gameViewModel: GameViewModel,
    val prefs: android.content.SharedPreferences,
    val animationsAllowed: Boolean,
    val animationsDisabled: Boolean,
    val viewportTopPx: Float,
    val viewportBottomPx: Float,
    val skipToken: Int
) {
    private var lastBatchClaimMs = 0L
    private var batchSlot = 0

    fun claimStaggerDelayMs(): Long {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastBatchClaimMs > 80L) {
            batchSlot = 0
        } else {
            batchSlot += 1
        }
        lastBatchClaimMs = now
        return batchSlot * 100L
    }

    fun turnPrefix(): String = "${gameViewModel.homeAnimGameId()}_${gameViewModel.currentWeekIndex}_"
}

private data class SectionAnimHandle(
    val progress: Float,
    val modifier: Modifier
)

@Composable
private fun rememberSectionAnimation(
    controller: HomeAnimationController,
    sectionId: String,
    durationMs: Int,
    easing: Easing = FastOutSlowInEasing
): SectionAnimHandle {
    val key = "${controller.turnPrefix()}$sectionId"
    val density = LocalDensity.current
    val resetEpoch = controller.gameViewModel.homeAnimResetEpoch
    val alreadySeen = remember(key, resetEpoch, controller.animationsDisabled) {
        controller.animationsDisabled ||
            controller.gameViewModel.isHomeSectionSeen(key) ||
            controller.prefs.getBoolean(key, false)
    }
    val animatable = remember(key, resetEpoch) { Animatable(if (alreadySeen) 1f else 0f) }
    var hasStarted by remember(key, resetEpoch) { mutableStateOf(alreadySeen) }
    var isVisibleNow by remember(key, resetEpoch) { mutableStateOf(false) }
    var meetsTrigger by remember(key, resetEpoch) { mutableStateOf(false) }
    var lastBounds by remember(key, resetEpoch) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    fun evaluateVisibility(bounds: androidx.compose.ui.geometry.Rect) {
        if (controller.viewportBottomPx <= controller.viewportTopPx) return
        val height = bounds.height
        val visTop = maxOf(bounds.top, controller.viewportTopPx)
        val visBottom = minOf(bounds.bottom, controller.viewportBottomPx)
        val visibleHeight = (visBottom - visTop).coerceAtLeast(0f)
        isVisibleNow = visibleHeight > 0f
        val threshold = min(height * 0.30f, with(density) { 120.dp.toPx() })
        meetsTrigger = height > 0f && visibleHeight >= threshold
    }

    LaunchedEffect(lastBounds, controller.viewportTopPx, controller.viewportBottomPx) {
        lastBounds?.let { evaluateVisibility(it) }
    }

    LaunchedEffect(controller.animationsDisabled) {
        if (controller.animationsDisabled && animatable.value < 1f) {
            hasStarted = true
            animatable.snapTo(1f)
        }
    }

    LaunchedEffect(controller.animationsAllowed, meetsTrigger, key, resetEpoch) {
        if (controller.animationsAllowed && meetsTrigger && !hasStarted) {
            hasStarted = true
            controller.gameViewModel.markHomeSectionSeen(key)
            controller.prefs.edit().putBoolean(key, true).apply()
            val staggerMs = controller.claimStaggerDelayMs()
            if (staggerMs > 0L) delay(staggerMs)
            if (durationMs > 0) {
                animatable.animateTo(1f, tween(durationMillis = durationMs, easing = easing))
            } else {
                animatable.snapTo(1f)
            }
        }
    }

    LaunchedEffect(isVisibleNow) {
        if (hasStarted && !isVisibleNow && animatable.value < 1f) {
            animatable.snapTo(1f)
        }
    }

    LaunchedEffect(controller.skipToken) {
        if (controller.skipToken > 0 && hasStarted && animatable.value < 1f) {
            animatable.snapTo(1f)
        }
    }

    val posModifier = Modifier.onGloballyPositioned { coords ->
        val bounds = coords.boundsInRoot()
        lastBounds = bounds
        evaluateVisibility(bounds)
    }

    return SectionAnimHandle(
        progress = animatable.value,
        modifier = posModifier
    )
}

@Composable
fun HomeTabScreen(
    gameViewModel: GameViewModel,
    onNavigateToResearch: () -> Unit,
    onAssetClick: (String) -> Unit,
    onTradeClick: () -> Unit,
    onExitToOffers: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    animationsAllowed: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animationsDisabled = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }
    val prefs = remember(context) {
        context.getSharedPreferences("home_anim_prefs", Context.MODE_PRIVATE)
    }
    val uiPrefs = remember(context) {
        context.getSharedPreferences("home_ui_prefs", Context.MODE_PRIVATE)
    }
    val collapsedClasses = remember(uiPrefs) {
        mutableStateMapOf<AssetClassType, Boolean>().apply {
            AssetClassType.entries.forEach { cls ->
                put(cls, uiPrefs.getBoolean("collapsed_${cls.name}", false))
            }
        }
    }
    val resetEpoch = gameViewModel.homeAnimResetEpoch
    remember(resetEpoch) {
        if (resetEpoch > 0) {
            val prefix = "${gameViewModel.homeAnimGameId()}_${gameViewModel.currentWeekIndex}_"
            val editor = prefs.edit()
            prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
            editor.apply()
        }
        resetEpoch
    }
    var viewportTopPx by remember { mutableFloatStateOf(0f) }
    var viewportBottomPx by remember { mutableFloatStateOf(0f) }
    var skipToken by remember { mutableIntStateOf(0) }

    val controller = remember(
        gameViewModel,
        prefs,
        animationsAllowed,
        animationsDisabled,
        viewportTopPx,
        viewportBottomPx,
        skipToken
    ) {
        HomeAnimationController(
            gameViewModel = gameViewModel,
            prefs = prefs,
            animationsAllowed = animationsAllowed,
            animationsDisabled = animationsDisabled,
            viewportTopPx = viewportTopPx,
            viewportBottomPx = viewportBottomPx,
            skipToken = skipToken
        )
    }

    val offer = gameViewModel.activeOffer
    val fundValue = gameViewModel.totalFundValueUsd()
    val returnUsd = gameViewModel.careerReturnUsd()
    val returnPct = gameViewModel.careerMutualFundReturnPct()
    val returnLabel = if (gameViewModel.isCagrPeriod()) "CAGR return" else "return"
    val targetUsd = gameViewModel.currentYearTargetValueUsd()
    val toGoUsd = (targetUsd - fundValue).coerceAtLeast(0.0)
    val allocations = gameViewModel.allocationByClass()
    val holdings = gameViewModel.holdings
    val prev = gameViewModel.prevHomeSnapshot
    val tabularStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                viewportTopPx = b.top
                viewportBottomPx = b.bottom
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                            skipToken += 1
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            HomeTickerBar(
                gameViewModel = gameViewModel,
                animationsDisabled = animationsDisabled
            )

            HorizontalDivider(color = DarkDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // Section 1: Fund Value, Cash, Profit/Loss (700 ms, Ease out)
            val heroAnim = rememberSectionAnimation(controller, "hero_summary", durationMs = 700)
            val hp = heroAnim.progress
            val startFund = prev?.fundValueUsd ?: gameViewModel.startCapitalUsd
            val startCash = prev?.cashUsd ?: gameViewModel.startCapitalUsd
            val startReturn = prev?.returnUsd ?: 0.0
            val fundChanged = abs(fundValue - startFund) >= 1.0
            val targetCashUsd = (gameViewModel.cashUsd - gameViewModel.deferredGoodNewsCashDeltaUsd).coerceAtLeast(0.0)
            val cashChanged = abs(targetCashUsd - startCash) >= 1.0
            val retChanged = abs(returnUsd - startReturn) >= 1.0

            val dispFund = if (fundChanged) startFund + (fundValue - startFund) * hp else fundValue
            val dispCash = if (cashChanged) startCash + (targetCashUsd - startCash) * hp else targetCashUsd
            val dispReturn = if (retChanged) startReturn + (returnUsd - startReturn) * hp else returnUsd
            val flashAlpha = if (hp < 1f) sin(hp * PI).toFloat() * 0.45f else 0f

            val fundFlashColor = when {
                !fundChanged || flashAlpha <= 0f -> TextPrimary
                fundValue > startFund -> lerp(TextPrimary, BrandGreen, flashAlpha)
                else -> lerp(TextPrimary, ErrorRed, flashAlpha)
            }
            val cashFlashColor = when {
                !cashChanged || flashAlpha <= 0f -> TextPrimary
                targetCashUsd > startCash -> lerp(TextPrimary, BrandGreen, flashAlpha)
                else -> lerp(TextPrimary, ErrorRed, flashAlpha)
            }

            Column(modifier = heroAnim.modifier.fillMaxWidth()) {
                Text(
                    text = "Fund value",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val finalFundStr = GameViewModel.formatMillions(fundValue)
                Text(
                    text = GameViewModel.formatMillions(dispFund),
                    color = fundFlashColor,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    style = tabularStyle,
                    modifier = Modifier.semantics { contentDescription = finalFundStr }
                )
                Spacer(modifier = Modifier.height(4.dp))

                val returnColor = when {
                    dispReturn > 0.0 -> BrandGreen
                    dispReturn < 0.0 -> ErrorRed
                    else -> TextSecondary
                }
                val arrow = when {
                    dispReturn > 0.0 -> "▲"
                    dispReturn < 0.0 -> "▼"
                    else -> "—"
                }
                val sign = if (dispReturn > 0.0) "+" else if (dispReturn < 0.0) "-" else ""
                val absPct = abs(returnPct)
                val finalRetSign = if (returnUsd > 0.0) "+" else if (returnUsd < 0.0) "-" else ""
                val finalRetStr = String.format(
                    Locale.US,
                    "%s %s (%s%.1f%%) %s",
                    if (returnUsd > 0.0) "▲" else if (returnUsd < 0.0) "▼" else "—",
                    GameViewModel.formatMillions(abs(returnUsd)),
                    finalRetSign,
                    absPct,
                    returnLabel
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%s %s (%s%.1f%%) %s",
                        arrow,
                        GameViewModel.formatMillions(abs(dispReturn)),
                        sign,
                        absPct,
                        returnLabel
                    ),
                    color = returnColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    style = tabularStyle,
                    modifier = Modifier.semantics { contentDescription = finalRetStr }
                )

                val weekDeltaUsd = gameViewModel.lastTurnPnlUsd()
                val weekDeltaPct = gameViewModel.lastTurnPnlPct()
                if (weekDeltaUsd != null && weekDeltaPct != null) {
                    val weekColor = when {
                        weekDeltaUsd > 0.0 -> BrandGreen
                        weekDeltaUsd < 0.0 -> ErrorRed
                        else -> TextSecondary
                    }
                    val weekArrow = when {
                        weekDeltaUsd > 0.0 -> "▲"
                        weekDeltaUsd < 0.0 -> "▼"
                        else -> "—"
                    }
                    val weekSign = if (weekDeltaUsd > 0.0) "+" else if (weekDeltaUsd < 0.0) "-" else ""
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s %s (%s%.1f%%) weekly P&L",
                            weekArrow,
                            GameViewModel.formatMillions(abs(weekDeltaUsd)),
                            weekSign,
                            abs(weekDeltaPct)
                        ),
                        color = weekColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        style = tabularStyle
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(text = "Cash", color = TextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        val finalCashStr = GameViewModel.formatMillions(targetCashUsd)
                        Text(
                            text = GameViewModel.formatMillions(dispCash),
                            color = cashFlashColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularStyle,
                            modifier = Modifier.semantics { contentDescription = finalCashStr }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(text = "Profit / loss", color = TextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        val plSign = if (dispReturn > 0.0) "+" else if (dispReturn < 0.0) "-" else ""
                        val finalPlStr = "$finalRetSign${GameViewModel.formatMillions(abs(returnUsd))}"
                        Text(
                            text = "$plSign${GameViewModel.formatMillions(abs(dispReturn))}",
                            color = returnColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularStyle,
                            modifier = Modifier.semantics { contentDescription = finalPlStr }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 3: Asset Classes Donut + Legend (800 ms, Ease out)
            val donutAnim = rememberSectionAnimation(controller, "alloc_donut", durationMs = 800)
            val dpProg = donutAnim.progress
            val prevAllocs = prev?.allocations ?: emptyMap()
            val dispAllocations = remember(allocations, prevAllocs, dpProg) {
                val keys = allocations.keys + prevAllocs.keys
                keys.associateWith { cls ->
                    val oldV = prevAllocs[cls] ?: 0.0
                    val newV = allocations[cls] ?: 0.0
                    oldV + (newV - oldV) * dpProg
                }
            }

            Column(modifier = donutAnim.modifier.fillMaxWidth()) {
                Text(
                    text = "Asset classes",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssetAllocationDonut(
                        allocations = dispAllocations,
                        sweepFraction = if (prevAllocs.isEmpty()) dpProg else 1f,
                        modifier = Modifier.size(138.dp)
                    )
                    Spacer(modifier = Modifier.width(24.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val displayClasses = listOf(
                            AssetClassType.SHARES,
                            AssetClassType.BONDS,
                            AssetClassType.PROPERTY,
                            AssetClassType.COMMODITIES,
                            AssetClassType.OPTIONS,
                            AssetClassType.CRYPTO,
                            AssetClassType.FX,
                            AssetClassType.BUSINESS,
                            AssetClassType.STARTUPS,
                            AssetClassType.CASH
                        )
                        displayClasses.forEach { cls ->
                            val pct = dispAllocations[cls] ?: 0.0
                            val finalPct = allocations[cls] ?: 0.0
                            val finalPctStr = if (finalPct == 0.0) "0%" else String.format(Locale.US, "%.1f%%", finalPct)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(colorForAssetClass(cls))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cls.label,
                                        color = if (pct > 0.0) TextPrimary else TextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = if (pct < 0.05) "0%" else String.format(Locale.US, "%.1f%%", pct),
                                    color = if (pct > 0.0) TextPrimary else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = tabularStyle,
                                    modifier = Modifier.semantics { contentDescription = finalPctStr }
                                )
                            }
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(26.dp))

        // Board objectives & Job Offer Risk Appetite
        val offer = gameViewModel.activeOffer
        val objectiveStatuses = gameViewModel.evaluateObjectives()
        var showObjectivesGuideModal by remember { mutableStateOf(false) }

        if (showObjectivesGuideModal) {
            YourObjectivesModalSheet(
                objectives = objectiveStatuses,
                reviewDateLabel = gameViewModel.nextBoardMeetingShortDateLabel(),
                onDismiss = { showObjectivesGuideModal = false }
            )
        }

        if (offer != null || objectiveStatuses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Board objectives",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF171A20))
                            .border(1.dp, Color(0xFF343B46), CircleShape)
                            .clickable { showObjectivesGuideModal = true }
                    ) {
                        Text(
                            text = "?",
                            color = BrandGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (offer != null) {
                    val rColor = difficultyColorFor(offer.difficulty)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(rColor.copy(alpha = 0.15f))
                            .border(1.dp, rColor.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = difficultyLabelFor(offer.difficulty),
                            color = rColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .clickable { showObjectivesGuideModal = true }
                    .padding(14.dp)
            ) {
                if (offer != null) {
                    Text(
                        text = "Mandate limits: Max 6M fall ${offer.maxFall6mPct.toInt()}% · Max holding ${offer.maxSingleHoldingPct.toInt()}% · Safe min (Cash & Bonds) ${offer.minSafeAssetsPct.toInt()}%",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                val targetAnim = rememberSectionAnimation(controller, "target_row", durationMs = 500)
                val startToGo = prev?.toGoUsd ?: toGoUsd
                val toGoChanged = abs(toGoUsd - startToGo) >= 1.0
                val dispToGo = if (toGoChanged) startToGo + (toGoUsd - startToGo) * targetAnim.progress else toGoUsd
                val finalToGoStr = "${GameViewModel.formatMillions(toGoUsd)} to go"
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = targetAnim.modifier.fillMaxWidth()
                ) {
                    Text(
                        text = gameViewModel.currentYearTargetLabel(),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${GameViewModel.formatMillions(dispToGo)} to go",
                        color = if (toGoUsd <= 0.0) BrandGreen else TextSecondary,
                        fontSize = 13.sp,
                        style = tabularStyle,
                        modifier = Modifier.semantics { contentDescription = finalToGoStr }
                    )
                }
                if (gameViewModel.quarterSoftTargetValueUsd > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val softTargetVal = gameViewModel.quarterSoftTargetValueUsd
                    val softToGo = (softTargetVal - fundValue).coerceAtLeast(0.0)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Quarter soft target: ${GameViewModel.formatMillions(softTargetVal)}",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (softToGo <= 0.0) "Met" else "${GameViewModel.formatMillions(softToGo)} to go",
                            color = if (softToGo <= 0.0) BrandGreen else TextSecondary,
                            fontSize = 13.sp,
                            style = tabularStyle
                        )
                    }
                }
                if (gameViewModel.profitWithdrawalWeeksRemaining > 0 && gameViewModel.profitWithdrawalTargetUsd > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val targetW = gameViewModel.profitWithdrawalTargetUsd
                    val shortfall = (targetW - gameViewModel.cashUsd).coerceAtLeast(0.0)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Profit withdrawal (${gameViewModel.profitWithdrawalWeeksRemaining}w): ${GameViewModel.formatMillions(targetW)}",
                            color = ErrorRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (shortfall <= 0.0) "Cash ready" else "Short ${GameViewModel.formatMillions(shortfall)}",
                            color = if (shortfall <= 0.0) BrandGreen else AmberWarning,
                            fontSize = 13.sp,
                            style = tabularStyle
                        )
                    }
                }
                if (objectiveStatuses.isNotEmpty() || gameViewModel.activeRandomEvents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (gameViewModel.activeRandomEvents.isNotEmpty()) {
                    val pulseTransition = rememberInfiniteTransition(label = "eventFlash")
                    val pulseAlpha = pulseTransition.animateFloat(
                        initialValue = 0.28f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 650),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "eventAlpha"
                    ).value
                    gameViewModel.activeRandomEvents.forEach { activeEvt ->
                        val tmpl = activeEvt.template
                        val evtColor = when (tmpl.kind) {
                            RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
                            RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK, RandomEventKind.KEY_PERSON_DEPARTURE, RandomEventKind.MACRO_SHOCK -> ErrorRed
                            RandomEventKind.TECH_FAILURE, RandomEventKind.RESEARCH_RISK_OUTAGE, RandomEventKind.FUNDING_CALL, RandomEventKind.DIFFICULTY_SURGE -> AmberWarning
                            RandomEventKind.GOOD_NEWS_CASH, RandomEventKind.GOOD_NEWS_UPGRADE, RandomEventKind.WAIVE_RISK_LIMIT, RandomEventKind.WAIVE_BOARD_OBJECTIVES -> BrandGreen
                            RandomEventKind.CONFIDENCE_EVENT -> if (tmpl.confidenceDelta >= 0) BrandGreen else ErrorRed
                        }
                        val effectiveReqCash = gameViewModel.effectiveEventRequiredCashUsd(tmpl)
                        val statusText = if (effectiveReqCash > 0.0) {
                            val shortfall = (effectiveReqCash - gameViewModel.cashUsd).coerceAtLeast(0.0)
                            if (shortfall > 0.0) "Need ${GameViewModel.formatMillions(shortfall)}" else "Covered"
                        } else {
                            "${activeEvt.remainingWeeks}w left"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(evtColor.copy(alpha = 0.10f * pulseAlpha + 0.05f))
                                .border(1.dp, evtColor.copy(alpha = pulseAlpha), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(evtColor.copy(alpha = pulseAlpha))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tmpl.title,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${activeEvt.remainingWeeks}w remaining · -10 pt penalty if missed",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = statusText,
                                color = evtColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                val objStaggerMs = 220f
                val objItemDurationMs = 550f
                val objDurationMs = ((objectiveStatuses.size - 1).coerceAtLeast(0) * objStaggerMs.toInt()) + objItemDurationMs.toInt()
                val objAnim = rememberSectionAnimation(
                    controller = controller,
                    sectionId = "board_objectives",
                    durationMs = objDurationMs,
                    easing = LinearEasing
                )
                val objElapsedMs = objAnim.progress * objDurationMs
                Column(modifier = objAnim.modifier.fillMaxWidth()) {
                    objectiveStatuses.forEachIndexed { idx, obj ->
                        val localP = ((objElapsedMs - idx * objStaggerMs) / objItemDurationMs).coerceIn(0f, 1f)
                        val badgeScale = if (localP >= 1f) {
                            1f
                        } else if (localP < 0.65f) {
                            val t = localP / 0.65f
                            0.35f + (1.18f - 0.35f) * FastOutSlowInEasing.transform(t)
                        } else {
                            val t = (localP - 0.65f) / 0.35f
                            1.18f + (1.0f - 1.18f) * FastOutSlowInEasing.transform(t)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = obj.title,
                                color = if (obj.isMet) TextPrimary else TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val badgeAlpha = (localP / 0.6f).coerceIn(0f, 1f)
                            Text(
                                text = if (obj.isMet) "✓" else "✗",
                                color = if (obj.isMet) BrandGreen else ErrorRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.graphicsLayer {
                                    alpha = badgeAlpha
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                }
                            )
                        }
                        if (idx < objectiveStatuses.lastIndex) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Spacer(modifier = Modifier.height(22.dp))

        // Your Assets Section + Exit Ready Count + Overall Risk Flag
        val overallRisk = gameViewModel.overallPortfolioRiskFlag()
        val readyToExitCount = gameViewModel.readyToExitCount()
        val exitFlashAlpha = if (readyToExitCount > 0 && !animationsDisabled) {
            val transition = rememberInfiniteTransition(label = "exit_ready_flash")
            transition.animateFloat(
                initialValue = 1f,
                targetValue = 0.35f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "exit_ready_alpha"
            ).value
        } else {
            1f
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Your assets",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (readyToExitCount > 0) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { alpha = exitFlashAlpha }
                            .clip(RoundedCornerShape(50))
                            .background(AmberWarning.copy(alpha = 0.18f))
                            .border(1.dp, AmberWarning, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Exit ready: $readyToExitCount",
                            color = AmberWarning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colorForRiskFlag(overallRisk).copy(alpha = 0.15f))
                        .border(1.dp, colorForRiskFlag(overallRisk).copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Risk: ${overallRisk.label}",
                        color = colorForRiskFlag(overallRisk),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (holdings.isNotEmpty()) {
            val totalVal = fundValue.coerceAtLeast(1.0)
            val regionExposure = holdings
                .groupBy { it.country }
                .mapValues { (_, list) -> (list.sumOf { it.currentValueUsd } / totalVal) * 100.0 }
                .entries
                .sortedByDescending { it.value }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                regionExposure.forEach { (country, pct) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF0D1014))
                            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%s %.1f%%", country, pct),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (holdings.isEmpty()) {
            EmptyAssetsCard(
                cashUsd = gameViewModel.cashUsd,
                onBrowseMarkets = onNavigateToResearch
            )
        } else {
            val grouped = holdings.groupBy { it.assetClass }
            grouped.forEach { (cls, items) ->
                val isCollapsed = collapsedClasses[cls] ?: false
                val groupSum = items.sumOf { it.currentValueUsd }
                val groupPct = allocations[cls] ?: 0.0
                val groupOpenPnl = items.sumOf { it.openPnlUsd }
                val isGroupGain = groupOpenPnl >= 0.0
                val groupPnlAccent = if (isGroupGain) BrandGreen else ErrorRed
                val groupPnlSign = if (isGroupGain) "+" else "-"
                val groupPnlM = abs(groupOpenPnl) / 1_000_000.0
                val headingAnim = rememberSectionAnimation(controller, "class_heading_${cls.name}", durationMs = 300)
                val hpClass = headingAnim.progress
                val prevClassSum = prev?.classTotalsUsd?.get(cls) ?: 0.0
                val dispClassSum = if (abs(groupSum - prevClassSum) >= 1.0) {
                    prevClassSum + (groupSum - prevClassSum) * hpClass
                } else {
                    groupSum
                }
                val finalClassSumStr = GameViewModel.formatMillions(groupSum)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = headingAnim.modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = hpClass
                            translationY = (1f - hpClass) * 12.dp.toPx()
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val next = !isCollapsed
                            collapsedClasses[cls] = next
                            uiPrefs.edit().putBoolean("collapsed_${cls.name}", next).apply()
                        }
                        .padding(vertical = 8.dp, horizontal = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCollapsed) {
                                Icons.AutoMirrored.Filled.KeyboardArrowRight
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = if (isCollapsed) "Expand ${cls.label}" else "Collapse ${cls.label}",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colorForAssetClass(cls))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cls.label,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%% (%d)", groupPct, items.size),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            style = tabularStyle
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = GameViewModel.formatMillions(dispClassSum),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularStyle,
                            modifier = Modifier.semantics { contentDescription = finalClassSumStr }
                        )
                        Text(
                            text = "$groupPnlSign${GameViewModel.formatMillions(groupPnlM * 1_000_000.0)}",
                            color = groupPnlAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            style = tabularStyle
                        )
                    }
                }

                AnimatedVisibility(visible = !isCollapsed) {
                    val rowsDurationMs = ((items.size - 1).coerceAtLeast(0) * 60) + 250 + 500
                    val rowsAnim = rememberSectionAnimation(
                        controller = controller,
                        sectionId = "asset_rows_${cls.name}",
                        durationMs = rowsDurationMs,
                        easing = LinearEasing
                    )
                    val rowsElapsedMs = rowsAnim.progress * rowsDurationMs
                    Column(modifier = rowsAnim.modifier.fillMaxWidth()) {
                        items.forEachIndexed { idx, holding ->
                            val startMs = idx * 60f
                            val rowAlpha = ((rowsElapsedMs - startMs) / 250f).coerceIn(0f, 1f)
                            val lineProgress = ((rowsElapsedMs - (startMs + 250f)) / 500f).coerceIn(0f, 1f)
                            HoldingRow(
                                holding = holding,
                                riskFlag = gameViewModel.riskFlagFor(holding.id),
                                currentWeekIndex = gameViewModel.currentWeekIndex,
                                exitReadyFlashAlpha = exitFlashAlpha,
                                rowAlpha = rowAlpha,
                                sparklineProgress = lineProgress,
                                onClick = { onAssetClick(holding.id) }
                            )
                        }
                    }
                }
                if (isCollapsed) {
                    HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Reports quick-links (Last turn report, Last quarterly report, Last board meeting)
        val hasTurnReport = gameViewModel.lastWeekSummary != null
        val hasQuarterReport = gameViewModel.lastQuarterlyReport != null
        val hasBoardReport = gameViewModel.lastBoardMeeting != null
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Reports",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            HomeReportLinkRow(
                label = "End of turn report",
                available = hasTurnReport,
                onClick = { gameViewModel.openLastWeekSummary() }
            )
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            HomeReportLinkRow(
                label = "Last quarterly report",
                available = hasQuarterReport,
                onClick = { gameViewModel.openLastQuarterlyReport() }
            )
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
            HomeReportLinkRow(
                label = "Last board meeting",
                available = hasBoardReport,
                onClick = { gameViewModel.openLastBoardMeeting() }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Section 7: Personal Earnings & Bonus Target Card (600 ms, Ease out)
        val earnAnim = rememberSectionAnimation(controller, "earnings_bonus", durationMs = 600)
        val ep = earnAnim.progress
        val curEarnings = gameViewModel.totalCareerEarningsUsd()
        val curSalary = gameViewModel.salaryEarnedUsd
        val curBonus = gameViewModel.bonusEarnedUsd
        val curProjBonus = gameViewModel.projectedYearBonusUsd()

        val prevEarnings = prev?.careerEarningsUsd ?: curEarnings
        val prevSalary = prev?.salaryEarnedUsd ?: curSalary
        val prevBonus = prev?.bonusEarnedUsd ?: curBonus
        val prevProjBonus = prev?.projectedBonusUsd ?: curProjBonus

        val dispEarnings = if (abs(curEarnings - prevEarnings) >= 1.0) prevEarnings + (curEarnings - prevEarnings) * ep else curEarnings
        val dispSalary = if (abs(curSalary - prevSalary) >= 1.0) prevSalary + (curSalary - prevSalary) * ep else curSalary
        val dispBonus = if (abs(curBonus - prevBonus) >= 1.0) prevBonus + (curBonus - prevBonus) * ep else curBonus
        val dispProjBonus = if (abs(curProjBonus - prevProjBonus) >= 1.0) prevProjBonus + (curProjBonus - prevProjBonus) * ep else curProjBonus

        val newlyReachedBonus = curProjBonus > 0.0 && prevProjBonus <= 0.0
        val bonusGlowAlpha = if (newlyReachedBonus && ep < 1f) sin(ep * PI).toFloat() * 0.7f else 0f
        val bonusBorderColor = if (bonusGlowAlpha > 0f) lerp(Color(0xFF1F242B), BrandGreen, bonusGlowAlpha) else Color(0xFF1F242B)
        val bonusBgColor = if (bonusGlowAlpha > 0f) lerp(Color(0xFF0D1014), BrandGreen.copy(alpha = 0.14f), bonusGlowAlpha) else Color(0xFF0D1014)

        val finalEarningsStr = String.format(Locale.US, "$%,.0f", curEarnings)
        val finalProjBonusStr = String.format(Locale.US, "Est. bonus: $%,.0f", curProjBonus)

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = earnAnim.modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0D1014))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(text = "Personal earnings", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.US, "$%,.0f", dispEarnings),
                    color = BrandGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    style = tabularStyle,
                    modifier = Modifier.semantics { contentDescription = finalEarningsStr }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Salary $%,.0f • Bonus $%,.0f",
                        dispSalary,
                        dispBonus
                    ),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    style = tabularStyle
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bonusBgColor)
                    .border(1.dp, bonusBorderColor, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "${gameViewModel.currentCalendarYear} bonus target",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = GameViewModel.formatMillions(targetUsd),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    style = tabularStyle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Est. bonus: $%,.0f",
                        dispProjBonus
                    ),
                    color = if (curProjBonus > 0.0) BrandGreen else TextSecondary,
                    fontSize = 11.sp,
                    style = tabularStyle,
                    modifier = Modifier.semantics { contentDescription = finalProjBonusStr }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onTradeClick,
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
                text = "Trade",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YourObjectivesModalSheet(
    objectives: List<ObjectiveStatusItem>,
    reviewDateLabel: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0D1014),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Text(
                text = "Your objectives",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
                        append("✓ ")
                    }
                    withStyle(SpanStyle(color = TextSecondary)) {
                        append("met now   ")
                    }
                    withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)) {
                        append("✗ ")
                    }
                    withStyle(SpanStyle(color = TextSecondary)) {
                        append("not met yet. The board judges them on $reviewDateLabel.")
                    }
                },
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            objectives.forEachIndexed { idx, obj ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = obj.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (obj.isMet) "✓" else "✗",
                        color = if (obj.isMet) BrandGreen else ErrorRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (obj.hint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = obj.hint,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                if (idx < objectives.lastIndex) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onDismiss,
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
                    text = "Got it",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomeReportLinkRow(
    label: String,
    available: Boolean,
    onClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = available, onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = if (available) TextPrimary else TextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = if (available) "View →" else "Pending",
            color = if (available) BrandGreen else TextSecondary.copy(alpha = 0.6f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HomeTickerBar(
    gameViewModel: GameViewModel,
    animationsDisabled: Boolean = false
) {
    val activeEvents = gameViewModel.activeRandomEvents
    val pendingObjs = gameViewModel.evaluateObjectives().filter { !it.isMet }
    val newsItems = gameViewModel.currentWeekNews()
    val twoWeekRisks = gameViewModel.topTwoWeekRiskItems(2)
    val weeksToBoard = 13 - (gameViewModel.currentWeekIndex % 13)
    val targetGap = (gameViewModel.currentYearTargetValueUsd() - gameViewModel.totalFundValueUsd()).coerceAtLeast(0.0)

    val tickerText = buildAnnotatedString {
        var hasItem = false
        fun appendSeparator() {
            if (hasItem) {
                withStyle(SpanStyle(color = TextSecondary)) {
                    append("   •   ")
                }
            }
            hasItem = true
        }

        // 1. Active random events
        activeEvents.forEach { evt ->
            appendSeparator()
            val tagColor = when (evt.template.kind) {
                RandomEventKind.REGULATOR_FINE, RandomEventKind.CYBER_ATTACK -> ErrorRed
                RandomEventKind.TRADING_FREEZE -> Color(0xFF4C8DFF)
                else -> AmberWarning
            }
            withStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.Bold)) {
                append("EVENT ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("${evt.template.title} (${evt.remainingWeeks}w left)")
            }
        }

        // 2. Top 2 risk items for 2 weeks
        twoWeekRisks.forEach { risk ->
            appendSeparator()
            val rColor = when (risk.flag) {
                RiskFlag.RED -> ErrorRed
                RiskFlag.ORANGE -> Color(0xFFFF8A33)
                RiskFlag.YELLOW -> AmberWarning
                RiskFlag.GREEN -> BrandGreen
            }
            withStyle(SpanStyle(color = rColor, fontWeight = FontWeight.Bold)) {
                append("RISK 2W ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("${risk.holdingName} — ${risk.reason}")
            }
        }

        // 3. Milestones
        appendSeparator()
        withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
            append("MILESTONE ")
        }
        withStyle(SpanStyle(color = TextPrimary)) {
            if (targetGap <= 0.0) {
                append("${gameViewModel.currentCalendarYear} target met! · Next board meeting in ${weeksToBoard}w")
            } else {
                append("Board meeting in ${weeksToBoard}w · ${GameViewModel.formatMillions(targetGap)} to ${gameViewModel.currentCalendarYear} target")
            }
        }

        if (gameViewModel.boardConfidence < 50) {
            appendSeparator()
            withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)) {
                append("WARNING ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("Low confidence (${gameViewModel.boardConfidence}/100) — fired below 35")
            }
        }

        val portRisk = gameViewModel.overallPortfolioRiskFlag()
        val riskyPct = gameViewModel.riskyAssetsWeightPct().toInt()
        if (portRisk == RiskFlag.RED || portRisk == RiskFlag.ORANGE) {
            appendSeparator()
            val rColor = if (portRisk == RiskFlag.RED) ErrorRed else Color(0xFFFF8A33)
            withStyle(SpanStyle(color = rColor, fontWeight = FontWeight.Bold)) {
                append("RISK ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                if (portRisk == RiskFlag.RED) {
                    val streak = gameViewModel.consecutiveRedRiskWeeks
                    append("Portfolio is RED ($riskyPct% in risky assets · ${streak}/6w before -2 confidence)")
                } else {
                    append("Portfolio is ORANGE ($riskyPct% in risky assets)")
                }
            }
        }

        // 3. Pending objectives
        if (pendingObjs.isNotEmpty()) {
            appendSeparator()
            withStyle(SpanStyle(color = AmberWarning, fontWeight = FontWeight.Bold)) {
                append("OBJECTIVE ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append("${pendingObjs.size} pending: ${pendingObjs.take(2).joinToString(", ") { it.title }}")
            }
        }

        // 4. Latest news
        newsItems.take(3).forEach { news ->
            appendSeparator()
            withStyle(SpanStyle(color = Color(0xFF4C8DFF), fontWeight = FontWeight.Bold)) {
                append("NEWS ")
            }
            withStyle(SpanStyle(color = TextPrimary)) {
                append(news.headline)
            }
        }
    }

    var isTickerPaused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0D11))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                            isTickerPaused = true
                        }
                        if (event.changes.all { !it.pressed }) {
                            isTickerPaused = false
                        }
                    }
                }
            }
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = tickerText,
            fontSize = 13.sp,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(
                    iterations = if (animationsDisabled || isTickerPaused) 0 else Int.MAX_VALUE,
                    velocity = 40.dp
                )
        )
    }
}

@Composable
private fun EmptyAssetsCard(
    cashUsd: Double,
    onBrowseMarkets: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0D1014))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
            .clickable(onClick = onBrowseMarkets)
            .padding(18.dp)
    ) {
        Text(
            text = "No investments deployed yet",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "100% of your capital (${GameViewModel.formatMillions(cashUsd)}) is currently in USD Cash. Open Research to browse markets and deploy capital.",
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        GreenTextLink(
            text = "Browse markets →",
            onClick = onBrowseMarkets
        )
    }
}

@Composable
private fun HoldingRow(
    holding: HoldingItem,
    riskFlag: RiskFlag,
    currentWeekIndex: Int = 0,
    exitReadyFlashAlpha: Float = 1f,
    rowAlpha: Float = 1f,
    sparklineProgress: Float = 1f,
    onClick: () -> Unit
) {
    val isGain = holding.openPnlUsd >= 0.0
    val accent = if (isGain) BrandGreen else ErrorRed
    val sign = if (isGain) "+" else "-"
    val changeM = abs(holding.openPnlUsd) / 1_000_000.0
    val exitRemainingWeeks = holding.exitTargetWeekIndex?.let { it - currentWeekIndex }

    Column(
        modifier = Modifier
            .graphicsLayer { alpha = rowAlpha }
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            RegionBadge(country = holding.country, size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1.2f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colorForRiskFlag(riskFlag))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = holding.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (exitRemainingWeeks != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    val isExitReady = exitRemainingWeeks <= 0
                    Box(
                        modifier = Modifier
                            .then(
                                if (isExitReady) Modifier.graphicsLayer { alpha = exitReadyFlashAlpha }
                                else Modifier
                            )
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isExitReady) AmberWarning.copy(alpha = 0.2f)
                                else Color(0xFF171A20)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isExitReady) "Exit ready" else "Exit in ${exitRemainingWeeks}w",
                            color = if (isExitReady) AmberWarning else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isExitReady) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            MiniSparkline(
                points = holding.sparkline,
                color = accent,
                drawProgress = sparklineProgress,
                modifier = Modifier
                    .width(72.dp)
                    .height(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = GameViewModel.formatMillions(holding.currentValueUsd),
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$sign${GameViewModel.formatMillions(changeM * 1_000_000.0)}",
                    color = accent,
                    fontSize = 12.sp
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
    }
}

@Composable
private fun MiniSparkline(
    points: List<Float>,
    color: Color,
    drawProgress: Float = 1f,
    modifier: Modifier = Modifier
) {
    if (points.size < 2 || drawProgress <= 0f) return
    Canvas(modifier = modifier) {
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f
        val maxSeg = ((points.size - 1) * drawProgress.coerceIn(0f, 1f))
        val fullSegments = maxSeg.toInt()
        val frac = maxSeg - fullSegments
        val path = Path().apply {
            for (idx in 0..fullSegments.coerceAtMost(points.size - 1)) {
                val x = (idx.toFloat() / (points.size - 1)) * size.width
                val y = size.height - ((points[idx] - minVal) / span) * size.height
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
            if (frac > 0f && fullSegments < points.size - 1) {
                val x0 = (fullSegments.toFloat() / (points.size - 1)) * size.width
                val y0 = size.height - ((points[fullSegments] - minVal) / span) * size.height
                val x1 = ((fullSegments + 1).toFloat() / (points.size - 1)) * size.width
                val y1 = size.height - ((points[fullSegments + 1] - minVal) / span) * size.height
                lineTo(x0 + (x1 - x0) * frac, y0 + (y1 - y0) * frac)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun AssetAllocationDonut(
    allocations: Map<AssetClassType, Double>,
    sweepFraction: Float = 1f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 22.dp.toPx()
        val entries = allocations.entries.filter { it.value > 0.0 }
        val totalSweepScale = sweepFraction.coerceIn(0f, 1f)
        if (entries.isEmpty()) {
            drawArc(
                color = colorForAssetClass(AssetClassType.CASH),
                startAngle = -90f,
                sweepAngle = 360f * totalSweepScale,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            return@Canvas
        }
        var startAngle = -90f
        entries.forEach { (cls, pct) ->
            val sweep = (pct.toFloat() / 100f) * 360f * totalSweepScale
            if (sweep > 0f) {
                drawArc(
                    color = colorForAssetClass(cls),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokeWidth)
                )
            }
            startAngle += sweep
        }
    }
}

private fun colorForAssetClass(cls: AssetClassType): Color = when (cls) {
    AssetClassType.SHARES -> BrandGreen
    AssetClassType.BONDS -> Color(0xFF4C7EFF)
    AssetClassType.PROPERTY -> Color(0xFFB378FF)
    AssetClassType.COMMODITIES -> Color(0xFFFFCA3A)
    AssetClassType.CRYPTO -> Color(0xFFFF8C2B)
    AssetClassType.FX -> Color(0xFF2EC4B6)
    AssetClassType.BUSINESS -> Color(0xFFFF6EA9)
    AssetClassType.STARTUPS -> Color(0xFF38BDF8)
    AssetClassType.OPTIONS -> Color(0xFFF43F5E)
    AssetClassType.CASH -> Color(0xFF6E737B)
}

internal fun colorForRiskFlag(flag: RiskFlag): Color = when (flag) {
    RiskFlag.GREEN -> BrandGreen
    RiskFlag.YELLOW -> Color(0xFFFFD166)
    RiskFlag.ORANGE -> Color(0xFFFF8C2B)
    RiskFlag.RED -> ErrorRed
}
