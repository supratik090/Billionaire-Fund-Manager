package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.DarkDivider
import com.hos.games.fundmanager.ui.theme.ErrorRed
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun ResearchTabScreen(
    gameViewModel: GameViewModel,
    onAssetClick: (MarketInstrument) -> Unit,
    onRecommendationAction: (MarketInstrument, TradeType, Long, String?) -> Unit,
    onExitToOffers: () -> Unit,
    onManageTeam: () -> Unit
) {
    var selectedAssetFilter by remember { mutableStateOf<AssetClassType?>(null) }
    var selectedCountryFilter by remember { mutableStateOf<String?>(null) }

    val recs = gameViewModel.researchRecommendations
    val availableClasses = remember(recs) {
        recs.map { it.instrument.assetClass }.distinct()
    }
    val availableCountries = remember(recs) {
        recs.map { it.instrument.country }.distinct().sorted()
    }
    if (selectedAssetFilter != null && selectedAssetFilter !in availableClasses) {
        selectedAssetFilter = null
    }
    if (selectedCountryFilter != null && selectedCountryFilter !in availableCountries) {
        selectedCountryFilter = null
    }
    val filteredRecs = remember(recs, selectedAssetFilter, selectedCountryFilter) {
        recs.filter { rec ->
            (selectedAssetFilter == null || rec.instrument.assetClass == selectedAssetFilter) &&
                (selectedCountryFilter == null || rec.instrument.country.equals(selectedCountryFilter, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // 1. Recommendations Section
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Research",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            TeamRatingStars(level = gameViewModel.researchLevel)
        }
        val isPost2026 = gameViewModel.currentWeekIndex > 364
        var selectedSubTab by remember { mutableStateOf(0) } // 0 = Recommendations, 1 = News
        if (isPost2026 && selectedSubTab == 1) {
            selectedSubTab = 0
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("Recommendations", "News").forEachIndexed { idx, title ->
                val isNewsDisabled = idx == 1 && isPost2026
                val active = selectedSubTab == idx && !isNewsDisabled
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) BrandGreen else Color(0xFF14171D))
                        .border(
                            1.dp,
                            if (active) BrandGreen else Color(0xFF232832),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = !isNewsDisabled) { selectedSubTab = idx }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = title,
                        color = when {
                            isNewsDisabled -> TextSecondary.copy(alpha = 0.4f)
                            active -> GreenOnPrimary
                            else -> TextPrimary
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (selectedSubTab == 1 && !isPost2026) {
            NewsSectionContent(gameViewModel = gameViewModel)
            Spacer(modifier = Modifier.height(20.dp))
        } else {
            HorizonSelectorRow(
                horizons = gameViewModel.availableHorizonsForLevel(gameViewModel.researchLevel),
                selectedWeeks = gameViewModel.selectedResearchHorizonWeeks,
                onSelect = { gameViewModel.setResearchHorizonWeeks(it) }
            )
            Spacer(modifier = Modifier.height(12.dp))
        var showClassDropdown by remember { mutableStateOf(false) }
        var showCountryDropdown by remember { mutableStateOf(false) }
        val selectedClassLabel = selectedAssetFilter?.label ?: "All assets"
        val selectedCountryLabel = selectedCountryFilter?.let { code ->
            when (code.uppercase()) {
                "US" -> "US"
                "UK" -> "UK"
                else -> code.lowercase().replaceFirstChar { it.uppercase() }
            }
        } ?: "All countries"

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Asset class", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111419))
                            .border(1.dp, Color(0xFF222730), RoundedCornerShape(12.dp))
                            .clickable { showClassDropdown = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = selectedClassLabel,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Select asset class",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showClassDropdown,
                        onDismissRequest = { showClassDropdown = false },
                        containerColor = Color(0xFF16191F)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "All assets",
                                    color = if (selectedAssetFilter == null) BrandGreen else TextPrimary,
                                    fontWeight = if (selectedAssetFilter == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                selectedAssetFilter = null
                                showClassDropdown = false
                            }
                        )
                        availableClasses.forEach { cls ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cls.label,
                                        color = if (selectedAssetFilter == cls) BrandGreen else TextPrimary,
                                        fontWeight = if (selectedAssetFilter == cls) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedAssetFilter = cls
                                    showClassDropdown = false
                                }
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Country", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111419))
                            .border(1.dp, Color(0xFF222730), RoundedCornerShape(12.dp))
                            .clickable { showCountryDropdown = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = selectedCountryLabel,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Select country",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showCountryDropdown,
                        onDismissRequest = { showCountryDropdown = false },
                        containerColor = Color(0xFF16191F)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "All countries",
                                    color = if (selectedCountryFilter == null) BrandGreen else TextPrimary,
                                    fontWeight = if (selectedCountryFilter == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                selectedCountryFilter = null
                                showCountryDropdown = false
                            }
                        )
                        availableCountries.forEach { code ->
                            val cLabel = when (code.uppercase()) {
                                "US" -> "US"
                                "UK" -> "UK"
                                else -> code.lowercase().replaceFirstChar { it.uppercase() }
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cLabel,
                                        color = if (selectedCountryFilter == code) BrandGreen else TextPrimary,
                                        fontWeight = if (selectedCountryFilter == code) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedCountryFilter = code
                                    showCountryDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (filteredRecs.isEmpty()) {
            Text(
                text = if (recs.isEmpty()) {
                    "All recommendations for this turn have been acted on. Advance to next week for fresh insights."
                } else {
                    "No ${selectedAssetFilter?.label ?: ""} recommendations meet the profit & risk threshold this week."
                },
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        var selectedRecommendation by remember { mutableStateOf<ResearchRecommendation?>(null) }
        filteredRecs.forEach { rec ->
            val verb = when (rec.tradeType) {
                TradeType.BUY -> "Buy"
                TradeType.SELL -> "Sell"
                TradeType.SHORT -> "Short"
            }
            val btnBg = when (rec.tradeType) {
                TradeType.BUY -> BrandGreen
                TradeType.SELL -> ErrorRed
                TradeType.SHORT -> Color(0xFFA855F7)
            }
            val btnFg = if (rec.tradeType == TradeType.BUY) GreenOnPrimary else Color.White

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRecommendation = rec }
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = rec.headerTag,
                        color = BrandGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!rec.advisorInitials.isNullOrBlank()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF171C24))
                                .border(1.dp, Color(0xFF2B323E), RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = rec.advisorInitials,
                                color = TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RegionBadge(country = rec.instrument.country, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (rec.instrument.assetClass == AssetClassType.PROPERTY) {
                                "$verb • ${rec.instrument.name}"
                            } else {
                                String.format(
                                    Locale.US,
                                    "%s %,d units • %s",
                                    verb,
                                    rec.suggestedUnits,
                                    rec.instrument.name
                                )
                            },
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val isLowRecConf = rec.confidencePct < 70
                        Text(
                            text = if (isLowRecConf) "Confidence ${rec.confidencePct}% · Low" else "Confidence ${rec.confidencePct}%",
                            color = if (isLowRecConf) AmberWarning else TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(btnBg)
                            .clickable {
                                onRecommendationAction(rec.instrument, rec.tradeType, rec.suggestedUnits, rec.advisorEmployeeId)
                            }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = verb,
                            color = btnFg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = rec.rationale,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = rec.riskNote,
                    color = AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${rec.theoryTitle} • Tap to read forecast",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
        }

        val detailRec = selectedRecommendation
        if (detailRec != null) {
            RecommendationTheoryModal(
                rec = detailRec,
                onDismiss = { selectedRecommendation = null },
                onShowDetails = {
                    selectedRecommendation = null
                    onAssetClick(detailRec.instrument)
                },
                onAction = {
                    selectedRecommendation = null
                    onRecommendationAction(detailRec.instrument, detailRec.tradeType, detailRec.suggestedUnits, detailRec.advisorEmployeeId)
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 2. Research Team Level + Manage Team Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1014))
                .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Research team • Level ${gameViewModel.researchLevel} / 5",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                TeamRatingStars(level = gameViewModel.researchLevel)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val lookahead = gameViewModel.lookaheadWeeksForLevel(gameViewModel.researchLevel)
                val levelDesc = "Max lookahead: ${lookahead}w • Level ${gameViewModel.researchLevel} of 5"
                Text(
                    text = levelDesc,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BrandGreen)
                        .clickable { onManageTeam() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Manage team →",
                        color = GreenOnPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecommendationTheoryModal(
    rec: ResearchRecommendation,
    onDismiss: () -> Unit,
    onShowDetails: () -> Unit,
    onAction: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val verb = when (rec.tradeType) {
        TradeType.BUY -> "Buy"
        TradeType.SELL -> "Sell"
        TradeType.SHORT -> "Short"
    }
    val btnBg = when (rec.tradeType) {
        TradeType.BUY -> BrandGreen
        TradeType.SELL -> ErrorRed
        TradeType.SHORT -> Color(0xFFA855F7)
    }
    val btnFg = if (rec.tradeType == TradeType.BUY) GreenOnPrimary else Color.White

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111317),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RegionBadge(country = rec.instrument.country, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rec.headerTag,
                        color = BrandGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = rec.instrument.name,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = rec.theoryTitle,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = rec.detailedExplanation.ifBlank { rec.rationale },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Forecast confidence: ${rec.confidencePct}%",
                    color = BrandGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = rec.riskNote,
                    color = AmberWarning,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onShowDetails,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFF2B313B)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(
                    text = "Show details",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnFg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Place $verb order",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Close",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
