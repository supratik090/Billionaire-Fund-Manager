package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hos.games.fundmanager.R
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

private val ChairmanGold = Color(0xFFE5C158)

@Composable
fun EndOfGameDialog(
    state: GameEndState,
    onReturnToJobOffers: () -> Unit,
    onViewFinalPortfolio: () -> Unit
) {
    if (!state.isFired) {
        ChairmanEndOfGameDialog(
            state = state,
            onNavigateToJobOffers = onReturnToJobOffers
        )
        return
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, ErrorRed.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 26.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ErrorRed)
            ) {
                Text(
                    text = "!",
                    color = Color.Black,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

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

            Spacer(modifier = Modifier.height(20.dp))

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

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)

            EndSummaryRow(label = "You lasted", value = "${state.monthsServed} months")
            EndSummaryRow(label = "Period", value = state.periodLabel)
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
        }
    }
}

@Composable
private fun ChairmanEndOfGameDialog(
    state: GameEndState,
    onNavigateToJobOffers: () -> Unit
) {
    var showCareerTab by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                    modifier = Modifier.size(66.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "December 2026",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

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

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "You have now been promoted to Chairman of the fund.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { showCareerTab = true },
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

                TextButton(onClick = onNavigateToJobOffers) {
                    Text(
                        text = "Play again",
                        color = TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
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
