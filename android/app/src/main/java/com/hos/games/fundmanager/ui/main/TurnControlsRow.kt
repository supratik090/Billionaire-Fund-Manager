package com.hos.games.fundmanager.ui.main

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private data class HeaderMetricInfo(
    val title: String,
    val summary: String,
    val accentColor: Color
)

private data class CityHeaderTheme(
    val greeting: String,
    val edgeColor: Color,
    val centreColor: Color
)

private fun headerThemeFor(city: String): CityHeaderTheme = when (city.lowercase()) {
    "mumbai" -> CityHeaderTheme("Namaskar", Color(0xFFFF8C00), Color(0xFFFFD54A))
    "london" -> CityHeaderTheme("Hiya", Color(0xFFC8102E), Color(0xFFFFFFFF))
    "singapore" -> CityHeaderTheme("Hello lah", Color(0xFF0F8B8D), Color(0xFFF4A6B7))
    "munich" -> CityHeaderTheme("Servus", Color(0xFF0098D4), Color(0xFFFFFFFF))
    "shanghai" -> CityHeaderTheme("Nong hao (侬好)", Color(0xFF1D6FC2), Color(0xFFE8C15A))
    "houston" -> CityHeaderTheme("Howdy", Color(0xFFBF0A30), Color(0xFFFFFFFF))
    "sydney" -> CityHeaderTheme("G’day", Color(0xFF00A6C8), Color(0xFFFFFFFF))
    "beijing" -> CityHeaderTheme("Nin hao (您好)", Color(0xFFD0201A), Color(0xFFFFCF40))
    "san francisco" -> CityHeaderTheme("Hey there", Color(0xFFE0532F), Color(0xFFFFB38A))
    "new york" -> CityHeaderTheme("How you doin’", Color(0xFFF7C600), Color(0xFFFFF3B0))
    else -> CityHeaderTheme("Hello", BrandGreen, Color(0xFFFFFFFF))
}

private fun flagEmojiForCountry(country: String): String = when (country.uppercase()) {
    "INDIA" -> "🇮🇳"
    "UK" -> "🇬🇧"
    "SINGAPORE" -> "🇸🇬"
    "GERMANY" -> "🇩🇪"
    "CHINA" -> "🇨🇳"
    "US" -> "🇺🇸"
    "AUSTRALIA" -> "🇦🇺"
    "CANADA" -> "🇨🇦"
    else -> "🌐"
}

@Composable
fun OfficeTopHeader(
    gameViewModel: GameViewModel,
    playerName: String,
    onOpenResume: () -> Unit,
    onExitToOffers: () -> Unit
) {
    val offer = gameViewModel.activeOffer
    val initials = playerName.trim().split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "PN" }

    var activeMetricInfo by remember { mutableStateOf<HeaderMetricInfo?>(null) }

    val cityName = offer?.city ?: "Mumbai"
    val countryCode = offer?.country ?: "INDIA"
    val cityTheme = headerThemeFor(cityName)
    val flagEmoji = flagEmojiForCountry(countryCode)

    val conf = gameViewModel.boardConfidence
    val confColor = when {
        conf >= 65 -> BrandGreen
        conf >= 50 -> AmberWarning
        else -> ErrorRed
    }
    val weeksUntilMeeting = gameViewModel.weeksUntilNextBoardMeeting()
    val marketDiff = gameViewModel.currentDifficulty()
    val marketColor = when (marketDiff) {
        GameDifficulty.EASY -> BrandGreen
        GameDifficulty.MEDIUM -> AmberWarning
        GameDifficulty.HARD -> ErrorRed
    }
    val marketIcon = when (marketDiff) {
        GameDifficulty.EASY -> Icons.AutoMirrored.Outlined.TrendingUp
        GameDifficulty.MEDIUM -> Icons.AutoMirrored.Outlined.ShowChart
        GameDifficulty.HARD -> Icons.AutoMirrored.Outlined.TrendingDown
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PureBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onOpenResume)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .align(Alignment.TopStart)
                                .clip(CircleShape)
                                .background(BrandGreen)
                        ) {
                            Text(
                                text = initials,
                                color = GreenOnPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF14171D))
                                .border(0.75.dp, Color(0xFF2C323E), RoundedCornerShape(4.dp))
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = flagEmoji,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = offer?.officeName ?: "Family Office",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${cityTheme.greeting}, $cityName! · Week ${gameViewModel.currentWeekIndex} · ${gameViewModel.currentFullDateLabel()}",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171A20))
                        .border(1.dp, Color(0xFF282D36), CircleShape)
                        .clickable(onClick = onExitToOffers)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                        contentDescription = "Exit to job offers",
                        tint = TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HeaderMetricPill(
                    icon = Icons.Outlined.AccountBalance,
                    label = "$conf",
                    tint = confColor,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        activeMetricInfo = HeaderMetricInfo(
                            title = "Board Confidence ($conf/100)",
                            summary = "Shows how much trust the board has in your leadership. Beat annual target pace, meet job objectives, and stay within risk limits to raise it. Dropping below 50 triggers an emergency warning; hitting 0 ends your mandate.",
                            accentColor = confColor
                        )
                    }
                )
                HeaderMetricPill(
                    icon = Icons.Outlined.CalendarToday,
                    label = "${weeksUntilMeeting}w",
                    tint = TextPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        activeMetricInfo = HeaderMetricInfo(
                            title = "Next Board Meeting (${weeksUntilMeeting}w)",
                            summary = "Quarterly board reviews happen every 13 weeks. The board checks target return pace, 6-month drawdown limit, overall portfolio risk, and your active objectives to decide confidence swings (-15 to +15) and capital injections or withdrawals.",
                            accentColor = BrandGreen
                        )
                    }
                )
                HeaderMetricPill(
                    icon = marketIcon,
                    label = marketDiff.label,
                    tint = marketColor,
                    modifier = Modifier.weight(1.1f),
                    onClick = {
                        val desc = when (marketDiff) {
                            GameDifficulty.EASY -> "Calm market regime with standard forecast reliability and lower macro shock frequency."
                            GameDifficulty.MEDIUM -> "Moderate market volatility (±10% forecast noise) with periodic macro regime shocks."
                            GameDifficulty.HARD -> "Turbulent market regime (±15% forecast noise), sharper macro shocks, and stricter board target escalation."
                        }
                        activeMetricInfo = HeaderMetricInfo(
                            title = "Market Condition: ${marketDiff.label}",
                            summary = desc,
                            accentColor = marketColor
                        )
                    }
                )
                TurnControlsRow(gameViewModel = gameViewModel)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.30f to cityTheme.edgeColor,
                            0.50f to cityTheme.centreColor,
                            0.70f to cityTheme.edgeColor,
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
    }

    val info = activeMetricInfo
    if (info != null) {
        AlertDialog(
            onDismissRequest = { activeMetricInfo = null },
            containerColor = Color(0xFF111317),
            title = {
                Text(
                    text = info.title,
                    color = info.accentColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = info.summary,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { activeMetricInfo = null }) {
                    Text(text = "Got it", color = BrandGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HeaderMetricPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF14171D))
            .border(1.dp, Color(0xFF232832), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TurnControlsRow(gameViewModel: GameViewModel) {
    var shouldFlashPlay by remember { mutableStateOf(false) }

    LaunchedEffect(gameViewModel.currentWeekIndex) {
        shouldFlashPlay = false
        delay(30_000L)
        shouldFlashPlay = true
    }

    val flashAlpha = if (shouldFlashPlay) {
        val transition = rememberInfiniteTransition(label = "play_flash")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "play_flash_alpha"
        )
        anim
    } else {
        1f
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Play (1 turn)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .alpha(flashAlpha)
                .clip(CircleShape)
                .background(BrandGreen)
                .clickable { gameViewModel.advanceOneWeek() }
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Advance 1 turn",
                tint = GreenOnPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        // Fast forward (2 turns) — disabled when a board meeting is upcoming within 2 turns
        val ffEnabled = !gameViewModel.isBoardMeetingUpcomingIn2Turns()
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .alpha(if (ffEnabled) 1f else 0.35f)
                .clip(CircleShape)
                .background(Color(0xFF171A20))
                .border(
                    width = 1.dp,
                    color = if (ffEnabled) BrandGreen.copy(alpha = 0.7f) else Color(0xFF2C313A),
                    shape = CircleShape
                )
                .then(
                    if (ffEnabled) {
                        Modifier.clickable { gameViewModel.advanceTwoWeeks() }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 11.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = "Fast forward 2 turns",
                tint = if (ffEnabled) BrandGreen else Color(0xFF6B7280),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
