package com.hos.games.fundmanager.ui.offers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.local.JobOfferEntity
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.components.PrimaryGreenButton
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun JobOfferDetailScreen(
    offer: JobOfferEntity,
    playerStars: Int,
    onBack: () -> Unit,
    onAcceptOffer: (JobOfferEntity) -> Unit
) {
    val isUnlocked = playerStars >= offer.unlockStarsRequired
    val riskColor = riskColorFor(offer.riskAppetite)
    val riskSegments = riskSegmentsFor(offer.riskAppetite)

    val yearOneExampleBonusUsd = (offer.fundSizeUsd * 0.04 * (offer.bonusRatePct / 100.0)).toLong()
    val bonusExampleText = if (yearOneExampleBonusUsd >= 1_000_000L) {
        "$${String.format("%.1f", yearOneExampleBonusUsd / 1_000_000.0)}M"
    } else {
        "$${yearOneExampleBonusUsd / 1_000L}K"
    }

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
                text = "Risk appetite: ${riskLabelFor(offer.riskAppetite).removeSuffix(" risk")}",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            RiskSegmentBar(activeSegments = riskSegments, activeColor = riskColor)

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
            text = "Board review every 6 months. Unfinished orders can end your contract.",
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
                onClick = { onAcceptOffer(offer) }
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
