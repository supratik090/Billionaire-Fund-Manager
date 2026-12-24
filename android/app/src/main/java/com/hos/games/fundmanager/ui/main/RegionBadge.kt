package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun RegionBadge(
    country: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val code = when (country.uppercase()) {
        "US" -> "US"
        "UK" -> "UK"
        "INDIA" -> "IN"
        "CHINA" -> "CN"
        "GERMANY" -> "DE"
        "AUSTRALIA" -> "AU"
        "SINGAPORE" -> "SG"
        "CANADA" -> "CA"
        else -> null
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF171A20))
            .border(1.dp, Color(0xFF2B313B), CircleShape)
    ) {
        if (code != null) {
            Text(
                text = code,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = "Global",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
