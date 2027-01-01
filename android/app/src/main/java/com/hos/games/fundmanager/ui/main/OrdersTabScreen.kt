package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import com.hos.games.fundmanager.ui.theme.TextPlaceholder
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersTabScreen(
    gameViewModel: GameViewModel,
    onTradeClick: (MarketInstrument) -> Unit,
    onEditPendingOrder: (PendingOrder) -> Unit,
    onAssetClick: (MarketInstrument) -> Unit,
    onExitToOffers: () -> Unit
) {
    val offer = gameViewModel.activeOffer
    val pending = gameViewModel.pendingOrders
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<AssetClassType?>(null) }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var completedFilter by remember { mutableStateOf<AssetClassType?>(null) }
    var selectedOptType by remember { mutableStateOf(OptionType.CALL) }
    var selectedOptStrikeOffset by remember { mutableStateOf(0) }
    var selectedOptExpiry by remember { mutableStateOf(10) }

    val filterChips: List<Pair<String, AssetClassType?>> = listOf(
        "All" to null,
        "Shares" to AssetClassType.SHARES,
        "Bonds" to AssetClassType.BONDS,
        "Property" to AssetClassType.PROPERTY,
        "Commodities" to AssetClassType.COMMODITIES,
        "Options" to AssetClassType.OPTIONS,
        "Crypto" to AssetClassType.CRYPTO,
        "FX" to AssetClassType.FX,
        "Business" to AssetClassType.BUSINESS,
        "Startups" to AssetClassType.STARTUPS
    )

    val countryChips: List<Pair<String, String?>> = listOf(
        "All" to null,
        "US" to "US",
        "UK" to "UK",
        "China" to "CHINA",
        "India" to "INDIA",
        "Germany" to "GERMANY",
        "Australia" to "AUSTRALIA",
        "Singapore" to "SINGAPORE"
    )

    val baseOrderPool = if (selectedFilter == AssetClassType.OPTIONS) {
        gameViewModel.optionEligibleUnderlyings()
    } else {
        gameViewModel.instruments
    }
    val filteredInstruments = baseOrderPool.filter { inst ->
        val matchesClass = selectedFilter == null || selectedFilter == AssetClassType.OPTIONS || inst.assetClass == selectedFilter
        val matchesCountry = selectedCountry == null || inst.country.equals(selectedCountry, ignoreCase = true)
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            inst.name.lowercase().contains(q) ||
            inst.ticker.lowercase().contains(q) ||
            inst.country.lowercase().contains(q)
        matchesClass && matchesCountry && matchesQuery
    }

    val completedTrades = gameViewModel.trades
        .filter { trade ->
            val inst = gameViewModel.instruments.firstOrNull { it.id == trade.instrumentId }
            completedFilter == null || inst?.assetClass == completedFilter
        }
        .sortedBy { it.weekIndex }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // Pending Orders Header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Pending orders (${pending.size})",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cash: ${GameViewModel.formatCurrency(gameViewModel.cashUsd)}",
                    color = BrandGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (pending.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "No pending orders. Tap Trade on any asset below to place an order for next week.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        } else {
            val pendingSummary = gameViewModel.pendingOrdersSummary()
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(text = "Sell", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = if (pendingSummary.totalSellUsd > 0.0) {
                                "+${GameViewModel.formatCurrency(pendingSummary.totalSellUsd)}"
                            } else {
                                "$0"
                            },
                            color = if (pendingSummary.totalSellUsd > 0.0) BrandGreen else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "Buy", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = if (pendingSummary.totalBuyUsd > 0.0) {
                                "-${GameViewModel.formatCurrency(pendingSummary.totalBuyUsd)}"
                            } else {
                                "$0"
                            },
                            color = if (pendingSummary.totalBuyUsd > 0.0) ErrorRed else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Cash left", color = TextSecondary, fontSize = 11.sp)
                        val cashLeft = gameViewModel.cashUsd + pendingSummary.netUsd
                        val leftSign = if (cashLeft < 0.0) "-" else ""
                        val leftFormatted = GameViewModel.formatCurrency(kotlin.math.abs(cashLeft))
                        Text(
                            text = "$leftSign$leftFormatted",
                            color = if (cashLeft >= 0.0) BrandGreen else ErrorRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            val pendingDisplay = gameViewModel.orderedPendingOrdersWithFunding()
            items(pendingDisplay, key = { it.order.id }) { item ->
                PendingOrderCard(
                    order = item.order,
                    hasInsufficientFunds = item.hasInsufficientFunds,
                    onEdit = { onEditPendingOrder(item.order) },
                    onCancel = { gameViewModel.cancelPendingOrder(item.order.id) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            item { Spacer(modifier = Modifier.height(10.dp)) }
        }

        // New Order Header + Search + Filter Chips
        item {
            Text(
                text = "New order",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF2C2C2E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search assets",
                        color = TextPlaceholder,
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(BrandGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            var showClassDropdown by remember { mutableStateOf(false) }
            var showCountryDropdown by remember { mutableStateOf(false) }
            val selectedClassLabel = if (selectedFilter == null) {
                "All assets"
            } else {
                filterChips.firstOrNull { it.second == selectedFilter }?.first ?: "All assets"
            }
            val selectedCountryLabel = if (selectedCountry == null) {
                "All countries"
            } else {
                countryChips.firstOrNull { it.second == selectedCountry }?.first ?: "All countries"
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Asset class",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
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
                            filterChips.forEach { (label, cls) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (cls == null) "All assets" else label,
                                            color = if (selectedFilter == cls) BrandGreen else TextPrimary,
                                            fontWeight = if (selectedFilter == cls) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedFilter = cls
                                        showClassDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Country",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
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
                            countryChips.forEach { (label, code) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (code == null) "All countries" else label,
                                            color = if (selectedCountry == code) BrandGreen else TextPrimary,
                                            fontWeight = if (selectedCountry == code) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedCountry = code
                                        showCountryDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        if (selectedFilter == AssetClassType.OPTIONS) {
            item {
                OptionsFilterCard(
                    selectedType = selectedOptType,
                    onSelectType = { selectedOptType = it },
                    selectedStrikeOffset = selectedOptStrikeOffset,
                    onSelectStrikeOffset = { selectedOptStrikeOffset = it },
                    selectedExpiryWeeks = selectedOptExpiry,
                    onSelectExpiryWeeks = { selectedOptExpiry = it }
                )
                Spacer(modifier = Modifier.height(10.dp))
                val strikeSummary = if (selectedOptStrikeOffset == 0) {
                    "at the money"
                } else {
                    String.format(Locale.US, "%+d%% strike", selectedOptStrikeOffset)
                }
                Text(
                    text = "${selectedOptType.label} options · $selectedOptExpiry weeks · $strikeSummary",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (filteredInstruments.isEmpty()) {
            item {
                Text(
                    text = "No matching assets in this category yet.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        } else {
            items(filteredInstruments, key = { it.id }) { rawInst ->
                val inst = if (selectedFilter == AssetClassType.OPTIONS) {
                    gameViewModel.buildOptionInstrument(rawInst, selectedOptType, selectedOptStrikeOffset, selectedOptExpiry)
                } else {
                    rawInst
                }
                val price = gameViewModel.currentPriceFor(inst.id)
                val holding = gameViewModel.holdingFor(inst.id)
                val held = holding?.units ?: 0L
                val isShort = holding?.isShort == true
                NewOrderAssetRow(
                    instrument = inst,
                    priceUsd = price,
                    heldUnits = held,
                    isShort = isShort,
                    onRowClick = { onAssetClick(inst) },
                    onTradeClick = { onTradeClick(inst) }
                )
            }
        }

        // Completed Orders Section (ascending order by date)
        item {
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = "Completed orders (${completedTrades.size})",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filterChips.forEach { (label, cls) ->
                    val selected = completedFilter == cls
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.White else Color(0xFF2C313A),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { completedFilter = cls }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) PureBlack else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (completedTrades.isEmpty()) {
            item {
                Text(
                    text = if (completedFilter == null) {
                        "No completed orders yet."
                    } else {
                        "No completed orders in this asset class."
                    },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(completedTrades) { trade ->
                val inst = gameViewModel.instruments.firstOrNull { it.id == trade.instrumentId }
                CompletedOrderRow(trade = trade, instrument = inst)
            }
        }
    }
}

@Composable
private fun PendingOrderCard(
    order: PendingOrder,
    hasInsufficientFunds: Boolean = false,
    onEdit: () -> Unit,
    onCancel: () -> Unit
) {
    val shortPurple = Color(0xFFB378FF)
    val titleColor = if (hasInsufficientFunds) {
        ErrorRed
    } else {
        when (order.type) {
            TradeType.BUY -> BrandGreen
            TradeType.SELL -> ErrorRed
            TradeType.SHORT -> shortPurple
        }
    }
    val verb = when (order.type) {
        TradeType.BUY -> "Buy"
        TradeType.SELL -> "Sell"
        TradeType.SHORT -> "Short"
    }
    val estTotal = order.units * order.estimatedPriceUsd
    val strike = if (hasInsufficientFunds) TextDecoration.LineThrough else TextDecoration.None

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF111317))
            .border(
                1.dp,
                if (hasInsufficientFunds) ErrorRed.copy(alpha = 0.7f) else Color(0xFF1F242B),
                RoundedCornerShape(14.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            RegionBadge(country = order.instrument.country, size = 38.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$verb ${order.instrument.name}",
                    color = titleColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = strike,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (order.isAutoGenerated) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BrandGreen.copy(alpha = 0.16f))
                            .border(1.dp, BrandGreen.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "AUTO",
                            color = BrandGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (order.instrument.assetClass == AssetClassType.PROPERTY) {
                    String.format(
                        Locale.US,
                        "Outright property • Value %s • Rent %s/yr",
                        GameViewModel.formatCurrency(estTotal),
                        GameViewModel.formatCurrency(order.instrument.annualRentUsd)
                    )
                } else {
                    String.format(
                        Locale.US,
                        "%,d units • Market $%,.2f • about %s",
                        order.units,
                        order.estimatedPriceUsd,
                        GameViewModel.formatCurrency(estTotal)
                    )
                },
                color = if (hasInsufficientFunds) ErrorRed.copy(alpha = 0.85f) else TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textDecoration = strike
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(
                        if (order.remainingWeeks > 1) {
                            "Settles in ${order.remainingWeeks} weeks"
                        } else {
                            "Runs next week"
                        }
                    )
                    if (order.exitTimelineWeeks != null) {
                        append(" • Exit tag: ${order.exitTimelineWeeks}w")
                    }
                },
                color = if (hasInsufficientFunds) ErrorRed else AmberWarning,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (hasInsufficientFunds) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "No funds available — won't execute unless financed by a sale",
                    color = ErrorRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF23272F))
                    .clickable(onClick = onEdit)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Edit",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF23272F))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Cancel",
                    color = ErrorRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        }
    }
}

@Composable
private fun NewOrderAssetRow(
    instrument: MarketInstrument,
    priceUsd: Double,
    heldUnits: Long,
    isShort: Boolean = false,
    onRowClick: () -> Unit,
    onTradeClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onRowClick)
                .padding(vertical = 12.dp)
        ) {
            RegionBadge(country = instrument.country, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isShort && heldUnits > 0L) "${instrument.name} (Short)" else instrument.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val sub = when (instrument.assetClass) {
                    AssetClassType.PROPERTY -> {
                        val valLabel = GameViewModel.formatCurrency(priceUsd)
                        val rentLabel = GameViewModel.formatCurrency(instrument.annualRentUsd)
                        val base = "${instrument.sector} • Value $valLabel • Rent $rentLabel/yr"
                        if (heldUnits > 0L) "$base • Owned" else base
                    }
                    AssetClassType.OPTIONS -> {
                        val premLabel = if (priceUsd >= 10.0) {
                            String.format(Locale.US, "Premium $%,.0f", priceUsd)
                        } else {
                            String.format(Locale.US, "Premium $%.2f", priceUsd)
                        }
                        if (heldUnits > 0L) String.format(Locale.US, "%s • you hold %,d", premLabel, heldUnits) else premLabel
                    }
                    else -> {
                        val priceLabel = String.format(Locale.US, "$%,.0f", priceUsd)
                        if (heldUnits > 0L) {
                            if (isShort) {
                                String.format(Locale.US, "%s • short %,d", priceLabel, heldUnits)
                            } else {
                                String.format(Locale.US, "%s • you hold %,d", priceLabel, heldUnits)
                            }
                        } else {
                            priceLabel
                        }
                    }
                }
                Text(
                    text = sub,
                    color = if (isShort && heldUnits > 0L) Color(0xFFB378FF) else TextSecondary,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BrandGreen)
                    .clickable(onClick = onTradeClick)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Trade",
                    color = GreenOnPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
    }
}

@Composable
private fun OptionsFilterCard(
    selectedType: OptionType,
    onSelectType: (OptionType) -> Unit,
    selectedStrikeOffset: Int,
    onSelectStrikeOffset: (Int) -> Unit,
    selectedExpiryWeeks: Int,
    onSelectExpiryWeeks: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111419))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(text = "Type", color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF060709))
                .padding(3.dp)
        ) {
            OptionType.entries.forEach { t ->
                val sel = selectedType == t
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) BrandGreen else Color.Transparent)
                        .clickable { onSelectType(t) }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = t.label,
                        color = if (sel) Color.Black else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Expires in (weeks)", color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF060709))
                .padding(3.dp)
        ) {
            OptionPricingEngine.EXPIRY_OPTIONS_WEEKS.forEach { w ->
                val sel = selectedExpiryWeeks == w
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color.White else Color.Transparent)
                        .clickable { onSelectExpiryWeeks(w) }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "$w",
                        color = if (sel) Color.Black else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Strike vs current price (ATM = same)", color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF060709))
                .padding(3.dp)
        ) {
            OptionPricingEngine.STRIKE_OFFSETS_PCT.forEach { offset ->
                val sel = selectedStrikeOffset == offset
                val label = if (offset == 0) "ATM" else String.format(Locale.US, "%+d%%", offset)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color.White else Color.Transparent)
                        .clickable { onSelectStrikeOffset(offset) }
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = label,
                        color = if (sel) Color.Black else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedOrderRow(
    trade: TradeRecord,
    instrument: MarketInstrument?
) {
    val shortPurple = Color(0xFFB378FF)
    val actionLabel = when (trade.type) {
        TradeType.BUY -> "Buy"
        TradeType.SELL -> "Sell"
        TradeType.SHORT -> "Short"
    }
    val actionColor = when (trade.type) {
        TradeType.BUY -> BrandGreen
        TradeType.SELL -> ErrorRed
        TradeType.SHORT -> shortPurple
    }
    val pnl = trade.realizedPnlUsd
    val pnlFormatted = when {
        pnl > 0.0 -> "+${GameViewModel.formatCurrency(pnl)}"
        pnl < 0.0 -> "-${GameViewModel.formatCurrency(-pnl)}"
        else -> "$0"
    }
    val pnlColor = when {
        pnl > 0.0 -> BrandGreen
        pnl < 0.0 -> ErrorRed
        else -> TextSecondary
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            RegionBadge(country = instrument?.country ?: "GLOBAL", size = 36.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = actionColor, fontWeight = FontWeight.Bold)) {
                            append(actionLabel)
                        }
                        append(" ")
                        append(instrument?.name ?: trade.instrumentId)
                    },
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "%s • %,d units @ $%,.2f",
                        trade.dateLabel,
                        trade.units,
                        trade.priceUsd
                    ),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Realized P&L",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = pnlFormatted,
                    color = pnlColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1A1E24), thickness = 1.dp)
    }
}

