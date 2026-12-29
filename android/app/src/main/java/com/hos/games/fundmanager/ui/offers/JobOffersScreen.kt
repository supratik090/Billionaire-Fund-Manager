package com.hos.games.fundmanager.ui.offers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.local.GameSaveEntity
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.data.remote.LeaderboardEntry
import com.hos.games.fundmanager.ui.main.GameViewModel
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun JobOffersScreen(
    viewModel: JobOffersViewModel,
    playerName: String,
    currentUserId: String? = null,
    careerEarningsUsd: Double = 0.0,
    leaderboard: List<LeaderboardEntry> = emptyList(),
    savedGame: GameSaveEntity? = null,
    currentDateLabel: String = "Jan 2020",
    careerWeekIndex: Int = 0,
    careerHistory: List<com.hos.games.fundmanager.ui.main.CareerJobEntry> = emptyList(),
    careerSkills: List<String> = emptyList(),
    boardMeetingsSurvived: Int = 0,
    onContinueSavedGame: () -> Unit = {},
    onResignSavedGame: () -> Unit = {},
    onOfferClick: (JobOfferEntity) -> Unit,
    onLogout: () -> Unit
) {
    var showResumeModal by remember { mutableStateOf(false) }

    if (showResumeModal) {
        ResumeModal(
            playerName = playerName,
            stars = viewModel.playerStars,
            careerWeekIndex = careerWeekIndex,
            currentMonthYear = currentDateLabel,
            hasActiveGame = savedGame != null,
            activeGameName = savedGame?.gameName,
            careerHistory = careerHistory,
            skills = careerSkills,
            boardMeetingsSurvived = boardMeetingsSurvived,
            onDismiss = { showResumeModal = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        val initials = playerName.trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "PN" }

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
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(BrandGreen)
                        .clickable { showResumeModal = true }
                ) {
                    Text(
                        text = initials,
                        color = GreenOnPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Job offers",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentDateLabel,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0E1B12))
                        .border(1.dp, BrandGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = formatCompactEarnings(careerEarningsUsd),
                        color = BrandGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF171A20))
                        .border(1.dp, AmberWarning.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "★ ${viewModel.playerStars}",
                        color = AmberWarning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171A20))
                        .border(1.dp, Color(0xFF282D36), CircleShape)
                        .clickable(onClick = onLogout)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Log out",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (viewModel.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandGreen)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (savedGame != null) {
                    item(key = "continue_saved_game") {
                        ContinueGameCard(
                            save = savedGame,
                            onContinue = onContinueSavedGame,
                            onResign = onResignSavedGame
                        )
                    }
                } else if (careerEarningsUsd > 0.0) {
                    item(key = "career_finance_banner") {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0D1014))
                                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Personal finance",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = GameViewModel.formatCurrency(careerEarningsUsd),
                                color = BrandGreen,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                items(viewModel.offers, key = { it.id }) { offer ->
                    val hasActiveGame = savedGame != null
                    val dec2026Reached = careerWeekIndex >= 364
                    val isUnlocked = viewModel.playerStars >= offer.unlockStarsRequired && !hasActiveGame && !dec2026Reached
                    if (isUnlocked) {
                        OpenOfferCard(offer = offer, onClick = { onOfferClick(offer) })
                    } else {
                        LockedOfferCard(
                            offer = offer,
                            blockedByActiveGame = hasActiveGame && viewModel.playerStars >= offer.unlockStarsRequired,
                            blockedByDec2026 = dec2026Reached,
                            onClick = { if (!hasActiveGame && !dec2026Reached) onOfferClick(offer) }
                        )
                    }
                }
                item(key = "global_ranking") {
                    GlobalRankingCard(
                        leaderboard = leaderboard,
                        currentUserId = currentUserId,
                        fallbackPlayerName = playerName,
                        fallbackEarningsUsd = careerEarningsUsd
                    )
                }
                item(key = "view_resume") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF09120C))
                            .border(1.dp, BrandGreen.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .clickable { showResumeModal = true }
                    ) {
                        Text(
                            text = "View my resume",
                            color = BrandGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun OpenOfferCard(
    offer: JobOfferEntity,
    onClick: () -> Unit
) {
    val diffSegments = difficultySegmentsFor(offer.difficulty)
    val diffColor = difficultyColorFor(offer.difficulty)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF071208))
            .border(1.dp, BrandGreen.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = offer.shortName,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BrandGreen)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Open",
                    color = GreenOnPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = formatFundSize(offer.fundSizeUsd),
                color = BrandGreen,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${offer.targetAnnualReturnPct.toInt()}% a year, ${offer.termYears} yrs",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            RiskSegmentBar(activeSegments = diffSegments, activeColor = diffColor, maxSegments = 3)
            Text(
                text = "${difficultyLabelFor(offer.difficulty)}, salary ${formatSalaryShort(offer.salaryAnnualUsd)}",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ContinueGameCard(
    save: GameSaveEntity,
    onContinue: () -> Unit,
    onResign: () -> Unit
) {
    var showResignConfirm by remember { mutableStateOf(false) }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = Color(0xFF0D1014),
            title = {
                Text(
                    text = "Resign from ${save.gameName}?",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Your current game progress will end, while your personal earnings will be retained.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResignConfirm = false
                        onResign()
                    }
                ) {
                    Text(
                        text = "Resign",
                        color = ErrorRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) {
                    Text(
                        text = "Cancel",
                        color = TextPrimary
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B140E))
            .border(1.5.dp, BrandGreen, RoundedCornerShape(14.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Active game in progress",
            color = BrandGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${save.dateLabel} · Week ${save.currentWeekIndex}",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = save.gameName,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Fund ${GameViewModel.formatMillions(save.fundValueUsd)} · Confidence ${save.boardConfidence}/100",
            color = TextSecondary,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGreen,
                    contentColor = GreenOnPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Text(
                    text = "Continue",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(onClick = { showResignConfirm = true }) {
                Text(
                    text = "Resign",
                    color = ErrorRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun GlobalRankingCard(
    leaderboard: List<LeaderboardEntry>,
    currentUserId: String?,
    fallbackPlayerName: String,
    fallbackEarningsUsd: Double
) {
    val visibleLeaderboard = leaderboard.filterNot {
        com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(it.userId, it.playerName)
    }
    val entries = if (visibleLeaderboard.isNotEmpty()) {
        visibleLeaderboard
    } else if (currentUserId != null && !com.hos.games.fundmanager.data.repository.AuthRepository.isTestUser(currentUserId, fallbackPlayerName)) {
        listOf(
            LeaderboardEntry(
                userId = currentUserId,
                playerName = fallbackPlayerName,
                careerEarningsUsd = fallbackEarningsUsd,
                currentGameName = "",
                currentTurns = 0
            )
        )
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0D1014))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
            .padding(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Global ranking",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Top earners",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Text(
                text = "Syncing leaderboard...",
                color = TextSecondary,
                fontSize = 13.sp
            )
        } else {
            entries.take(10).forEachIndexed { idx, entry ->
                val isMe = currentUserId != null && entry.userId == currentUserId
                val rankColor = when (idx) {
                    0 -> BrandGreen
                    1, 2 -> AmberWarning
                    else -> TextSecondary
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            color = rankColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(34.dp)
                        )
                        Column {
                            Text(
                                text = if (isMe) "${entry.playerName} (You)" else entry.playerName,
                                color = if (isMe) BrandGreen else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium
                            )
                            if (entry.currentGameName.isNotEmpty()) {
                                Text(
                                    text = "${entry.currentGameName} · ${entry.currentTurns}w",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    Text(
                        text = GameViewModel.formatCurrency(entry.careerEarningsUsd),
                        color = if (idx == 0 || isMe) BrandGreen else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedOfferCard(
    offer: JobOfferEntity,
    blockedByActiveGame: Boolean = false,
    blockedByDec2026: Boolean = false,
    onClick: () -> Unit
) {
    val mutedText = Color(0xFF9EA4AE)
    val mutedSubtle = Color(0xFF7B818B)
    val dashColor = Color(0xFF3A3F47)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A0C0E))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = 14.dp.toPx()
            drawRoundRect(
                color = dashColor,
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = offer.shortName,
                    color = mutedText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Locked",
                        tint = AmberWarning,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            blockedByDec2026 -> "Unavailable · Dec 2026"
                            blockedByActiveGame -> "Finish current job"
                            else -> "Needs ${offer.unlockStarsRequired} stars"
                        },
                        color = AmberWarning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatFundSize(offer.fundSizeUsd),
                    color = mutedText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${offer.targetAnnualReturnPct.toInt()}% a year, ${offer.termYears} yrs",
                    color = mutedText,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${difficultyLabelFor(offer.difficulty)}, salary ${formatSalaryShort(offer.salaryAnnualUsd)}",
                color = mutedSubtle,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
internal fun RiskSegmentBar(activeSegments: Int, activeColor: Color, maxSegments: Int = 4) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 1..maxSegments) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (i <= activeSegments) activeColor else Color(0xFF3A3F47))
            )
        }
    }
}

private fun formatCompactEarnings(usd: Double): String = when {
    usd >= 1_000_000.0 -> String.format(java.util.Locale.US, "$%.1fM", usd / 1_000_000.0)
    usd >= 1_000.0 -> String.format(java.util.Locale.US, "$%.0fK", usd / 1_000.0)
    else -> String.format(java.util.Locale.US, "$%.0f", usd)
}

internal fun difficultyColorFor(difficulty: String): Color = when (difficulty.uppercase()) {
    "EASY" -> BrandGreen
    "MEDIUM" -> AmberWarning
    else -> ErrorRed
}

internal fun difficultySegmentsFor(difficulty: String): Int = when (difficulty.uppercase()) {
    "EASY" -> 1
    "MEDIUM" -> 2
    else -> 3
}

internal fun difficultyLabelFor(difficulty: String): String = when (difficulty.uppercase()) {
    "EASY" -> "Easy"
    "MEDIUM" -> "Medium"
    else -> "Hard"
}

internal fun riskColorFor(riskAppetite: String): Color = when (riskAppetite) {
    "LOW" -> BrandGreen
    "MODERATE" -> Color(0xFF2CD5DF)
    "MODERATELY_HIGH" -> AmberWarning
    else -> Color(0xFFFF5A5F)
}

internal fun riskSegmentsFor(riskAppetite: String): Int = when (riskAppetite) {
    "LOW" -> 1
    "MODERATE" -> 2
    "MODERATELY_HIGH" -> 3
    else -> 4
}

internal fun riskLabelFor(riskAppetite: String): String = when (riskAppetite) {
    "LOW" -> "Low risk"
    "MODERATE" -> "Moderate risk"
    "MODERATELY_HIGH" -> "Mod. high risk"
    else -> "High risk"
}

internal fun formatFundSize(usd: Long): String = when {
    usd >= 1_000_000_000L -> "$${usd / 1_000_000_000L}B"
    else -> "$${usd / 1_000_000L}M"
}

internal fun formatSalaryShort(usd: Long): String = "$${usd / 1_000L}K"
