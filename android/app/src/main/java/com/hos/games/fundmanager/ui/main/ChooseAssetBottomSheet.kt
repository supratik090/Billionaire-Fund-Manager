package com.hos.games.fundmanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.data.repository.MarketInstrument
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPlaceholder
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseAssetBottomSheet(
    gameViewModel: GameViewModel,
    onDismiss: () -> Unit,
    onSelectInstrument: (MarketInstrument) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf<AssetClassType?>(null) }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var selectedOptType by remember { mutableStateOf(OptionType.CALL) }
    var selectedOptStrikeOffset by remember { mutableStateOf(0) }
    var selectedOptExpiry by remember { mutableStateOf(10) }

    val classChips: List<Pair<String, AssetClassType?>> = listOf(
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
        "Singapore" to "SINGAPORE",
        "Global" to "GLOBAL"
    )

    val basePool = if (selectedClass == AssetClassType.OPTIONS) {
        gameViewModel.optionEligibleUnderlyings()
    } else {
        gameViewModel.instruments
    }
    val filtered = basePool
        .filter { inst ->
            val matchesClass = selectedClass == null || selectedClass == AssetClassType.OPTIONS || inst.assetClass == selectedClass
            val matchesCountry = selectedCountry == null || inst.country.equals(selectedCountry, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inst.name.lowercase().contains(q) ||
                inst.ticker.lowercase().contains(q) ||
                inst.country.lowercase().contains(q)
            matchesClass && matchesCountry && matchesQuery
        }
        .sortedWith(
            compareByDescending<MarketInstrument> { gameViewModel.holdingFor(it.id)?.units ?: 0L }
                .thenBy { it.name }
        )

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
                .heightIn(max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Choose an asset",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF23272F))
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Search on top
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF2C2C2E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search assets",
                        color = TextPlaceholder,
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(BrandGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Asset class filter
            Text(
                text = "Asset class",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                classChips.forEach { (label, cls) ->
                    val selected = selectedClass == cls
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.White else Color(0xFF2C313A),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedClass = cls }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) PureBlack else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Region filter
            Text(
                text = "Region",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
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
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) PureBlack else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedClass == AssetClassType.OPTIONS) {
                OptionContractSelectorRow(
                    selectedType = selectedOptType,
                    onSelectType = { selectedOptType = it },
                    selectedStrikeOffset = selectedOptStrikeOffset,
                    onSelectStrikeOffset = { selectedOptStrikeOffset = it },
                    selectedExpiryWeeks = selectedOptExpiry,
                    onSelectExpiryWeeks = { selectedOptExpiry = it }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "No matching assets found.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filtered, key = { it.id }) { rawInst ->
                        val inst = if (selectedClass == AssetClassType.OPTIONS) {
                            gameViewModel.buildOptionInstrument(rawInst, selectedOptType, selectedOptStrikeOffset, selectedOptExpiry)
                        } else {
                            rawInst
                        }
                        val price = gameViewModel.currentPriceFor(inst.id)
                        val holding = gameViewModel.holdingFor(inst.id)
                        val held = holding?.units ?: 0L
                        val isShort = holding?.isShort == true
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectInstrument(inst) }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                RegionBadge(country = inst.country, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isShort && held > 0L) "${inst.name} (Short)" else inst.name,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (held > 0L) {
                                            if (isShort) {
                                                String.format(Locale.US, "$%,.2f • short %,d", price, held)
                                            } else {
                                                String.format(Locale.US, "$%,.2f • you hold %,d", price, held)
                                            }
                                        } else {
                                            String.format(Locale.US, "$%,.2f", price)
                                        },
                                        color = if (isShort && held > 0L) Color(0xFFB378FF) else TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OptionContractSelectorRow(
    selectedType: OptionType,
    onSelectType: (OptionType) -> Unit,
    selectedStrikeOffset: Int,
    onSelectStrikeOffset: (Int) -> Unit,
    selectedExpiryWeeks: Int,
    onSelectExpiryWeeks: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            OptionType.entries.forEach { t ->
                val sel = selectedType == t
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) BrandGreen else Color(0xFF171A20))
                        .clickable { onSelectType(t) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = t.label,
                        color = if (sel) PureBlack else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            OptionPricingEngine.EXPIRY_OPTIONS_WEEKS.forEach { w ->
                val sel = selectedExpiryWeeks == w
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) Color.White else Color(0xFF171A20))
                        .clickable { onSelectExpiryWeeks(w) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${w}w",
                        color = if (sel) PureBlack else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            OptionPricingEngine.STRIKE_OFFSETS_PCT.forEach { offset ->
                val sel = selectedStrikeOffset == offset
                val label = if (offset == 0) "ATM (0%)" else String.format(Locale.US, "%+d%%", offset)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) Color.White else Color(0xFF171A20))
                        .clickable { onSelectStrikeOffset(offset) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        color = if (sel) PureBlack else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
