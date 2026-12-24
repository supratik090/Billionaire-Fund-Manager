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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

    val filterChips: List<Pair<String, AssetClassType?>> = listOf(
        "All" to null,
        "Shares" to AssetClassType.SHARES,
        "Bonds" to AssetClassType.BONDS,
        "Property" to AssetClassType.PROPERTY,
        "Commodities" to AssetClassType.COMMODITIES,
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

    val filteredInstruments = gameViewModel.instruments.filter { inst ->
        val matchesClass = selectedFilter == null || inst.assetClass == selectedFilter
        val matchesCountry = selectedCountry == null || inst.country.equals(selectedCountry, ignoreCase = true)
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            inst.name.lowercase().contains(q) ||
            inst.ticker.lowercase().contains(q) ||
            inst.country.lowercase().contains(q)
        matchesClass && matchesCountry && matchesQuery
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // Persistent Office Header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = offer?.officeName ?: "Family Office",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171A20))
                        .border(1.dp, Color(0xFF282D36), CircleShape)
                        .clickable(onClick = onExitToOffers)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                        contentDescription = "Exit to job offers",
                        tint = TextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = gameViewModel.currentFullDateLabel(),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val isLowConf = gameViewModel.boardConfidence < 50
                    Text(
                        text = buildAnnotatedString {
                            append("Board confidence ")
                            withStyle(
                                SpanStyle(
                                    color = if (isLowConf) ErrorRed else AmberWarning,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append("${gameViewModel.boardConfidence}/100")
                            }
                            if (isLowConf) {
                                withStyle(SpanStyle(color = ErrorRed, fontWeight = FontWeight.SemiBold)) {
                                    append(" · Low confidence")
                                }
                            }
                        },
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
                Button(
                    onClick = { gameViewModel.advanceOneWeek() },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGreen,
                        contentColor = GreenOnPrimary
                    )
                ) {
                    Text(
                        text = "Next",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = DarkDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Pending Orders Header
        item {
            Text(
                text = "Pending orders (${pending.size})",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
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
            items(pending, key = { it.id }) { order ->
                PendingOrderCard(
                    order = order,
                    onEdit = { onEditPendingOrder(order) },
                    onCancel = { gameViewModel.cancelPendingOrder(order.id) }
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filterChips.forEach { (label, cls) ->
                    val selected = selectedFilter == cls
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.White else Color(0xFF2C313A),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedFilter = cls }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Country",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                countryChips.forEach { (label, code) ->
                    val selected = selectedCountry == code
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.White else Color(0xFF2C313A),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedCountry = code }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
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
            items(filteredInstruments, key = { it.id }) { inst ->
                val price = gameViewModel.currentPriceFor(inst.id)
                val held = gameViewModel.holdingFor(inst.id)?.units ?: 0L
                NewOrderAssetRow(
                    instrument = inst,
                    priceUsd = price,
                    heldUnits = held,
                    onRowClick = { onAssetClick(inst) },
                    onTradeClick = { onTradeClick(inst) }
                )
            }
        }
    }
}

@Composable
private fun PendingOrderCard(
    order: PendingOrder,
    onEdit: () -> Unit,
    onCancel: () -> Unit
) {
    val shortPurple = Color(0xFFB378FF)
    val titleColor = when (order.type) {
        TradeType.BUY -> BrandGreen
        TradeType.SELL -> ErrorRed
        TradeType.SHORT -> shortPurple
    }
    val verb = when (order.type) {
        TradeType.BUY -> "Buy"
        TradeType.SELL -> "Sell"
        TradeType.SHORT -> "Short"
    }
    val estTotal = order.units * order.estimatedPriceUsd

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF111317))
            .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        RegionBadge(country = order.instrument.country, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$verb ${order.instrument.name}",
                color = titleColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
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
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (order.remainingWeeks > 1) {
                    "Settles in ${order.remainingWeeks} weeks"
                } else {
                    "Runs next week"
                },
                color = AmberWarning,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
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

@Composable
private fun NewOrderAssetRow(
    instrument: MarketInstrument,
    priceUsd: Double,
    heldUnits: Long,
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
                    text = instrument.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val sub = if (instrument.assetClass == AssetClassType.PROPERTY) {
                    val valLabel = GameViewModel.formatCurrency(priceUsd)
                    val rentLabel = GameViewModel.formatCurrency(instrument.annualRentUsd)
                    val base = "${instrument.sector} • Value $valLabel • Rent $rentLabel/yr"
                    if (heldUnits > 0L) "$base • Owned" else base
                } else {
                    val priceLabel = String.format(Locale.US, "$%,.0f", priceUsd)
                    if (heldUnits > 0L) {
                        String.format(Locale.US, "%s • you hold %,d", priceLabel, heldUnits)
                    } else {
                        priceLabel
                    }
                }
                Text(
                    text = sub,
                    color = TextSecondary,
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
