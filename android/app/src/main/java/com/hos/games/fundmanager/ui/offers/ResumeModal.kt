package com.hos.games.fundmanager.ui.offers

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.hos.games.fundmanager.ui.main.CareerJobEntry
import com.hos.games.fundmanager.ui.main.GameViewModel
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeModal(
    playerName: String,
    stars: Int,
    careerWeekIndex: Int,
    currentMonthYear: String,
    hasActiveGame: Boolean,
    activeGameName: String?,
    careerHistory: List<CareerJobEntry>,
    skills: List<String>,
    boardMeetingsSurvived: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    val initials = playerName.trim().split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "FM" }

    val totalYears = (careerWeekIndex / 52.0).roundToInt()
    val jobsCount = careerHistory.size
    val avgReturnPct = if (careerHistory.isNotEmpty()) {
        careerHistory.map { it.annualReturnPct }.average()
    } else {
        0.0
    }

    val achievements = buildList {
        if (careerHistory.any { it.annualReturnPct >= it.targetReturnPct }) {
            add("🏆 Beat the annual return target")
        }
        if (careerHistory.any { it.worstFall6mPct <= it.maxFallLimitPct }) {
            add("🛡️ Stayed within the fall limit")
        }
        if (stars >= 1) {
            add("⭐ Earned ${if (stars == 1) "first star" else "$stars stars"}")
        }
        if (careerHistory.any { it.status == "Completed" }) {
            add("💼 Completed a full family office term")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Top bar: < Job offers   |   Share
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "‹ Job offers",
                    color = BrandGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0E1B12))
                        .border(1.dp, BrandGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable {
                            scope.launch {
                                val bmp = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                shareResumeBitmap(context, bmp, playerName)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share resume",
                        tint = BrandGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Share",
                        color = BrandGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Capturable Resume Content
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
                    .background(PureBlack)
                    .padding(vertical = 4.dp)
            ) {
                // Profile Header Card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(BrandGreen)
                    ) {
                        Text(
                            text = initials,
                            color = GreenOnPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = playerName,
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Fund Manager · ",
                                color = TextPrimary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "★ $stars ${if (stars == 1) "star" else "stars"}",
                                color = AmberWarning,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val statusLine = if (hasActiveGame && !activeGameName.isNullOrBlank()) {
                            "Active at $activeGameName"
                        } else {
                            "Open to new offers · $currentMonthYear"
                        }
                        Text(
                            text = statusLine,
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                // 4-Stat Summary Card
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                        .padding(vertical = 18.dp, horizontal = 8.dp)
                ) {
                    ResumeStatColumn(value = "$totalYears", label = "Years", modifier = Modifier.weight(1f))
                    ResumeStatColumn(value = "$jobsCount", label = "Jobs", modifier = Modifier.weight(1f))
                    ResumeStatColumn(
                        value = String.format(Locale.US, "%.1f%%", avgReturnPct),
                        label = "Avg return",
                        modifier = Modifier.weight(1f)
                    )
                    ResumeStatColumn(
                        value = "$boardMeetingsSurvived",
                        label = "Board\nmeetings\nsurvived",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Experience Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Experience",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (careerHistory.isEmpty()) {
                        Text(
                            text = "No completed or past mandates yet. Accept a job offer to build your fund management track record.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    } else {
                        careerHistory.forEachIndexed { idx, entry ->
                            val yrs = (entry.durationWeeks / 52.0)
                            val durLabel = if (yrs >= 1.0) {
                                String.format(Locale.US, "%.1f yrs", yrs).replace(".0 ", " ")
                            } else {
                                "${entry.durationWeeks}w"
                            }
                            Text(
                                text = "Fund Manager",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${entry.officeName} · ${entry.city}",
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${entry.startMonthYear} — ${entry.endMonthYear} · $durLabel · ${entry.status}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ResumeMetricRow("Capital managed", GameViewModel.formatMillions(entry.capitalManagedUsd))
                            ResumeMetricRow("Final fund value", GameViewModel.formatMillions(entry.finalFundValueUsd))
                            ResumeMetricRow(
                                String.format(Locale.US, "Return a year (target %.0f%%)", entry.targetReturnPct),
                                String.format(Locale.US, "%.1f%%", entry.annualReturnPct)
                            )
                            ResumeMetricRow(
                                String.format(Locale.US, "Worst 6-month fall (limit %.0f%%)", entry.maxFallLimitPct),
                                String.format(Locale.US, "%.1f%%", entry.worstFall6mPct)
                            )
                            ResumeMetricRow(
                                "Board objectives met",
                                "${entry.objectivesMet} of ${entry.objectivesTotal}"
                            )
                            if (idx < careerHistory.lastIndex) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = Color(0xFF1F242B), thickness = 1.dp)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }

                // Achievements Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Achievements",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (achievements.isEmpty()) {
                        Text(
                            text = "Complete mandates and beat board targets to unlock career achievements.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    } else {
                        achievements.forEach { ach ->
                            Text(
                                text = ach,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }

                // Skills Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0D1014))
                        .border(1.dp, Color(0xFF1F242B), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Skills",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val displaySkills = if (skills.isEmpty()) listOf("Portfolio strategy", "Risk control") else skills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displaySkills.forEach { skill ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, Color(0xFF282D36), RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = skill,
                                    color = TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ResumeStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = value,
            color = BrandGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ResumeMetricRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(text = label, color = TextSecondary, fontSize = 13.sp)
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = Color(0xFF181C22), thickness = 1.dp)
    }
}

private suspend fun shareResumeBitmap(context: Context, bitmap: Bitmap, playerName: String) {
    val file = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "billionaire_fund_resume.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        outFile
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val cleanName = playerName.trim().ifBlank { "Fund Manager" }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "$cleanName's Fund Manager Resume — Family Office\n\nPlay on Google Play:\nhttps://play.google.com/store/apps/details?id=com.hos.games.fundmanager"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Resume"))
}
