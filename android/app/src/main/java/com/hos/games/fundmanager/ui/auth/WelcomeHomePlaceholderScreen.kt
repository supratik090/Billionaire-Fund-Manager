package com.hos.games.fundmanager.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun WelcomeHomePlaceholderScreen(
    playerName: String,
    userId: String,
    onLogout: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .padding(24.dp)
    ) {
        Text(
            text = "Welcome, $playerName",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Profile ID: $userId",
            color = BrandGreen,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Job Offers & Board Dashboard will connect here next.",
            color = TextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(28.dp))
        GreenTextLink(text = "Log out", onClick = onLogout)
    }
}
