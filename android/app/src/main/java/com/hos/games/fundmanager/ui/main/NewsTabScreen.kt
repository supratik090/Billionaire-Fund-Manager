package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun NewsTabScreen(
    gameViewModel: GameViewModel,
    onExitToOffers: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        NewsSectionContent(gameViewModel = gameViewModel)
    }
}

@Composable
fun NewsSectionContent(
    gameViewModel: GameViewModel
) {
    val marketChips = listOf(
        "S&P 500" to "+29%",
        "Nifty 50" to "+12%",
        "Bitcoin" to "+92%"
    )
    val liveNews = gameViewModel.currentWeekNews()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "News",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            marketChips.forEach { (name, pct) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0C0E12))
                        .border(1.dp, Color(0xFF282E38), RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)) {
                                append("$name ")
                            }
                            withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) {
                                append(pct)
                            }
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "2019 market returns",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (liveNews.isEmpty()) {
            Text(
                text = "No market headlines for this week.",
                color = TextSecondary,
                fontSize = 14.sp
            )
        } else {
            liveNews.forEachIndexed { idx, item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "${item.country} • ${item.category} • ${item.monthLabel}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.headline,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Watch: ${item.watch}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                if (idx < liveNews.lastIndex) {
                    HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
                }
            }
        }
    }
}
