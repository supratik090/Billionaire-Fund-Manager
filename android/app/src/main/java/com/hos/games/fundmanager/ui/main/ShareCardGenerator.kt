package com.hos.games.fundmanager.ui.main

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ShareCardGenerator {

    fun shareResultCard(
        context: Context,
        playerName: String = "",
        badge: String,
        headline: String,
        heroValue: String,
        stats: List<Pair<String, String>>,
        accentHex: Int = 0xFF00D676.toInt(),
        shareText: String
    ) {
        val cleanName = playerName.trim().takeIf { it.isNotEmpty() && !it.equals("Player", ignoreCase = true) }
        val file = renderCardPng(
            context = context,
            playerName = cleanName,
            badge = badge,
            headline = headline,
            heroValue = heroValue,
            stats = stats,
            accentHex = accentHex
        )
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val prefixedText = if (cleanName != null) "$cleanName — $shareText" else shareText
        val body = "$prefixedText\n\nThink you can beat my fund? Play Family Office on Google Play:\n${GameViewModel.PLAY_STORE_URL}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share fund result"))
    }

    private fun renderCardPng(
        context: Context,
        playerName: String?,
        badge: String,
        headline: String,
        heroValue: String,
        stats: List<Pair<String, String>>,
        accentHex: Int
    ): File {
        val w = 1080
        val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Outer background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFF090B0F.toInt(), 0xFF10141C.toInt(), 0xFF090B0F.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Main card container
        val cardRect = RectF(56f, 64f, w - 56f, h - 64f)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF12161E.toInt() }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardBg)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(140, Color.red(accentHex), Color.green(accentHex), Color.blue(accentHex))
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        // Top accent bar
        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                120f, 0f, w - 120f, 0f,
                intArrayOf(Color.TRANSPARENT, accentHex, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(120f, 64f, w - 120f, 72f), 4f, 4f, topBarPaint)

        // App brand header
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8E97A4.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val headerText = if (playerName != null) {
            "${playerName.uppercase()} · FAMILY OFFICE"
        } else {
            "FAMILY OFFICE · FUND MANAGER SIM"
        }
        canvas.drawText(headerText, 104f, 146f, brandPaint)

        // Badge pill
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeW = badgeTextPaint.measureText(badge.uppercase()) + 56f
        val badgeRect = RectF(104f, 184f, 104f + badgeW, 244f)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(accentHex), Color.green(accentHex), Color.blue(accentHex))
        }
        canvas.drawRoundRect(badgeRect, 30f, 30f, badgeBg)
        canvas.drawText(badge.uppercase(), 132f, 224f, badgeTextPaint)

        // Headline
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3F6FA.toInt()
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val nextY = drawWrappedText(canvas, headline, 104f, 326f, w - 208f, 58f, headlinePaint)

        // Hero value
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            textSize = 86f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heroY = nextY + 94f
        canvas.drawText(heroValue, 104f, heroY, heroPaint)

        // Inner stats panel
        val panelTop = heroY + 48f
        val panelBottom = h - 180f
        val panelRect = RectF(104f, panelTop, w - 104f, panelBottom)
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0C10.toInt() }
        canvas.drawRoundRect(panelRect, 26f, 26f, panelPaint)
        val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0xFF1F2530.toInt()
        }
        canvas.drawRoundRect(panelRect, 26f, 26f, panelBorder)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA3B2.toInt()
            textSize = 32f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3F6FA.toInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1C212B.toInt()
            strokeWidth = 2f
        }

        val count = stats.size.coerceAtLeast(1)
        val rowH = (panelBottom - panelTop) / count.toFloat()
        stats.forEachIndexed { idx, (label, value) ->
            val centerY = panelTop + rowH * idx + rowH * 0.56f
            canvas.drawText(label, 144f, centerY, labelPaint)
            canvas.drawText(value, w - 144f, centerY, valPaint)
            if (idx < stats.lastIndex) {
                val divY = panelTop + rowH * (idx + 1)
                canvas.drawLine(144f, divY, w - 144f, divY, divPaint)
            }
        }

        // Footer CTA
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9AA3B2.toInt()
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Can you beat my fund? Available on Google Play", 104f, h - 108f, footerPaint)

        val outFile = File(context.cacheDir, "fund_share_card.png")
        FileOutputStream(outFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return outFile
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ): Float {
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = candidate
            } else {
                canvas.drawText(line, x, y, paint)
                y += lineHeight
                line = word
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, x, y, paint)
        }
        return y
    }
}
